package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AudioClip
import com.example.data.model.TextOverlay
import com.example.data.model.TimelineState
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.model.formatDurationShort
import com.example.localization.LocalAppStrings
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.KeyframeRose
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.theme.TrackAudio1Bg
import com.example.ui.theme.TrackAudio1Border
import com.example.ui.theme.TrackAudio2Bg
import com.example.ui.theme.TrackAudio2Border
import com.example.ui.theme.TrackTextBg
import com.example.ui.theme.TrackTextBorder
import com.example.ui.theme.TrackVideoBg
import com.example.ui.theme.TrackVideoBorder
import java.io.File
import kotlin.math.max

@Composable
fun TimelinePanel(
    timeline: TimelineState,
    playheadMs: Long,
    zoom: Float,
    selectedClipId: String?,
    selectedAudioId: String?,
    selectedTextId: String?,
    onSeek: (Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectAudio: (String) -> Unit,
    onSelectText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val density = LocalDensity.current
    val pxPerSecondDp: Dp = (64f * zoom).dp
    val totalMs = max(timeline.totalDurationMs, 10_000L)
    val contentWidthDp: Dp = ((totalMs / 1000f) * pxPerSecondDp.value + 120f).dp
    val scrollState = rememberScrollState()

    // Force LTR coordinate axis strictly inside the timeline canvas so time ALWAYS flows consistently
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, SurfaceBorder),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Timeline Toolbar Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = s.timeline,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onZoomChange(zoom - 0.3f) },
                            modifier = Modifier.testTag("timeline_zoom_out")
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = s.zoomOut, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${(zoom * 100).toInt()}%",
                            style = TimecodeTextStyle,
                            color = ElectricBlue
                        )
                        IconButton(
                            onClick = { onZoomChange(zoom + 0.3f) },
                            modifier = Modifier.testTag("timeline_zoom_in")
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = s.zoomIn, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Multi-track scrollable area + pinned track icon headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Track headers column
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .width(44.dp)
                            .background(ObsidianBg.copy(alpha = 0.7f))
                            .padding(top = 26.dp, bottom = 8.dp)
                    ) {
                        TrackHeaderIcon(Icons.Rounded.Videocam, TrackVideoBorder, 54.dp, s.trackVideo)
                        TrackHeaderIcon(Icons.Rounded.TextFields, TrackTextBorder, 32.dp, s.trackText)
                        TrackHeaderIcon(Icons.Rounded.GraphicEq, TrackAudio1Border, 34.dp, s.trackAudioClip)
                        TrackHeaderIcon(Icons.Rounded.Mic, TrackAudio2Border, 34.dp, s.trackAudioVoice)
                    }

                    // Scrollable tracks + time ruler + playhead
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState)
                            .pointerInput(zoom) {
                                detectTransformGestures { _, _, gestureZoom, _ ->
                                    if (gestureZoom != 1f) onZoomChange(zoom * gestureZoom)
                                }
                            }
                    ) {
                        val contentWidthPx = with(density) { contentWidthDp.toPx() }
                        val pxPerMs = with(density) { pxPerSecondDp.toPx() / 1000f }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .width(contentWidthDp)
                                .padding(bottom = 8.dp)
                        ) {
                            // Time Ruler (tap to scrub playhead)
                            TimeRuler(
                                totalMs = totalMs,
                                pxPerSecond = pxPerSecondDp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .pointerInput(pxPerMs, totalMs) {
                                        detectTapGestures { offset ->
                                            val targetMs = (offset.x / pxPerMs).toLong().coerceIn(0L, totalMs)
                                            onSeek(targetMs)
                                        }
                                    }
                            )

                            // Track V1: Video / Image clips
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                timeline.clips.forEach { clip ->
                                    val wDp = ((clip.effectiveDurationMs / 1000f) * pxPerSecondDp.value)
                                        .coerceAtLeast(48f).dp
                                    VideoClipTimelineBlock(
                                        clip = clip,
                                        width = wDp,
                                        selected = clip.id == selectedClipId,
                                        onClick = { onSelectClip(clip.id) }
                                    )
                                    Spacer(Modifier.width(2.dp))
                                }
                            }

                            // Track T1: Text & Subtitles
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .background(ObsidianBg.copy(alpha = 0.35f))
                            ) {
                                timeline.textOverlays.forEach { overlay ->
                                    val xDp = ((overlay.startMs / 1000f) * pxPerSecondDp.value).dp
                                    val wDp = ((overlay.durationMs / 1000f) * pxPerSecondDp.value)
                                        .coerceAtLeast(48f).dp
                                    TextTrackBlock(
                                        overlay = overlay,
                                        selected = overlay.id == selectedTextId,
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(30.dp)
                                            .align(Alignment.CenterStart),
                                        onClick = { onSelectText(overlay.id) }
                                    )
                                }
                            }

                            // Track A1: Extracted / Clip Audio Waveforms
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(ObsidianBg.copy(alpha = 0.35f))
                            ) {
                                var videoCursorMs = 0L
                                timeline.clips.forEach { clip ->
                                    if (clip.hasAudio && !clip.audioEq.muted && clip.waveform.isNotEmpty()) {
                                        val xDp = ((videoCursorMs / 1000f) * pxPerSecondDp.value).dp
                                        val wDp = ((clip.effectiveDurationMs / 1000f) * pxPerSecondDp.value)
                                            .coerceAtLeast(36f).dp
                                        WaveformBlock(
                                            peaks = clip.waveform,
                                            label = clip.displayName,
                                            bgColor = TrackAudio1Bg,
                                            accentColor = TrackAudio1Border,
                                            selected = false,
                                            modifier = Modifier
                                                .offset(x = xDp)
                                                .width(wDp)
                                                .height(32.dp)
                                                .align(Alignment.CenterStart),
                                            onClick = { onSelectClip(clip.id) }
                                        )
                                    }
                                    videoCursorMs += clip.effectiveDurationMs
                                }
                                timeline.audioClips.filter { it.trackIndex == 0 }.forEach { aClip ->
                                    val xDp = ((aClip.startOffsetMs / 1000f) * pxPerSecondDp.value).dp
                                    val wDp = ((aClip.effectiveDurationMs / 1000f) * pxPerSecondDp.value)
                                        .coerceAtLeast(48f).dp
                                    WaveformBlock(
                                        peaks = aClip.waveform,
                                        label = aClip.displayName,
                                        bgColor = TrackAudio1Bg,
                                        accentColor = TrackAudio1Border,
                                        selected = aClip.id == selectedAudioId,
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(32.dp)
                                            .align(Alignment.CenterStart),
                                        onClick = { onSelectAudio(aClip.id) }
                                    )
                                }
                            }

                            // Track A2: Music & Voice-over
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(ObsidianBg.copy(alpha = 0.35f))
                            ) {
                                timeline.audioClips.filter { it.trackIndex != 0 }.forEach { aClip ->
                                    val xDp = ((aClip.startOffsetMs / 1000f) * pxPerSecondDp.value).dp
                                    val wDp = ((aClip.effectiveDurationMs / 1000f) * pxPerSecondDp.value)
                                        .coerceAtLeast(48f).dp
                                    WaveformBlock(
                                        peaks = aClip.waveform,
                                        label = aClip.displayName,
                                        bgColor = TrackAudio2Bg,
                                        accentColor = TrackAudio2Border,
                                        selected = aClip.id == selectedAudioId,
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(32.dp)
                                            .align(Alignment.CenterStart),
                                        onClick = { onSelectAudio(aClip.id) }
                                    )
                                }
                            }
                        }

                        // Vertical Playhead Indicator
                        val playheadXDp = ((playheadMs / 1000f) * pxPerSecondDp.value).dp
                            .coerceAtMost(with(density) { contentWidthPx.toDp() })
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset(x = playheadXDp - 6.dp)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(KeyframeRose)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(176.dp)
                                    .background(KeyframeRose)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    height: Dp,
    description: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TimeRuler(
    totalMs: Long,
    pxPerSecond: Dp,
    modifier: Modifier = Modifier
) {
    val totalSeconds = (totalMs / 1000L).toInt() + 2
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.background(ObsidianBg.copy(alpha = 0.55f))
    ) {
        for (sec in 0..totalSeconds) {
            Box(modifier = Modifier.width(pxPerSecond)) {
                Column {
                    Text(
                        text = formatDurationShort(sec * 1000L),
                        style = TimecodeTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(6.dp)
                            .background(SurfaceBorder)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoClipTimelineBlock(
    clip: VideoClip,
    width: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = TrackVideoBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ElectricBlue else TrackVideoBorder
        ),
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .testTag("timeline_clip_${clip.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val thumb = clip.thumbnailPath?.let { File(it) }
            if (thumb != null && thumb.exists()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = clip.displayName,
                    contentScale = ContentScale.Crop,
                    alpha = 0.65f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Keyframe diamonds along bottom edge
            if (clip.keyframes.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val dur = clip.effectiveDurationMs.coerceAtLeast(1L).toFloat()
                    clip.keyframes.forEach { kf ->
                        val frac = (kf.timeOffsetMs / dur).coerceIn(0f, 1f)
                        drawCircle(
                            color = KeyframeRose,
                            radius = 3.5.dp.toPx(),
                            center = Offset(frac * size.width, size.height / 2f)
                        )
                    }
                }
            }

            // Transition badge
            if (clip.transitionIn != TransitionType.NONE) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ElectricBlue,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesomeMotion,
                        contentDescription = null,
                        tint = ObsidianBg,
                        modifier = Modifier
                            .size(12.dp)
                            .padding(1.dp)
                    )
                }
            }

            // Label & speed chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianBg.copy(alpha = 0.75f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = clip.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (kotlin.math.abs(clip.speed - 1f) > 0.04f) {
                    Text(
                        text = "${String.format("%.1f", clip.speed)}x",
                        style = TimecodeTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = ElectricBlue
                    )
                }
            }

            // Trim handles when selected
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(ElectricBlue)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(ElectricBlue)
                )
            }
        }
    }
}

@Composable
private fun TextTrackBlock(
    overlay: TextOverlay,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = TrackTextBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color.White else TrackTextBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(Icons.Rounded.TextFields, contentDescription = null, tint = TrackTextBorder, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = overlay.text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WaveformBlock(
    peaks: List<Float>,
    label: String,
    bgColor: Color,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color.White else accentColor),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp)) {
                val barCount = if (peaks.isEmpty()) 24 else peaks.size
                val barWidth = (size.width / barCount).coerceAtLeast(2f)
                val gap = barWidth * 0.28f
                val drawW = (barWidth - gap).coerceAtLeast(1f)
                for (i in 0 until barCount) {
                    val amp = if (peaks.isEmpty()) 0.3f else peaks[i].coerceIn(0.08f, 1f)
                    val h = (size.height * amp).coerceAtLeast(3f)
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.85f),
                        topLeft = Offset(i * barWidth, (size.height - h) / 2f),
                        size = Size(drawW, h),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}
