package com.example.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.util.UUID

private const val TAG = "VoiceRecorder"

class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    val isRecording: Boolean get() = recorder != null

    fun startRecording(): File? {
        stopRecording()
        val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
        val file = File(mediaDir, "voiceover_${UUID.randomUUID()}.m4a")
        return try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice-over recording", e)
            file.delete()
            recorder = null
            outputFile = null
            null
        }
    }

    fun maxAmplitudeNormalized(): Float {
        return try {
            ((recorder?.maxAmplitude ?: 0) / 32767f).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun elapsedMs(): Long = if (isRecording) (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L) else 0L

    fun stopRecording(): File? {
        val rec = recorder ?: return null
        val file = outputFile
        recorder = null
        outputFile = null
        return try {
            rec.stop()
            rec.release()
            if (file != null && file.exists() && file.length() > 0) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop voice-over recording", e)
            try {
                rec.release()
            } catch (_: Exception) {
            }
            file?.delete()
            null
        }
    }
}
