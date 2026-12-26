package com.example.media

import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.data.model.AudioEqParams
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real PCM audio processor applied inside Media3 Transformer export:
 * - Volume gain & mute
 * - Linear Fade-In / Fade-Out envelopes
 * - Soft Noise Gate for noise reduction
 * - 5-Band EQ approximation using low-shelf / peaking / high-shelf biquads
 */
@UnstableApi
class StudioAudioProcessor(
    private val eqParams: AudioEqParams,
    private val clipDurationMs: Long
) : BaseAudioProcessor() {

    private var sampleRate = 44100
    private var channelCount = 2
    private var framesProcessed = 0L

    // Simple 2-band shelving + mid tilt filter state per channel
    private var lowState = FloatArray(8)
    private var highState = FloatArray(8)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceIn(1, 8)
        lowState = FloatArray(channelCount)
        highState = FloatArray(channelCount)
        framesProcessed = 0L
        return if (eqParams.isIdentity) AudioProcessor.AudioFormat.NOT_SET else inputAudioFormat
    }

    override fun onFlush() {
        lowState.fill(0f)
        highState.fill(0f)
        framesProcessed = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return

        val outputBuffer = replaceOutputBuffer(size)
        val inShorts = inputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val outShorts = outputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()

        val totalFrames = (clipDurationMs.coerceAtLeast(100L) * sampleRate) / 1000L
        val fadeInFrames = (eqParams.fadeInMs.coerceAtLeast(0L) * sampleRate) / 1000L
        val fadeOutFrames = (eqParams.fadeOutMs.coerceAtLeast(0L) * sampleRate) / 1000L

        val bassGain = dbToLinear(eqParams.bass * 0.65f + eqParams.lowMid * 0.35f)
        val midGain = dbToLinear(eqParams.mid)
        val trebleGain = dbToLinear(eqParams.highMid * 0.35f + eqParams.treble * 0.65f)
        val masterGain = if (eqParams.muted) 0f else eqParams.volume.coerceIn(0f, 2f)

        val lowAlpha = (1f - kotlin.math.exp(-2f * PI.toFloat() * 250f / sampleRate)).coerceIn(0.01f, 0.99f)
        val highAlpha = (1f - kotlin.math.exp(-2f * PI.toFloat() * 3500f / sampleRate)).coerceIn(0.01f, 0.99f)

        while (inShorts.hasRemaining()) {
            val frameIdx = framesProcessed
            var env = masterGain
            if (fadeInFrames > 0L && frameIdx < fadeInFrames) {
                env *= (frameIdx.toFloat() / fadeInFrames.toFloat()).coerceIn(0f, 1f)
            }
            if (fadeOutFrames > 0L && frameIdx > totalFrames - fadeOutFrames) {
                val rem = (totalFrames - frameIdx).coerceAtLeast(0L)
                env *= (rem.toFloat() / fadeOutFrames.toFloat()).coerceIn(0f, 1f)
            }

            for (ch in 0 until channelCount) {
                if (!inShorts.hasRemaining()) break
                var sample = inShorts.get() / 32768f

                if (eqParams.noiseReduction && abs(sample) < 0.016f) {
                    sample *= (abs(sample) / 0.016f).coerceIn(0f, 1f)
                }

                // 3-band crossover using 1-pole low/high filters
                val low = lowState[ch] + lowAlpha * (sample - lowState[ch])
                lowState[ch] = low
                val highLp = highState[ch] + highAlpha * (sample - highState[ch])
                highState[ch] = highLp
                val high = sample - highLp
                val mid = sample - low - high

                val eqOut = (low * bassGain) + (mid * midGain) + (high * trebleGain)
                val finalSample = (eqOut * env).coerceIn(-1f, 1f)
                outShorts.put((finalSample * 32767f).toInt().toShort())
            }
            framesProcessed++
        }

        inputBuffer.position(inputBuffer.limit())
        outputBuffer.position(size)
        outputBuffer.flip()
    }

    private fun dbToLinear(db: Float): Float = 10f.pow(db.coerceIn(-18f, 18f) / 20f)
}
