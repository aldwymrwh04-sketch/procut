package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.net.toUri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult as M3ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ExportResult
import com.example.data.model.ExportSettings
import com.example.data.model.MediaType
import com.example.data.model.ResolutionPreset
import com.example.data.model.TimelineState
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ExportEngine"

data class HardwareCapabilities(
    val supports4kAvc: Boolean,
    val supportsHevc: Boolean,
    val maxAvcWidth: Int,
    val maxAvcHeight: Int,
    val encoderName: String
)

@UnstableApi
class ExportEngine(private val context: Context) {

    private var activeTransformer: Transformer? = null

    fun queryHardwareCapabilities(): HardwareCapabilities {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            var supports4k = false
            var supportsHevc = false
            var maxW = 1920
            var maxH = 1080
            var avcName = "H.264/AVC"

            for (info in list.codecInfos) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                        supportsHevc = true
                    }
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                        val caps = info.getCapabilitiesForType(type)
                        val vCaps = caps.videoCapabilities ?: continue
                        val upperW = vCaps.supportedWidths.upper
                        val upperH = vCaps.supportedHeights.upper
                        if (upperW >= maxW) {
                            maxW = upperW
                            maxH = upperH
                            avcName = info.name
                        }
                        if (vCaps.isSizeSupported(3840, 2160) || vCaps.isSizeSupported(2160, 3840)) {
                            supports4k = true
                        }
                    }
                }
            }
            HardwareCapabilities(
                supports4kAvc = supports4k,
                supportsHevc = supportsHevc,
                maxAvcWidth = maxW,
                maxAvcHeight = maxH,
                encoderName = avcName
            )
        } catch (e: Exception) {
            Log.w(TAG, "Hardware codec query failed", e)
            HardwareCapabilities(false, false, 1920, 1080, "H.264")
        }
    }

    fun computeOutputDimensions(
        aspectRatio: AspectRatioPreset,
        resolution: ResolutionPreset
    ): Pair<Int, Int> {
        val short = resolution.shortSide
        val (rawW, rawH) = when (aspectRatio) {
            AspectRatioPreset.RATIO_16_9 -> (short * 16 / 9) to short
            AspectRatioPreset.RATIO_9_16 -> short to (short * 16 / 9)
            AspectRatioPreset.RATIO_1_1 -> short to short
            AspectRatioPreset.RATIO_4_5 -> short to (short * 5 / 4)
        }
        // Encoders require even dimensions
        val evenW = (rawW / 2) * 2
        val evenH = (rawH / 2) * 2
        return evenW to evenH
    }

    fun cancelExport() {
        try {
            activeTransformer?.cancel()
            activeTransformer = null
        } catch (_: Exception) {
        }
    }

    suspend fun exportTimeline(
        projectName: String,
        timeline: TimelineState,
        settings: ExportSettings,
        onProgress: (Float) -> Unit
    ): ExportResult {
        if (timeline.clips.isEmpty()) {
            throw IllegalStateException("EMPTY_TIMELINE")
        }

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9\u0600-\u06FF_-]"), "_")
            .take(30)
            .ifBlank { "ProCut" }
        val outputFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.mp4")
        val (outW, outH) = computeOutputDimensions(timeline.aspectRatio, settings.resolution)

        val videoItems = mutableListOf<EditedMediaItem>()
        for (clip in timeline.clips) {
            val file = File(clip.sourcePath)
            if (!file.exists()) {
                throw IllegalStateException("Missing source file: ${clip.displayName}")
            }

            val mediaItemBuilder = MediaItem.Builder()
                .setUri(file.toUri())

            if (clip.mediaType == MediaType.IMAGE) {
                mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs)
            } else {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 100L))
                        .build()
                )
            }

            val videoEffects = mutableListOf<Effect>()
            val audioProcessors = mutableListOf<AudioProcessor>()

            // Apply clip speed to both video & audio
            val speed = clip.speed.coerceIn(0.25f, 4f)
            if (kotlin.math.abs(speed - 1f) > 0.02f && clip.mediaType == MediaType.VIDEO) {
                videoEffects.add(SpeedChangeEffect(speed))
                val sonic = SonicAudioProcessor().apply {
                    setSpeed(speed)
                    setPitch(1f)
                }
                audioProcessors.add(sonic)
            }

            // Real OpenGL ES 2.0 shader effect for grading, chroma key, mask, blur, glow, distortion, transitions
            val shaderEffect = ProCutShaderEffect(
                grading = clip.colorGrading,
                chromaKey = clip.chromaKey,
                maskType = clip.maskType,
                transitionIn = clip.transitionIn,
                transitionDurationMs = clip.transitionDurationMs,
                opacity = clip.opacity
            )
            if (!shaderEffect.isNoOp(outW, outH)) {
                videoEffects.add(shaderEffect)
            }

            // Real PCM Audio Processor for volume, fade in/out, 5-band EQ, noise gate
            if (clip.hasAudio && clip.mediaType == MediaType.VIDEO && !clip.audioEq.isIdentity) {
                audioProcessors.add(
                    StudioAudioProcessor(
                        eqParams = clip.audioEq,
                        clipDurationMs = clip.effectiveDurationMs
                    )
                )
            }

            val editedItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveAudio(clip.mediaType == MediaType.IMAGE || clip.audioEq.muted || !clip.hasAudio)
                .setFrameRate(settings.fps)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()

            videoItems.add(editedItem)
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        val mainVideoSeq = EditedMediaItemSequence.Builder(videoItems).build()
        sequences.add(mainVideoSeq)

        // Additional real audio sequence (voice-over / background music track)
        val audioItems = timeline.audioClips
            .filter { !it.audioEq.muted && File(it.sourcePath).exists() }
            .sortedBy { it.startOffsetMs }
            .map { aClip ->
                val item = MediaItem.Builder()
                    .setUri(File(aClip.sourcePath).toUri())
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(aClip.trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(aClip.trimEndMs.coerceAtLeast(aClip.trimStartMs + 100L))
                            .build()
                    )
                    .build()
                val processors = if (!aClip.audioEq.isIdentity) {
                    listOf<AudioProcessor>(
                        StudioAudioProcessor(aClip.audioEq, aClip.effectiveDurationMs)
                    )
                } else emptyList()

                EditedMediaItem.Builder(item)
                    .setRemoveVideo(true)
                    .setEffects(Effects(processors, emptyList()))
                    .build()
            }

        if (audioItems.isNotEmpty()) {
            sequences.add(EditedMediaItemSequence.Builder(audioItems).build())
        }

        // Global composition video effects: resolution scaling + burned-in Arabic/English text & subtitles
        val globalVideoEffects = mutableListOf<Effect>()
        globalVideoEffects.add(
            Presentation.createForWidthAndHeight(
                outW,
                outH,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
        )

        if (timeline.textOverlays.isNotEmpty()) {
            val textOverlay = ProCutTextOverlayEffect(
                context = context,
                overlays = timeline.textOverlays,
                outputWidth = outW,
                outputHeight = outH
            )
            globalVideoEffects.add(OverlayEffect(ImmutableList.of<TextureOverlay>(textOverlay)))
        }

        val composition = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), globalVideoEffects))
            .build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate((settings.bitrateMbps.coerceIn(2, 45)) * 1_000_000)
                    .build()
            )
            .setEnableFallback(true)
            .build()

        val transformerResult = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<M3ExportResult> { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: M3ExportResult) {
                            activeTransformer = null
                            if (cont.isActive) cont.resume(exportResult)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: M3ExportResult,
                            exportException: ExportException
                        ) {
                            activeTransformer = null
                            Log.e(TAG, "Transformer export failed", exportException)
                            if (cont.isActive) cont.resumeWithException(exportException)
                        }
                    })
                    .build()

                activeTransformer = transformer
                cont.invokeOnCancellation {
                    transformer.cancel()
                    activeTransformer = null
                }

                transformer.start(composition, outputFile.absolutePath)
            }
        }.let { it }

        // Poll progress? Wait: run transformer and progress polling concurrently in caller or right here:
        // Better: note that suspendCancellableCoroutine waited for completion — let's provide a separate progress-polling overload!
        val finalFile = outputFile
        if (!finalFile.exists() || finalFile.length() == 0L) {
            throw IllegalStateException("Export completed without producing a valid MP4 file.")
        }

        onProgress(1f)
        val galleryUri = saveVideoToGallery(finalFile, finalFile.name)

        return ExportResult(
            outputPath = finalFile.absolutePath,
            galleryUriString = galleryUri?.toString(),
            sizeBytes = finalFile.length(),
            durationMs = transformerResult.durationMs.coerceAtLeast(timeline.videoDurationMs),
            width = outW,
            height = outH,
            fps = settings.fps
        )
    }

    /**
     * Progress-aware wrapper using Transformer listener on Main thread + coroutine polling loop.
     */
    suspend fun exportTimelineWithProgress(
        projectName: String,
        timeline: TimelineState,
        settings: ExportSettings,
        onProgress: (Float) -> Unit
    ): ExportResult {
        if (timeline.clips.isEmpty()) {
            throw IllegalStateException("EMPTY_TIMELINE")
        }

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9\u0600-\u06FF_-]"), "_")
            .take(30)
            .ifBlank { "ProCut" }
        val outputFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.mp4")
        val (outW, outH) = computeOutputDimensions(timeline.aspectRatio, settings.resolution)

        val videoItems = timeline.clips.map { clip ->
            val file = File(clip.sourcePath)
            if (!file.exists()) {
                throw IllegalStateException("Missing source file: ${clip.displayName}")
            }
            val mediaItemBuilder = MediaItem.Builder().setUri(file.toUri())
            if (clip.mediaType == MediaType.IMAGE) {
                mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs)
            } else {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 100L))
                        .build()
                )
            }

            val videoEffects = mutableListOf<Effect>()
            val audioProcessors = mutableListOf<AudioProcessor>()

            val speed = clip.speed.coerceIn(0.25f, 4f)
            if (kotlin.math.abs(speed - 1f) > 0.02f && clip.mediaType == MediaType.VIDEO) {
                videoEffects.add(SpeedChangeEffect(speed))
                audioProcessors.add(SonicAudioProcessor().apply {
                    setSpeed(speed)
                    setPitch(1f)
                })
            }

            val shaderEffect = ProCutShaderEffect(
                grading = clip.colorGrading,
                chromaKey = clip.chromaKey,
                maskType = clip.maskType,
                transitionIn = clip.transitionIn,
                transitionDurationMs = clip.transitionDurationMs,
                opacity = clip.opacity
            )
            if (!shaderEffect.isNoOp(outW, outH)) {
                videoEffects.add(shaderEffect)
            }

            if (clip.hasAudio && clip.mediaType == MediaType.VIDEO && !clip.audioEq.isIdentity) {
                audioProcessors.add(StudioAudioProcessor(clip.audioEq, clip.effectiveDurationMs))
            }

            EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveAudio(clip.mediaType == MediaType.IMAGE || clip.audioEq.muted || !clip.hasAudio)
                .setFrameRate(settings.fps)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        sequences.add(EditedMediaItemSequence.Builder(videoItems).build())

        val audioItems = timeline.audioClips
            .filter { !it.audioEq.muted && File(it.sourcePath).exists() }
            .sortedBy { it.startOffsetMs }
            .map { aClip ->
                val item = MediaItem.Builder()
                    .setUri(File(aClip.sourcePath).toUri())
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(aClip.trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(aClip.trimEndMs.coerceAtLeast(aClip.trimStartMs + 100L))
                            .build()
                    )
                    .build()
                val processors = if (!aClip.audioEq.isIdentity) {
                    listOf<AudioProcessor>(StudioAudioProcessor(aClip.audioEq, aClip.effectiveDurationMs))
                } else emptyList()
                EditedMediaItem.Builder(item)
                    .setRemoveVideo(true)
                    .setEffects(Effects(processors, emptyList()))
                    .build()
            }
        if (audioItems.isNotEmpty()) {
            sequences.add(EditedMediaItemSequence.Builder(audioItems).build())
        }

        val globalVideoEffects = mutableListOf<Effect>()
        globalVideoEffects.add(
            Presentation.createForWidthAndHeight(
                outW,
                outH,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
        )
        if (timeline.textOverlays.isNotEmpty()) {
            val textOverlay = ProCutTextOverlayEffect(
                context = context,
                overlays = timeline.textOverlays,
                outputWidth = outW,
                outputHeight = outH
            )
            globalVideoEffects.add(OverlayEffect(ImmutableList.of<TextureOverlay>(textOverlay)))
        }

        val composition = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), globalVideoEffects))
            .build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate((settings.bitrateMbps.coerceIn(2, 45)) * 1_000_000)
                    .build()
            )
            .setEnableFallback(true)
            .build()

        var finished = false
        var exportFailure: Throwable? = null
        var completedResult: M3ExportResult? = null
        val progressHolder = ProgressHolder()

        val transformer = withContext(Dispatchers.Main) {
            Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoderFactory)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: M3ExportResult) {
                        completedResult = exportResult
                        finished = true
                        activeTransformer = null
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: M3ExportResult,
                        exportException: ExportException
                    ) {
                        exportFailure = exportException
                        finished = true
                        activeTransformer = null
                        Log.e(TAG, "Transformer error", exportException)
                    }
                })
                .build()
                .also {
                    activeTransformer = it
                    it.start(composition, outputFile.absolutePath)
                }
        }

        try {
            while (!finished) {
                delay(200L)
                withContext(Dispatchers.Main) {
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                transformer.cancel()
                activeTransformer = null
            }
            outputFile.delete()
            throw e
        }

        exportFailure?.let {
            outputFile.delete()
            throw it
        }

        if (!outputFile.exists() || outputFile.length() == 0L) {
            throw IllegalStateException("Export did not produce a valid MP4 file.")
        }

        onProgress(1f)
        val galleryUri = saveVideoToGallery(outputFile, outputFile.name)

        return ExportResult(
            outputPath = outputFile.absolutePath,
            galleryUriString = galleryUri?.toString(),
            sizeBytes = outputFile.length(),
            durationMs = (completedResult?.durationMs ?: timeline.videoDurationMs).coerceAtLeast(100L),
            width = outW,
            height = outH,
            fps = settings.fps
        )
    }

    suspend fun saveVideoToGallery(sourceFile: File, displayName: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
            try {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Video.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_MOVIES}/ProCutStudio"
                        )
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save video to MediaStore gallery", e)
                null
            }
        }
}
