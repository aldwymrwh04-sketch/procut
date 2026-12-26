package com.example.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID
import kotlin.math.pow

enum class MediaType {
    VIDEO,
    IMAGE,
    AUDIO
}

enum class AspectRatioPreset(val label: String, val ratioWidth: Int, val ratioHeight: Int) {
    RATIO_16_9("16:9", 16, 9),
    RATIO_9_16("9:16", 9, 16),
    RATIO_1_1("1:1", 1, 1),
    RATIO_4_5("4:5", 4, 5);

    val aspectFloat: Float get() = ratioWidth.toFloat() / ratioHeight.toFloat()
}

enum class ResolutionPreset(val label: String, val shortSide: Int) {
    HD_720("720p", 720),
    FHD_1080("1080p", 1080),
    UHD_4K("4K", 2160)
}

enum class TransitionType {
    NONE,
    FADE_BLACK,
    CROSS_DISSOLVE,
    SLIDE_LEFT,
    ZOOM_IN
}

enum class ColorPreset {
    ORIGINAL,
    CINEMA_TEAL,
    VINTAGE,
    NOIR,
    CYBERPUNK,
    GOLDEN_HOUR,
    VIVID_HDR,
    COOL_MOODY
}

enum class MaskType {
    NONE,
    CIRCLE,
    ROUNDED_RECT,
    SPLIT_HORIZONTAL,
    VIGNETTE_FRAME
}

enum class BlendModeType {
    NORMAL,
    SCREEN,
    MULTIPLY,
    OVERLAY
}

enum class TextAnimationType {
    NONE,
    FADE,
    SLIDE_UP,
    ZOOM_POP,
    PULSE
}

enum class EasingType {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT
}

@JsonClass(generateAdapter = true)
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeOffsetMs: Long,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val easing: EasingType = EasingType.EASE_IN_OUT
)

@JsonClass(generateAdapter = true)
data class ColorGradingParams(
    val preset: ColorPreset = ColorPreset.ORIGINAL,
    val brightness: Float = 0f,      // -1f .. +1f
    val contrast: Float = 1f,        // 0.2f .. 2f
    val saturation: Float = 1f,      // 0f .. 2f
    val warmth: Float = 0f,          // -1f .. +1f
    val tint: Float = 0f,            // -1f .. +1f
    val exposure: Float = 0f,        // -1f .. +1f
    val vignette: Float = 0f,        // 0f .. 1f
    val blur: Float = 0f,            // 0f .. 1f
    val glow: Float = 0f,            // 0f .. 1f
    val distortion: Float = 0f       // 0f .. 1f
) {
    val isIdentity: Boolean
        get() = preset == ColorPreset.ORIGINAL &&
            brightness == 0f && contrast == 1f && saturation == 1f &&
            warmth == 0f && tint == 0f && exposure == 0f &&
            vignette == 0f && blur == 0f && glow == 0f && distortion == 0f

    companion object {
        fun forPreset(preset: ColorPreset): ColorGradingParams = when (preset) {
            ColorPreset.ORIGINAL -> ColorGradingParams(preset = preset)
            ColorPreset.CINEMA_TEAL -> ColorGradingParams(
                preset = preset, brightness = -0.04f, contrast = 1.22f,
                saturation = 1.15f, warmth = -0.18f, tint = 0.08f, vignette = 0.35f
            )
            ColorPreset.VINTAGE -> ColorGradingParams(
                preset = preset, brightness = 0.05f, contrast = 0.92f,
                saturation = 0.68f, warmth = 0.28f, tint = -0.06f, vignette = 0.45f
            )
            ColorPreset.NOIR -> ColorGradingParams(
                preset = preset, brightness = -0.02f, contrast = 1.38f,
                saturation = 0f, vignette = 0.50f
            )
            ColorPreset.CYBERPUNK -> ColorGradingParams(
                preset = preset, brightness = 0.02f, contrast = 1.28f,
                saturation = 1.45f, warmth = -0.25f, tint = 0.38f, glow = 0.32f, distortion = 0.14f
            )
            ColorPreset.GOLDEN_HOUR -> ColorGradingParams(
                preset = preset, brightness = 0.06f, contrast = 1.12f,
                saturation = 1.22f, warmth = 0.42f, exposure = 0.08f, glow = 0.22f
            )
            ColorPreset.VIVID_HDR -> ColorGradingParams(
                preset = preset, brightness = 0.03f, contrast = 1.25f,
                saturation = 1.38f, exposure = 0.05f, vignette = 0.12f
            )
            ColorPreset.COOL_MOODY -> ColorGradingParams(
                preset = preset, brightness = -0.06f, contrast = 1.18f,
                saturation = 0.85f, warmth = -0.32f, tint = 0.10f, vignette = 0.40f
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class ChromaKeyParams(
    val enabled: Boolean = false,
    val keyColorHex: String = "#00C853",
    val similarity: Float = 0.35f,   // 0.05f .. 0.85f
    val smoothness: Float = 0.15f    // 0.01f .. 0.5f
)

@JsonClass(generateAdapter = true)
data class AudioEqParams(
    val volume: Float = 1f,          // 0f .. 2f
    val muted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val noiseReduction: Boolean = false,
    val bass: Float = 0f,            // -12f .. +12f dB
    val lowMid: Float = 0f,
    val mid: Float = 0f,
    val highMid: Float = 0f,
    val treble: Float = 0f
) {
    val isIdentity: Boolean
        get() = volume == 1f && !muted && fadeInMs == 0L && fadeOutMs == 0L &&
            !noiseReduction && bass == 0f && lowMid == 0f && mid == 0f && highMid == 0f && treble == 0f
}

@JsonClass(generateAdapter = true)
data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val mediaAssetId: String,
    val sourcePath: String,
    val displayName: String,
    val mediaType: MediaType = MediaType.VIDEO,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1f,
    val isReversed: Boolean = false,
    val opacity: Float = 1f,
    val posX: Float = 0f,            // normalized -1f..1f
    val posY: Float = 0f,
    val scale: Float = 1f,           // 0.25f..3f
    val rotation: Float = 0f,        // degrees
    val cropZoom: Float = 1f,
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 500L,
    val colorGrading: ColorGradingParams = ColorGradingParams(),
    val chromaKey: ChromaKeyParams = ChromaKeyParams(),
    val maskType: MaskType = MaskType.NONE,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val keyframes: List<Keyframe> = emptyList(),
    val audioEq: AudioEqParams = AudioEqParams(),
    val thumbnailPath: String? = null,
    val hasAudio: Boolean = true,
    val waveform: List<Float> = emptyList()
) {
    val rawDurationMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(100L)
    val effectiveDurationMs: Long get() = (rawDurationMs / speed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(100L)
}

@JsonClass(generateAdapter = true)
data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val mediaAssetId: String,
    val sourcePath: String,
    val displayName: String,
    val startOffsetMs: Long = 0L,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val trackIndex: Int = 1,         // 0 = extracted audio (A1), 1 = voice-over/music (A2)
    val audioEq: AudioEqParams = AudioEqParams(),
    val waveform: List<Float> = emptyList()
) {
    val effectiveDurationMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(100L)
}

@JsonClass(generateAdapter = true)
data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val durationMs: Long = 3000L,
    val posX: Float = 0f,            // normalized -0.8f .. 0.8f
    val posY: Float = 0.65f,         // positive = lower third
    val fontSizeSp: Float = 24f,
    val textColorHex: String = "#FFFFFF",
    val bgColorHex: String = "#9909090E",
    val showBg: Boolean = true,
    val isBold: Boolean = true,
    val animation: TextAnimationType = TextAnimationType.FADE,
    val opacity: Float = 1f,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val isSubtitle: Boolean = false
) {
    val endMs: Long get() = startMs + durationMs
}

@JsonClass(generateAdapter = true)
data class TimelineState(
    val clips: List<VideoClip> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val fps: Int = 30,
    val resolution: ResolutionPreset = ResolutionPreset.FHD_1080
) {
    val totalDurationMs: Long
        get() {
            val videoTotal = clips.sumOf { it.effectiveDurationMs }
            val audioMax = audioClips.maxOfOrNull { it.startOffsetMs + it.effectiveDurationMs } ?: 0L
            val textMax = textOverlays.maxOfOrNull { it.endMs } ?: 0L
            return maxOf(videoTotal, audioMax, textMax)
        }

    val videoDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }

    fun clipStartOffsetMs(clipId: String): Long {
        var acc = 0L
        for (clip in clips) {
            if (clip.id == clipId) return acc
            acc += clip.effectiveDurationMs
        }
        return 0L
    }

    fun clipAtTimelinePosition(positionMs: Long): Pair<VideoClip, Long>? {
        var acc = 0L
        for (clip in clips) {
            val end = acc + clip.effectiveDurationMs
            if (positionMs in acc..end) {
                return clip to (positionMs - acc)
            }
            acc = end
        }
        return clips.lastOrNull()?.let { it to it.effectiveDurationMs }
    }
}

data class TransformSnapshot(
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotation: Float,
    val opacity: Float
)

object KeyframeEvaluator {
    fun evaluate(clip: VideoClip, localTimeMs: Long): TransformSnapshot {
        val sorted = clip.keyframes.sortedBy { it.timeOffsetMs }
        if (sorted.isEmpty()) {
            return TransformSnapshot(clip.posX, clip.posY, clip.scale, clip.rotation, clip.opacity)
        }
        if (localTimeMs <= sorted.first().timeOffsetMs) {
            val f = sorted.first()
            return TransformSnapshot(f.posX, f.posY, f.scale, f.rotation, f.opacity)
        }
        if (localTimeMs >= sorted.last().timeOffsetMs) {
            val l = sorted.last()
            return TransformSnapshot(l.posX, l.posY, l.scale, l.rotation, l.opacity)
        }
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (localTimeMs in a.timeOffsetMs..b.timeOffsetMs) {
                val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val rawT = ((localTimeMs - a.timeOffsetMs) / span).coerceIn(0f, 1f)
                val t = applyEasing(rawT, b.easing)
                return TransformSnapshot(
                    posX = lerp(a.posX, b.posX, t),
                    posY = lerp(a.posY, b.posY, t),
                    scale = lerp(a.scale, b.scale, t),
                    rotation = lerp(a.rotation, b.rotation, t),
                    opacity = lerp(a.opacity, b.opacity, t)
                )
            }
        }
        return TransformSnapshot(clip.posX, clip.posY, clip.scale, clip.rotation, clip.opacity)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun applyEasing(t: Float, easing: EasingType): Float = when (easing) {
        EasingType.LINEAR -> t
        EasingType.EASE_IN -> t * t
        EasingType.EASE_OUT -> 1f - (1f - t).pow(2)
        EasingType.EASE_IN_OUT -> if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f).pow(2) / 2f
    }
}

data class ExportSettings(
    val resolution: ResolutionPreset = ResolutionPreset.FHD_1080,
    val fps: Int = 30,
    val bitrateMbps: Int = 12
)

data class ExportResult(
    val outputPath: String,
    val galleryUriString: String?,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val fps: Int
)

data class SilentSegment(
    val startMs: Long,
    val endMs: Long
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class DetectedScene(
    val timestampMs: Long,
    val score: Float
)

@JsonClass(generateAdapter = true)
data class ExportableProjectFile(
    val formatVersion: Int = 1,
    val app: String = "ProCut Studio",
    val name: String,
    val timeline: TimelineState
)

fun formatTimecode(ms: Long, fps: Int = 30): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val frames = ((clamped % 1000L) * fps.coerceAtLeast(1) / 1000L)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d:%02d", hours, minutes, seconds, frames)
    } else {
        String.format("%02d:%02d:%02d", minutes, seconds, frames)
    }
}

fun formatDurationShort(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d", minutes, seconds)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
