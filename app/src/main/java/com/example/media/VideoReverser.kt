package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.math.min

private const val TAG = "VideoReverser"
const val MAX_REVERSE_DURATION_MS = 15_000L

/**
 * Real frame-by-frame video reverser using MediaMetadataRetriever + MediaCodec H.264 + MediaMuxer.
 * Safely capped at 15s to prevent device OOM errors.
 */
class VideoReverser(private val context: Context) {

    suspend fun reverseClip(
        sourcePath: String,
        trimStartMs: Long,
        trimEndMs: Long,
        targetFps: Int = 15,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val durationMs = (trimEndMs - trimStartMs).coerceAtLeast(100L)
        if (durationMs > MAX_REVERSE_DURATION_MS) {
            throw IllegalArgumentException("CLIP_TOO_LONG")
        }

        val outDir = File(context.filesDir, "media").apply { mkdirs() }
        val outFile = File(outDir, "rev_${UUID.randomUUID()}.mp4")
        val retriever = MediaMetadataRetriever()
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null

        try {
            retriever.setDataSource(sourcePath)
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 640
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 360
            val scale = min(1f, 720f / maxOf(rawW, rawH).coerceAtLeast(1))
            val outW = (((rawW * scale).toInt() / 2) * 2).coerceAtLeast(160)
            val outH = (((rawH * scale).toInt() / 2) * 2).coerceAtLeast(160)

            val fps = targetFps.coerceIn(10, 24)
            val totalFrames = ((durationMs / 1000.0) * fps).toInt().coerceIn(5, 300)
            val frameStepUs = (1_000_000L / fps)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, (outW * outH * 4).coerceIn(1_500_000, 6_000_000))
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder?.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder?.dequeueOutputBuffer(bufferInfo, 10_000L) ?: break
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val newFormat = encoder!!.outputFormat
                            trackIndex = muxer!!.addTrack(newFormat)
                            muxer!!.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encodedData = encoder?.getOutputBuffer(outIdx)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer?.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder?.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for (i in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val progress = i.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                val sourceTimeMs = trimEndMs - (progress * durationMs).toLong()
                val frame = retriever.getFrameAtTime(
                    sourceTimeMs.coerceIn(trimStartMs, trimEndMs) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )

                val canvas: Canvas = inputSurface.lockCanvas(null)
                canvas.drawColor(Color.BLACK)
                if (frame != null) {
                    val scaled = Bitmap.createScaledBitmap(frame, outW, outH, true)
                    frame.recycle()
                    canvas.drawBitmap(scaled, 0f, 0f, null)
                    scaled.recycle()
                }
                inputSurface.unlockCanvasAndPost(canvas)

                drainEncoder(false)
                onProgress((i + 1).toFloat() / totalFrames.toFloat())
            }

            drainEncoder(true)
            inputSurface.release()

            if (!muxerStarted) {
                throw IllegalStateException("Encoder produced no output frames.")
            }
            muxer.stop()
            if (!outFile.exists() || outFile.length() == 0L) {
                throw IllegalStateException("Reversed video file is empty.")
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Reverse failed", e)
            outFile.delete()
            throw e
        } finally {
            try {
                encoder?.stop()
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}
