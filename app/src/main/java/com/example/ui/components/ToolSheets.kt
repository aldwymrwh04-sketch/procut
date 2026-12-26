package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioClip
import com.example.data.model.AudioEqParams
import com.example.data.model.BlendModeType
import com.example.data.model.ChromaKeyParams
import com.example.data.model.ColorGradingParams
import com.example.data.model.ColorPreset
import com.example.data.model.EasingType
import com.example.data.model.MaskType
import com.example.data.model.MediaType
import com.example.data.model.SilentSegment
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlay
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.model.formatDurationShort
import com.example.data.model.formatTimecode
import com.example.localization.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.KeyframeRose
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle

@Composable
fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueLabel, style = TimecodeTextStyle, color = ElectricBlue)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricBlue,
                activeTrackColor = ElectricViolet,
                inactiveTrackColor = SurfaceBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ClipEditSheet(
    clip: VideoClip?,
    aspectRatio: AspectRatioPreset,
    reverseProgress: Float?,
    onSplit: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCropZoomChange: (Float) -> Unit,
    onAspectRatioChange: (AspectRatioPreset) -> Unit,
    onMergeNext: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onReverse: () -> Unit,
    onExtractAudio: () -> Unit
) {
    val s = LocalAppStrings.current
    if (clip == null) {
        Text(s.selectClipFirst, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Quick action row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            ActionChipButton(Icons.Rounded.ContentCut, s.split, onSplit, "btn_split_clip")
            ActionChipButton(Icons.Rounded.CallMerge, s.mergeNext, onMergeNext, "btn_merge_clip")
            ActionChipButton(Icons.AutoMirrored.Rounded.ArrowBack, s.moveEarlier, onMoveEarlier, "btn_move_earlier")
            ActionChipButton(Icons.AutoMirrored.Rounded.ArrowForward, s.moveLater, onMoveLater, "btn_move_later")
            ActionChipButton(Icons.Rounded.ContentCopy, s.duplicate, onDuplicate, "btn_duplicate_clip")
            if (clip.mediaType == MediaType.VIDEO && clip.hasAudio) {
                ActionChipButton(Icons.Rounded.AudioFile, s.extractAudio, onExtractAudio, "btn_extract_audio")
            }
            if (clip.mediaType == MediaType.VIDEO) {
                ActionChipButton(Icons.Rounded.SwapHoriz, s.reverseVideo, onReverse, "btn_reverse_clip")
            }
            ActionChipButton(Icons.Rounded.DeleteOutline, s.delete, onDelete, "btn_delete_clip", tint = MaterialTheme.colorScheme.error)
        }

        if (reverseProgress != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("${s.reversingProgress} ${(reverseProgress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { reverseProgress },
                    color = ElectricViolet,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Aspect Ratio selector
        Text(s.aspectRatio, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioPreset.entries.forEach { preset ->
                FilterChip(
                    selected = aspectRatio == preset,
                    onClick = { onAspectRatioChange(preset) },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Trim sliders
        val maxDur = if (clip.mediaType == MediaType.IMAGE) 15_000f else clip.sourceDurationMs.coerceAtLeast(1000L).toFloat()
        StudioSlider(
            label = s.trimStart,
            value = clip.trimStartMs.toFloat(),
            range = 0f..(clip.trimEndMs - 200L).coerceAtLeast(100L).toFloat(),
            valueLabel = formatDurationShort(clip.trimStartMs),
            onValueChange = { onTrimChange(it.toLong(), clip.trimEndMs) }
        )
        StudioSlider(
            label = s.trimEnd,
            value = clip.trimEndMs.toFloat(),
            range = (clip.trimStartMs + 200L).coerceAtMost(maxDur.toLong()).toFloat()..maxDur,
            valueLabel = formatDurationShort(clip.trimEndMs),
            onValueChange = { onTrimChange(clip.trimStartMs, it.toLong()) }
        )

        // Speed & Slow motion
        StudioSlider(
            label = "${s.speed} / ${s.slowMotion}",
            value = clip.speed,
            range = 0.25f..4.0f,
            valueLabel = "${String.format("%.2f", clip.speed)}x",
            onValueChange = onSpeedChange
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { sp ->
                FilterChip(
                    selected = kotlin.math.abs(clip.speed - sp) < 0.05f,
                    onClick = { onSpeedChange(sp) },
                    label = { Text("${sp}x") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        StudioSlider(
            label = s.cropZoom,
            value = clip.cropZoom,
            range = 1.0f..2.5f,
            valueLabel = "${String.format("%.1f", clip.cropZoom)}x",
            onValueChange = onCropZoomChange
        )
    }
}

@Composable
fun EffectsGradingSheet(
    clip: VideoClip?,
    onPresetSelected: (ColorPreset) -> Unit,
    onGradingChange: (ColorGradingParams) -> Unit
) {
    val s = LocalAppStrings.current
    if (clip == null) {
        Text(s.selectClipFirst, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val g = clip.colorGrading

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.presets, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
            TextButton(onClick = { onPresetSelected(ColorPreset.ORIGINAL) }) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.reset)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            ColorPreset.entries.forEach { preset ->
                val label = when (preset) {
                    ColorPreset.ORIGINAL -> s.presetOriginal
                    ColorPreset.CINEMA_TEAL -> s.presetCinemaTeal
                    ColorPreset.VINTAGE -> s.presetVintage
                    ColorPreset.NOIR -> s.presetNoir
                    ColorPreset.CYBERPUNK -> s.presetCyberpunk
                    ColorPreset.GOLDEN_HOUR -> s.presetGoldenHour
                    ColorPreset.VIVID_HDR -> s.presetVividHdr
                    ColorPreset.COOL_MOODY -> s.presetCoolMoody
                }
                FilterChip(
                    selected = g.preset == preset,
                    onClick = { onPresetSelected(preset) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        StudioSlider(s.brightness, g.brightness, -0.5f..0.5f, String.format("%+.2f", g.brightness)) {
            onGradingChange(g.copy(brightness = it))
        }
        StudioSlider(s.contrast, g.contrast, 0.5f..1.8f, String.format("%.2f", g.contrast)) {
            onGradingChange(g.copy(contrast = it))
        }
        StudioSlider(s.saturation, g.saturation, 0f..2f, String.format("%.2f", g.saturation)) {
            onGradingChange(g.copy(saturation = it))
        }
        StudioSlider(s.warmth, g.warmth, -0.8f..0.8f, String.format("%+.2f", g.warmth)) {
            onGradingChange(g.copy(warmth = it))
        }
        StudioSlider(s.tint, g.tint, -0.8f..0.8f, String.format("%+.2f", g.tint)) {
            onGradingChange(g.copy(tint = it))
        }
        StudioSlider(s.exposure, g.exposure, -0.8f..0.8f, String.format("%+.2f", g.exposure)) {
            onGradingChange(g.copy(exposure = it))
        }
        StudioSlider(s.vignette, g.vignette, 0f..1f, "${(g.vignette * 100).toInt()}%") {
            onGradingChange(g.copy(vignette = it))
        }
        StudioSlider(s.blur, g.blur, 0f..1f, "${(g.blur * 100).toInt()}%") {
            onGradingChange(g.copy(blur = it))
        }
        StudioSlider(s.glow, g.glow, 0f..1f, "${(g.glow * 100).toInt()}%") {
            onGradingChange(g.copy(glow = it))
        }
        StudioSlider(s.distortion, g.distortion, 0f..1f, "${(g.distortion * 100).toInt()}%") {
            onGradingChange(g.copy(distortion = it))
        }
    }
}

@Composable
fun ChromaMaskBlendSheet(
    clip: VideoClip?,
    onChromaChange: (ChromaKeyParams) -> Unit,
    onMaskChange: (MaskType) -> Unit,
    onBlendChange: (BlendModeType) -> Unit
) {
    val s = LocalAppStrings.current
    if (clip == null) {
        Text(s.selectClipFirst, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val ck = clip.chromaKey

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.enableChromaKey, style = MaterialTheme.typography.titleSmall)
            Switch(
                checked = ck.enabled,
                onCheckedChange = { onChromaChange(ck.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = SuccessEmerald)
            )
        }

        if (ck.enabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = ck.keyColorHex.equals("#00C853", ignoreCase = true),
                    onClick = { onChromaChange(ck.copy(keyColorHex = "#00C853")) },
                    label = { Text(s.greenScreen) },
                    leadingIcon = {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF00C853)))
                    }
                )
                FilterChip(
                    selected = ck.keyColorHex.equals("#2962FF", ignoreCase = true),
                    onClick = { onChromaChange(ck.copy(keyColorHex = "#2962FF")) },
                    label = { Text(s.blueScreen) },
                    leadingIcon = {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF2962FF)))
                    }
                )
            }
            StudioSlider(s.similarity, ck.similarity, 0.05f..0.85f, "${(ck.similarity * 100).toInt()}%") {
                onChromaChange(ck.copy(similarity = it))
            }
            StudioSlider(s.smoothness, ck.smoothness, 0.01f..0.5f, "${(ck.smoothness * 100).toInt()}%") {
                onChromaChange(ck.copy(smoothness = it))
            }
        }

        Text(s.masking, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            MaskType.entries.forEach { mask ->
                val label = when (mask) {
                    MaskType.NONE -> s.none
                    MaskType.CIRCLE -> s.maskCircle
                    MaskType.ROUNDED_RECT -> s.maskRounded
                    MaskType.SPLIT_HORIZONTAL -> s.maskSplit
                    MaskType.VIGNETTE_FRAME -> s.maskVignette
                }
                FilterChip(
                    selected = clip.maskType == mask,
                    onClick = { onMaskChange(mask) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Text(s.blendMode, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            BlendModeType.entries.forEach { blend ->
                val label = when (blend) {
                    BlendModeType.NORMAL -> s.blendNormal
                    BlendModeType.SCREEN -> s.blendScreen
                    BlendModeType.MULTIPLY -> s.blendMultiply
                    BlendModeType.OVERLAY -> s.blendOverlay
                }
                FilterChip(
                    selected = clip.blendMode == blend,
                    onClick = { onBlendChange(blend) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
fun KeyframesTransformSheet(
    clip: VideoClip?,
    fps: Int,
    onTransformChange: (Float, Float, Float, Float, Float) -> Unit,
    onAddKeyframe: (EasingType) -> Unit,
    onRemoveKeyframe: (String) -> Unit
) {
    val s = LocalAppStrings.current
    if (clip == null) {
        Text(s.selectClipFirst, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    var easing by remember { mutableStateOf(EasingType.EASE_IN_OUT) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onAddKeyframe(easing) },
                colors = ButtonDefaults.buttonColors(containerColor = KeyframeRose),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_keyframe_button")
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.addKeyframe)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    "${clip.keyframes.size} ${s.keyframesCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KeyframeRose,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                )
            }
        }

        Text(s.easing, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            EasingType.entries.forEach { e ->
                val lbl = when (e) {
                    EasingType.LINEAR -> s.easingLinear
                    EasingType.EASE_IN -> s.easingEaseIn
                    EasingType.EASE_OUT -> s.easingEaseOut
                    EasingType.EASE_IN_OUT -> s.easingEaseInOut
                }
                FilterChip(selected = easing == e, onClick = { easing = e }, label = { Text(lbl) })
            }
        }

        StudioSlider(s.positionX, clip.posX, -0.8f..0.8f, String.format("%+.2f", clip.posX)) {
            onTransformChange(it, clip.posY, clip.scale, clip.rotation, clip.opacity)
        }
        StudioSlider(s.positionY, clip.posY, -0.8f..0.8f, String.format("%+.2f", clip.posY)) {
            onTransformChange(clip.posX, it, clip.scale, clip.rotation, clip.opacity)
        }
        StudioSlider(s.scale, clip.scale, 0.3f..2.5f, "${String.format("%.2f", clip.scale)}x") {
            onTransformChange(clip.posX, clip.posY, it, clip.rotation, clip.opacity)
        }
        StudioSlider(s.rotation, clip.rotation, -180f..180f, "${clip.rotation.toInt()}°") {
            onTransformChange(clip.posX, clip.posY, clip.scale, it, clip.opacity)
        }
        StudioSlider(s.opacity, clip.opacity, 0f..1f, "${(clip.opacity * 100).toInt()}%") {
            onTransformChange(clip.posX, clip.posY, clip.scale, clip.rotation, it)
        }

        if (clip.keyframes.isNotEmpty()) {
            clip.keyframes.forEach { kf ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Diamond, contentDescription = null, tint = KeyframeRose, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(formatTimecode(kf.timeOffsetMs, fps), style = TimecodeTextStyle, color = Color.White)
                        }
                        IconButton(onClick = { onRemoveKeyframe(kf.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = s.removeKeyframe, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransitionsSheet(
    clip: VideoClip?,
    onTransitionChange: (TransitionType, Long) -> Unit
) {
    val s = LocalAppStrings.current
    if (clip == null) {
        Text(s.selectClipFirst, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            TransitionType.entries.forEach { t ->
                val lbl = when (t) {
                    TransitionType.NONE -> s.transitionNone
                    TransitionType.FADE_BLACK -> s.transitionFadeBlack
                    TransitionType.CROSS_DISSOLVE -> s.transitionDissolve
                    TransitionType.SLIDE_LEFT -> s.transitionSlideLeft
                    TransitionType.ZOOM_IN -> s.transitionZoomIn
                }
                FilterChip(
                    selected = clip.transitionIn == t,
                    onClick = { onTransitionChange(t, clip.transitionDurationMs) },
                    label = { Text(lbl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        StudioSlider(
            label = s.transitionDuration,
            value = clip.transitionDurationMs.toFloat(),
            range = 200f..2000f,
            valueLabel = "${clip.transitionDurationMs} ms",
            onValueChange = { onTransitionChange(clip.transitionIn, it.toLong()) }
        )
    }
}

@Composable
fun TextOverlaysSheet(
    overlays: List<TextOverlay>,
    selectedTextId: String?,
    onSelectText: (String) -> Unit,
    onAddText: (String, Boolean) -> Unit,
    onUpdateText: (TextOverlay) -> Unit,
    onDeleteText: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val selected = overlays.firstOrNull { it.id == selectedTextId } ?: overlays.firstOrNull()
    var newDraft by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        OutlinedTextField(
            value = newDraft,
            onValueChange = { newDraft = it },
            placeholder = { Text(s.enterTextHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    onAddText(newDraft, false)
                    newDraft = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.addTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    onAddText(newDraft, true)
                    newDraft = ""
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(s.addSubtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (overlays.isEmpty()) {
            Text(s.noTextOverlays, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                overlays.forEach { ov ->
                    FilterChip(
                        selected = ov.id == selected?.id,
                        onClick = { onSelectText(ov.id) },
                        label = { Text(ov.text.take(18), maxLines = 1) }
                    )
                }
            }
        }

        if (selected != null) {
            OutlinedTextField(
                value = selected.text,
                onValueChange = { onUpdateText(selected.copy(text = it)) },
                label = { Text(s.text) },
                modifier = Modifier.fillMaxWidth()
            )
            StudioSlider(s.fontSize, selected.fontSizeSp, 14f..54f, "${selected.fontSizeSp.toInt()} sp") {
                onUpdateText(selected.copy(fontSizeSp = it))
            }
            StudioSlider(s.positionY, selected.posY, -0.8f..0.8f, String.format("%+.2f", selected.posY)) {
                onUpdateText(selected.copy(posY = it))
            }
            StudioSlider(s.duration, selected.durationMs.toFloat(), 800f..15000f, formatDurationShort(selected.durationMs)) {
                onUpdateText(selected.copy(durationMs = it.toLong()))
            }

            Text(s.animation, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                TextAnimationType.entries.forEach { anim ->
                    val lbl = when (anim) {
                        TextAnimationType.NONE -> s.animNone
                        TextAnimationType.FADE -> s.animFade
                        TextAnimationType.SLIDE_UP -> s.animSlideUp
                        TextAnimationType.ZOOM_POP -> s.animZoomPop
                        TextAnimationType.PULSE -> s.animPulse
                    }
                    FilterChip(
                        selected = selected.animation == anim,
                        onClick = { onUpdateText(selected.copy(animation = anim)) },
                        label = { Text(lbl) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("#FFFFFF", "#38BDF8", "#A78BFA", "#FDE047", "#FB7185").forEach { hex ->
                    val c = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .clickable { onUpdateText(selected.copy(textColorHex = hex)) }
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onDeleteText(selected.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun AudioStudioSheet(
    clip: VideoClip?,
    selectedAudio: AudioClip?,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    recordingAmplitude: Float,
    silentSegments: List<SilentSegment>,
    isDetectingSilence: Boolean,
    onEqChange: (AudioEqParams) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onImportAudio: () -> Unit,
    onExtractAudio: () -> Unit,
    onDeleteAudioClip: () -> Unit,
    onDetectSilence: () -> Unit,
    onJumpToMs: (Long) -> Unit
) {
    val s = LocalAppStrings.current
    val eq = selectedAudio?.audioEq ?: clip?.audioEq ?: AudioEqParams()

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Voice-Over Recorder card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isRecording) Color(0xFF3E1320) else MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, if (isRecording) KeyframeRose else SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRecording) s.recordingVoiceOver else s.voiceOver,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isRecording) KeyframeRose else Color.White
                    )
                    if (isRecording) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { recordingAmplitude },
                            color = KeyframeRose,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(formatDurationShort(recordingElapsedMs), style = TimecodeTextStyle, color = Color.White)
                    } else {
                        Text(s.voiceOverHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = if (isRecording) onStopRecord else onStartRecord,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) KeyframeRose else ElectricViolet
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("voice_record_toggle_button")
                ) {
                    Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRecording) s.stop else s.record)
                }
            }
        }

        // Import & Extract row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onImportAudio, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.importAudioFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onExtractAudio, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.extractAudio, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (selectedAudio != null) {
            TextButton(onClick = onDeleteAudioClip) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(4.dp))
                Text("${s.delete}: ${selectedAudio.displayName}", color = MaterialTheme.colorScheme.error)
            }
        }

        // Volume / Mute / Noise gate
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.mute, style = MaterialTheme.typography.titleSmall)
            Switch(checked = eq.muted, onCheckedChange = { onEqChange(eq.copy(muted = it)) })
        }
        StudioSlider(s.volume, eq.volume, 0f..2f, "${(eq.volume * 100).toInt()}%") {
            onEqChange(eq.copy(volume = it))
        }
        StudioSlider(s.fadeIn, eq.fadeInMs.toFloat(), 0f..3000f, "${eq.fadeInMs} ms") {
            onEqChange(eq.copy(fadeInMs = it.toLong()))
        }
        StudioSlider(s.fadeOut, eq.fadeOutMs.toFloat(), 0f..3000f, "${eq.fadeOutMs} ms") {
            onEqChange(eq.copy(fadeOutMs = it.toLong()))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.noiseReduction, style = MaterialTheme.typography.titleSmall)
            Switch(checked = eq.noiseReduction, onCheckedChange = { onEqChange(eq.copy(noiseReduction = it)) })
        }

        // 5-Band EQ
        Text(s.equalizer, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        StudioSlider(s.eqBass, eq.bass, -12f..12f, String.format("%+.1f dB", eq.bass)) { onEqChange(eq.copy(bass = it)) }
        StudioSlider(s.eqLowMid, eq.lowMid, -12f..12f, String.format("%+.1f dB", eq.lowMid)) { onEqChange(eq.copy(lowMid = it)) }
        StudioSlider(s.eqMid, eq.mid, -12f..12f, String.format("%+.1f dB", eq.mid)) { onEqChange(eq.copy(mid = it)) }
        StudioSlider(s.eqHighMid, eq.highMid, -12f..12f, String.format("%+.1f dB", eq.highMid)) { onEqChange(eq.copy(highMid = it)) }
        StudioSlider(s.eqTreble, eq.treble, -12f..12f, String.format("%+.1f dB", eq.treble)) { onEqChange(eq.copy(treble = it)) }

        // Silence Detection
        Text(s.silenceDetection, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
        OutlinedButton(
            onClick = onDetectSilence,
            enabled = !isDetectingSilence,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (isDetectingSilence) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(s.detectingSilence)
            } else {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.detectSilenceBtn)
            }
        }
        if (silentSegments.isNotEmpty()) {
            Text("${silentSegments.size} ${s.silentSegmentsFound} • ${s.cutSilenceNote}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                silentSegments.forEach { seg ->
                    FilterChip(
                        selected = false,
                        onClick = { onJumpToMs(seg.startMs) },
                        label = { Text("${formatDurationShort(seg.startMs)}–${formatDurationShort(seg.endMs)}") }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = ElectricBlue
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}
