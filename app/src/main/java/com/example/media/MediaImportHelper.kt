package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.db.MediaAssetEntity
import com.example.data.model.DetectedScene
import com.example.data.model.MediaType
import com.example.data.model.SilentSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

private const val TAG = "MediaImportHelper"

class MediaImportHelper(private val context: Context) {

    val mediaDir: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    val thumbDir: File
        get() = File(context.filesDir, "thumbs").apply { mkdirs() }

    val exportsDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    suspend fun importUri(uri: Uri, projectId: String? = null): MediaAssetEntity? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri) ?: guessMimeFromUri(uri)
                val displayName = queryDisplayName(uri) ?: "media_${System.currentTimeMillis()}"
                val mediaType = when {
                    mimeType.startsWith("video/") -> MediaType.VIDEO
                    mimeType.startsWith("image/") -> MediaType.IMAGE
                    mimeType.startsWith("audio/") -> MediaType.AUDIO
                    else -> return@withContext null
                }

                val ext = when (mediaType) {
                    MediaType.VIDEO -> extensionForMime(mimeType, "mp4")
                    MediaType.IMAGE -> extensionForMime(mimeType, "jpg")
                    MediaType.AUDIO -> extensionForMime(mimeType, "m4a")
                }

                val assetId = UUID.randomUUID().toString()
                val destFile = File(mediaDir, "${assetId}.$ext")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: return@withContext null

                buildAssetFromFile(
                    file = destFile,
                    assetId = assetId,
                    projectId = projectId,
                    displayName = displayName,
                    mimeType = mimeType,
                    mediaType = mediaType
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to import URI: $uri", e)
                null
            }
        }

    suspend fun importBitmapAsset(
        bitmap: Bitmap,
        displayName: String,
        projectId: String? = null
    ): MediaAssetEntity = withContext(Dispatchers.IO) {
        val assetId = UUID.randomUUID().toString()
        val destFile = File(mediaDir, "${assetId}.png")
        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val thumbFile = saveScaledThumbnail(bitmap, assetId)
        MediaAssetEntity(
            id = assetId,
            projectId = projectId,
            localPath = destFile.absolutePath,
            displayName = displayName,
            mimeType = "image/png",
            mediaTypeName = MediaType.IMAGE.name,
            durationMs = 4000L,
            width = bitmap.width,
            height = bitmap.height,
            hasAudio = false,
            sizeBytes = destFile.length(),
            thumbnailPath = thumbFile?.absolutePath,
            waveformJson = "[]"
        )
    }

    suspend fun buildAssetFromFile(
        file: File,
        assetId: String = UUID.randomUUID().toString(),
        projectId: String? = null,
        displayName: String = file.name,
        mimeType: String,
        mediaType: MediaType
    ): MediaAssetEntity = withContext(Dispatchers.IO) {
        var durationMs = if (mediaType == MediaType.IMAGE) 4000L else 0L
        var width = 0
        var height = 0
        var hasAudio = mediaType == MediaType.AUDIO
        var thumbPath: String? = null
        var waveform: List<Float> = emptyList()

        if (mediaType == MediaType.IMAGE) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            width = opts.outWidth
            height = opts.outHeight
            val sample = calculateInSampleSize(width, height, 320, 320)
            val bmp = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
            if (bmp != null) {
                thumbPath = saveScaledThumbnail(bmp, assetId)?.absolutePath
                bmp.recycle()
            }
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                durationMs = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                if (mediaType == MediaType.VIDEO) {
                    val rawW = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
                    )?.toIntOrNull() ?: 0
                    val rawH = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
                    )?.toIntOrNull() ?: 0
                    val rot = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION
                    )?.toIntOrNull() ?: 0
                    if (rot == 90 || rot == 270) {
                        width = rawH
                        height = rawW
                    } else {
                        width = rawW
                        height = rawH
                    }
                    hasAudio = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO
                    ) == "yes"
                    val frame = retriever.getFrameAtTime(
                        (durationMs * 1000L / 4L).coerceAtLeast(0L),
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                    if (frame != null) {
                        thumbPath = saveScaledThumbnail(frame, assetId)?.absolutePath
                        frame.recycle()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Metadata retrieval warning for ${file.name}", e)
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            if (hasAudio) {
                waveform = extractWaveformPeaks(file.absolutePath, targetBars = 96)
            }
        }

        val waveformJson = if (waveform.isEmpty()) "[]" else
            waveform.joinToString(prefix = "[", postfix = "]") {
                String.format(java.util.Locale.US, "%.3f", it)
            }

        MediaAssetEntity(
            id = assetId,
            projectId = projectId,
            localPath = file.absolutePath,
            displayName = displayName,
            mimeType = mimeType,
            mediaTypeName = mediaType.name,
            durationMs = durationMs.coerceAtLeast(100L),
            width = width,
            height = height,
            hasAudio = hasAudio,
            sizeBytes = file.length(),
            thumbnailPath = thumbPath,
            waveformJson = waveformJson
        )
    }

    suspend fun extractFrameBitmap(
        sourcePath: String,
        timeMs: Long,
        maxDimension: Int = 960
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(sourcePath)
        if (!file.exists()) return@withContext null
        val lower = sourcePath.lowercase()
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
            lower.endsWith(".png") || lower.endsWith(".webp")
        ) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourcePath, opts)
            val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDimension, maxDimension)
            return@withContext BitmapFactory.decodeFile(
                sourcePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }
        val retriever = MediaMetadataRetriever()
        return@withContext try {
            retriever.setDataSource(sourcePath)
            val raw = retriever.getFrameAtTime(
                timeMs.coerceAtLeast(0L) * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: return@withContext null
            val scale = min(1f, maxDimension.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            if (scale < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                raw.recycle()
                scaled
            } else {
                raw
            }
        } catch (e: Exception) {
            Log.e(TAG, "Frame extraction failed", e)
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun extractAudioTrackToM4a(
        videoPath: String,
        trimStartMs: Long = 0L,
        trimEndMs: Long = Long.MAX_VALUE
    ): File? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        val outFile = File(mediaDir, "extracted_${UUID.randomUUID()}.m4a")
        try {
            extractor.setDataSource(videoPath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return@withContext null

            extractor.selectTrack(audioTrackIndex)
            val startUs = trimStartMs.coerceAtLeast(0L) * 1000L
            val endUs = if (trimEndMs == Long.MAX_VALUE) Long.MAX_VALUE else trimEndMs * 1000L
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var basePts = -1L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val pts = extractor.sampleTime
                if (pts > endUs) break
                if (basePts < 0L) basePts = pts
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = (pts - basePts).coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(muxTrack, buffer, info)
                extractor.advance()
            }
            muxer.stop()
            if (outFile.exists() && outFile.length() > 0) outFile else null
        } catch (e: Exception) {
            Log.e(TAG, "Audio extraction failed", e)
            outFile.delete()
            null
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun extractWaveformPeaks(path: String, targetBars: Int = 96): List<Float> =
        withContext(Dispatchers.IO) {
            val rmsValues = decodePcmRmsWindows(path, windowMs = 80L)
            if (rmsValues.isEmpty()) return@withContext emptyList()
            val maxRms = rmsValues.maxOfOrNull { it.second }?.coerceAtLeast(0.01f) ?: 1f
            val count = rmsValues.size
            List(targetBars) { barIdx ->
                val start = barIdx * count / targetBars
                val end = ((barIdx + 1) * count / targetBars).coerceAtLeast(start + 1).coerceAtMost(count)
                var peak = 0f
                for (i in start until end) {
                    if (rmsValues[i].second > peak) peak = rmsValues[i].second
                }
                (peak / maxRms).coerceIn(0.06f, 1f)
            }
        }

    suspend fun detectSilentSegments(
        path: String,
        thresholdRatio: Float = 0.08f,
        minSilenceMs: Long = 600L
    ): List<SilentSegment> = withContext(Dispatchers.IO) {
        val windows = decodePcmRmsWindows(path, windowMs = 100L)
        if (windows.isEmpty()) return@withContext emptyList()
        val maxRms = windows.maxOfOrNull { it.second }?.coerceAtLeast(1e-4f) ?: return@withContext emptyList()
        val threshold = maxRms * thresholdRatio

        val segments = mutableListOf<SilentSegment>()
        var silentStart: Long? = null
        var lastTime = 0L

        for ((timeMs, rms) in windows) {
            lastTime = timeMs + 100L
            if (rms < threshold) {
                if (silentStart == null) silentStart = timeMs
            } else {
                val start = silentStart
                if (start != null && (timeMs - start) >= minSilenceMs) {
                    segments.add(SilentSegment(start, timeMs))
                }
                silentStart = null
            }
        }
        val trailingStart = silentStart
        if (trailingStart != null && (lastTime - trailingStart) >= minSilenceMs) {
            segments.add(SilentSegment(trailingStart, lastTime))
        }
        segments
    }

    suspend fun detectSceneChanges(
        videoPath: String,
        durationMs: Long,
        sensitivity: Float = 0.28f
    ): List<DetectedScene> = withContext(Dispatchers.IO) {
        if (durationMs < 1500L) return@withContext emptyList()
        val retriever = MediaMetadataRetriever()
        val scenes = mutableListOf<DetectedScene>()
        try {
            retriever.setDataSource(videoPath)
            val stepMs = (durationMs / 24L).coerceIn(500L, 2500L)
            var prevHist: FloatArray? = null
            var t = 0L
            while (t < durationMs) {
                val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val tiny = Bitmap.createScaledBitmap(frame, 32, 18, false)
                    frame.recycle()
                    val hist = computeLumaHistogram(tiny)
                    tiny.recycle()
                    prevHist?.let { prev ->
                        var diff = 0f
                        for (i in hist.indices) diff += abs(hist[i] - prev[i])
                        val normalized = (diff / 2f).coerceIn(0f, 1f)
                        if (normalized >= sensitivity) {
                            scenes.add(DetectedScene(timestampMs = t, score = normalized))
                        }
                    }
                    prevHist = hist
                }
                t += stepMs
            }
        } catch (e: Exception) {
            Log.e(TAG, "Scene detection failed", e)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        scenes
    }

    private fun computeLumaHistogram(bitmap: Bitmap): FloatArray {
        val bins = FloatArray(16)
        val total = bitmap.width * bitmap.height
        if (total <= 0) return bins
        val pixels = IntArray(total)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (px in pixels) {
            val luma = (0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px))
            val bucket = (luma / 16f).toInt().coerceIn(0, 15)
            bins[bucket] += 1f
        }
        for (i in bins.indices) bins[i] /= total.toFloat()
        return bins
    }

    private fun decodePcmRmsWindows(path: String, windowMs: Long): List<Pair<Long, Float>> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val results = mutableListOf<Pair<Long, Float>>()
        try {
            extractor.setDataSource(path)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return emptyList()
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            extractor.selectTrack(trackIndex)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var currentWindowSqSum = 0.0
            var currentWindowSamples = 0L
            val windowSampleTarget = (sampleRate * channels * windowMs / 1000L).coerceAtLeast(1L)
            var windowStartMs = 0L
            val maxWindows = 1200

            while (!outputDone && results.size < maxWindows) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (shortBuf.hasRemaining()) {
                            val s = shortBuf.get() / 32768.0
                            currentWindowSqSum += s * s
                            currentWindowSamples++
                            if (currentWindowSamples >= windowSampleTarget) {
                                val rms = sqrt(currentWindowSqSum / currentWindowSamples).toFloat()
                                results.add(windowStartMs to rms)
                                windowStartMs += windowMs
                                currentWindowSqSum = 0.0
                                currentWindowSamples = 0L
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            if (currentWindowSamples > 0) {
                val rms = sqrt(currentWindowSqSum / currentWindowSamples).toFloat()
                results.add(windowStartMs to rms)
            }
        } catch (e: Exception) {
            Log.w(TAG, "PCM waveform decode warning for $path", e)
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
        return results
    }

    private fun saveScaledThumbnail(src: Bitmap, assetId: String): File? {
        return try {
            val maxDim = 320f
            val scale = min(1f, maxDim / maxOf(src.width, src.height).coerceAtLeast(1))
            val scaled = Bitmap.createScaledBitmap(
                src,
                (src.width * scale).toInt().coerceAtLeast(1),
                (src.height * scale).toInt().coerceAtLeast(1),
                true
            )
            val file = File(thumbDir, "${assetId}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== src) scaled.recycle()
            file
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun guessMimeFromUri(uri: Uri): String {
        val s = uri.toString().lowercase()
        return when {
            s.endsWith(".mp4") || s.endsWith(".mov") || s.endsWith(".mkv") -> "video/mp4"
            s.endsWith(".jpg") || s.endsWith(".jpeg") -> "image/jpeg"
            s.endsWith(".png") -> "image/png"
            s.endsWith(".webp") -> "image/webp"
            s.endsWith(".mp3") -> "audio/mpeg"
            s.endsWith(".wav") -> "audio/wav"
            s.endsWith(".m4a") || s.endsWith(".aac") -> "audio/mp4"
            else -> "video/mp4"
        }
    }

    private fun extensionForMime(mime: String, fallback: String): String = when {
        mime.contains("png") -> "png"
        mime.contains("webp") -> "webp"
        mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
        mime.contains("mpeg") -> "mp3"
        mime.contains("wav") -> "wav"
        mime.contains("aac") || mime.contains("m4a") -> "m4a"
        mime.contains("mp4") -> "mp4"
        else -> fallback
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
