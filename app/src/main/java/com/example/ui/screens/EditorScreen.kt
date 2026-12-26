package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.KeyframeEvaluator
import com.example.data.model.MaskType
import com.example.data.model.MediaType
import com.example.data.model.TextAnimationType
import com.example.data.model.VideoClip
import com.example.data.model.formatTimecode
import com.example.localization.LocalAppStrings
import com.example.ui.EditorTool
import com.example.ui.ProCutViewModel
import com.example.ui.components.AiStudioSheet
import com.example.ui.components.AudioStudioSheet
import com.example.ui.components.ChromaMaskBlendSheet
import com.example.ui.components.ClipEditSheet
import com.example.ui.components.EffectsGradingSheet
import com.example.ui.components.KeyframesTransformSheet
import com.example.ui.components.TextOverlaysSheet
import com.example.ui.components.TimelinePanel
import com.example.ui.components.TransitionsSheet
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.sin

@UnstableApi
@Composable
fun EditorScreen(
    viewModel: ProCutViewModel,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val zoom by viewModel.timelineZoom.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val selectedAudioId by viewModel.selectedAudioId.collectAsStateWithLifecycle()
    val selectedTextId by viewModel.selectedTextId.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val reverseProgress by viewModel.reverseProgress.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val recordingElapsed by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val recordingAmp by viewModel.recordingAmplitude.collectAsStateWithLifecycle()
    val silentSegments by viewModel.silentSegments.collectAsStateWithLifecycle()
    val isDetectingSilence by viewModel.isDetectingSilence.collectAsStateWithLifecycle()
    val detectedScenes by viewModel.detectedScenes.collectAsStateWithLifecycle()
    val isDetectingScenes by viewModel.isDetectingScenes.collectAsStateWithLifecycle()
    val aiSubtitlesState by viewModel.aiSubtitlesState.collectAsStateWithLifecycle()
    val aiAnalysisState by viewModel.aiAnalysisState.collectAsStateWithLifecycle()
    val nanoBananaState by viewModel.nanoBananaState.collectAsStateWithLifecycle()

    BackHandler { viewModel.navigateBack() }

    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importMediaUris(uris, addToTimeline = true)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importMediaUris(uris, addToTimeline = true)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceOverRecording()
        } else {
            viewModel.postMessage(s.micPermissionDenied)
        }
    }

    val selectedClip = timeline.clips.firstOrNull { it.id == selectedClipId } ?: timeline.clips.firstOrNull()
    val selectedAudio = timeline.audioClips.firstOrNull { it.id == selectedAudioId }
    val activePair = remember(timeline, playheadMs) { timeline.clipAtTimelinePosition(playheadMs) }
    val activeClip = activePair?.first
    val activeLocalMs = activePair?.second ?: 0L

    // Real Media3 ExoPlayer preview for video clips
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    val currentVideoClipPath = activeClip?.takeIf { it.mediaType == MediaType.VIDEO }?.sourcePath
    val currentVideoTrimStart = activeClip?.trimStartMs ?: 0L
    val currentVideoTrimEnd = activeClip?.trimEndMs ?: 0L

    LaunchedEffect(currentVideoClipPath, currentVideoTrimStart, currentVideoTrimEnd) {
        if (currentVideoClipPath != null && File(currentVideoClipPath).exists()) {
            val item = MediaItem.Builder()
                .setUri(File(currentVideoClipPath).toUri())
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(currentVideoTrimStart.coerceAtLeast(0L))
                        .setEndPositionMs(currentVideoTrimEnd.coerceAtLeast(currentVideoTrimStart + 100L))
                        .build()
                )
                .build()
            exoPlayer.setMediaItem(item)
            exoPlayer.prepare()
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(isPlaying, activeClip?.id, activeClip?.speed, activeClip?.audioEq?.volume, activeClip?.audioEq?.muted) {
        val clip = activeClip
        if (clip != null && clip.mediaType == MediaType.VIDEO) {
            val speed = clip.speed.coerceIn(0.25f, 4f)
            exoPlayer.playbackParameters = PlaybackParameters(speed)
            exoPlayer.volume = if (clip.audioEq.muted) 0f else clip.audioEq.volume.coerceIn(0f, 1f)
            val sourcePosMs = (activeLocalMs * speed).toLong().coerceAtLeast(0L)
            if (isPlaying) {
                exoPlayer.seekTo(sourcePosMs)
                exoPlayer.playWhenReady = true
            } else {
                exoPlayer.playWhenReady = false
                exoPlayer.seekTo(sourcePosMs)
            }
        } else {
            exoPlayer.playWhenReady = false
        }
    }

    // Live frame preview when scrubbing playhead while paused
    LaunchedEffect(playheadMs, isPlaying) {
        if (!isPlaying) {
            val clip = activeClip
            if (clip != null && clip.mediaType == MediaType.VIDEO) {
                val speed = clip.speed.coerceIn(0.25f, 4f)
                exoPlayer.seekTo((activeLocalMs * speed).toLong().coerceAtLeast(0L))
            }
        }
    }

    // Smooth timeline clock advancement during playback using live StateFlow value
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        val tickMs = 40L
        while (viewModel.isPlaying.value) {
            delay(tickMs)
            val total = viewModel.timeline.value.videoDurationMs
            if (total <= 0L) {
                viewModel.setPlaying(false)
                break
            }
            val next = viewModel.playheadMs.value + tickMs
            if (next >= total) {
                viewModel.setPlayhead(total)
                viewModel.setPlaying(false)
                break
            } else {
                viewModel.setPlayhead(next)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Top Studio Header Bar
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project?.name ?: s.editor,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSaving) s.saving else s.saved,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSaving) ElectricBlue else SuccessEmerald
                        )
                        Text(
                            text = "• ${timeline.aspectRatio.label} • ${timeline.fps}fps",
                            style = TimecodeTextStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = { viewModel.undo() }, enabled = canUndo, modifier = Modifier.testTag("btn_undo")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = s.undo,
                        tint = if (canUndo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { viewModel.redo() }, enabled = canRedo, modifier = Modifier.testTag("btn_redo")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = s.redo,
                        tint = if (canRedo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }

                Button(
                    onClick = { viewModel.openExportStudio() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(40.dp)
                        .testTag("editor_export_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.exportVideo, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        if (isImporting) {
            LinearProgressIndicator(color = ElectricBlue, modifier = Modifier.fillMaxWidth())
        }

        // Main Workspace (adaptive phone column / tablet split pane)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 840.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.weight(1.3f).fillMaxSize()) {
                        PreviewViewport(
                            activeClip = activeClip,
                            activeLocalMs = activeLocalMs,
                            timeline = timeline,
                            playheadMs = playheadMs,
                            exoPlayer = exoPlayer,
                            onImportClick = {
                                visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp)
                        )
                        TransportBar(
                            playheadMs = playheadMs,
                            totalMs = timeline.videoDurationMs,
                            fps = timeline.fps,
                            isPlaying = isPlaying,
                            onTogglePlay = { viewModel.togglePlayback() },
                            onStepBack = { viewModel.stepFrame(false) },
                            onStepForward = { viewModel.stepFrame(true) },
                            onImportMedia = {
                                visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }
                        )
                        TimelinePanel(
                            timeline = timeline,
                            playheadMs = playheadMs,
                            zoom = zoom,
                            selectedClipId = selectedClipId,
                            selectedAudioId = selectedAudioId,
                            selectedTextId = selectedTextId,
                            onSeek = { viewModel.setPlayhead(it) },
                            onZoomChange = { viewModel.setTimelineZoom(it) },
                            onSelectClip = { viewModel.selectClip(it) },
                            onSelectAudio = { viewModel.selectAudioClip(it) },
                            onSelectText = { viewModel.selectTextOverlay(it) }
                        )
                    }
                    if (activeTool != EditorTool.NONE) {
                        Surface(
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier.weight(0.7f).fillMaxSize()
                        ) {
                            ContextualToolContainer(
                                activeTool = activeTool,
                                onClose = { viewModel.setActiveTool(EditorTool.NONE) },
                                selectedClip = selectedClip,
                                selectedAudio = selectedAudio,
                                timeline = timeline,
                                selectedTextId = selectedTextId,
                                reverseProgress = reverseProgress,
                                isRecording = isRecording,
                                recordingElapsed = recordingElapsed,
                                recordingAmp = recordingAmp,
                                silentSegments = silentSegments,
                                isDetectingSilence = isDetectingSilence,
                                detectedScenes = detectedScenes,
                                isDetectingScenes = isDetectingScenes,
                                aiSubtitlesState = aiSubtitlesState,
                                aiAnalysisState = aiAnalysisState,
                                nanoBananaState = nanoBananaState,
                                viewModel = viewModel,
                                onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                onRequestRecord = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        viewModel.startVoiceOverRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    PreviewViewport(
                        activeClip = activeClip,
                        activeLocalMs = activeLocalMs,
                        timeline = timeline,
                        playheadMs = playheadMs,
                        exoPlayer = exoPlayer,
                        onImportClick = {
                            visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    TransportBar(
                        playheadMs = playheadMs,
                        totalMs = timeline.videoDurationMs,
                        fps = timeline.fps,
                        isPlaying = isPlaying,
                        onTogglePlay = { viewModel.togglePlayback() },
                        onStepBack = { viewModel.stepFrame(false) },
                        onStepForward = { viewModel.stepFrame(true) },
                        onImportMedia = {
                            visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                    )

                    // Contextual Tool Sheet (animated slide drawer when a tool is selected)
                    AnimatedVisibility(
                        visible = activeTool != EditorTool.NONE,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Surface(
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 265.dp)
                        ) {
                            ContextualToolContainer(
                                activeTool = activeTool,
                                onClose = { viewModel.setActiveTool(EditorTool.NONE) },
                                selectedClip = selectedClip,
                                selectedAudio = selectedAudio,
                                timeline = timeline,
                                selectedTextId = selectedTextId,
                                reverseProgress = reverseProgress,
                                isRecording = isRecording,
                                recordingElapsed = recordingElapsed,
                                recordingAmp = recordingAmp,
                                silentSegments = silentSegments,
                                isDetectingSilence = isDetectingSilence,
                                detectedScenes = detectedScenes,
                                isDetectingScenes = isDetectingScenes,
                                aiSubtitlesState = aiSubtitlesState,
                                aiAnalysisState = aiAnalysisState,
                                nanoBananaState = nanoBananaState,
                                viewModel = viewModel,
                                onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                onRequestRecord = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        viewModel.startVoiceOverRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            )
                        }
                    }

                    TimelinePanel(
                        timeline = timeline,
                        playheadMs = playheadMs,
                        zoom = zoom,
                        selectedClipId = selectedClipId,
                        selectedAudioId = selectedAudioId,
                        selectedTextId = selectedTextId,
                        onSeek = { viewModel.setPlayhead(it) },
                        onZoomChange = { viewModel.setTimelineZoom(it) },
                        onSelectClip = { viewModel.selectClip(it) },
                        onSelectAudio = { viewModel.selectAudioClip(it) },
                        onSelectText = { viewModel.selectTextOverlay(it) }
                    )
                }
            }
        }

        // Bottom Studio Tool Dock
        EditorToolDock(
            activeTool = activeTool,
            onToolSelected = { viewModel.setActiveTool(it) }
        )
    }
}

@UnstableApi
@Composable
private fun PreviewViewport(
    activeClip: VideoClip?,
    activeLocalMs: Long,
    timeline: com.example.data.model.TimelineState,
    playheadMs: Long,
    exoPlayer: ExoPlayer,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val ratio = timeline.aspectRatio.aspectFloat

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (activeClip == null) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_empty_media_1798304114342)
            } else null
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio.coerceIn(0.6f, 2f))
                    .clickable(onClick = onImportClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = R.drawable.img_empty_media_1798304114342,
                        contentDescription = s.emptyPreviewTitle,
                        placeholder = previewPainter,
                        error = previewPainter,
                        alpha = 0.3f,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ElectricViolet.copy(alpha = 0.2f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = s.importMedia, tint = ElectricBlue, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(s.emptyPreviewTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            s.emptyPreviewDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            return
        }

        // Evaluate keyframe transform at current playhead
        val tf = remember(activeClip, activeLocalMs) {
            KeyframeEvaluator.evaluate(activeClip, activeLocalMs)
        }
        val g = activeClip.colorGrading
        val colorFilterMatrix = remember(g) { buildColorMatrix(g) }

        val maskShape = when (activeClip.maskType) {
            MaskType.CIRCLE -> CircleShape
            MaskType.ROUNDED_RECT -> RoundedCornerShape(36.dp)
            else -> RoundedCornerShape(14.dp)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .aspectRatio(ratio.coerceIn(0.6f, 2f))
                .clip(maskShape)
                .background(Color.Black)
        ) {
            val layerModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tf.posX * size.width * 0.4f
                    translationY = tf.posY * size.height * 0.4f
                    scaleX = (tf.scale * activeClip.cropZoom).coerceIn(0.25f, 3.5f)
                    scaleY = (tf.scale * activeClip.cropZoom).coerceIn(0.25f, 3.5f)
                    rotationZ = tf.rotation
                    alpha = tf.opacity.coerceIn(0f, 1f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val cfEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(colorFilterMatrix))
                        renderEffect = if (g.blur > 0.05f) {
                            val r = g.blur * 18f
                            RenderEffect.createChainEffect(
                                RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP),
                                cfEffect
                            ).asComposeRenderEffect()
                        } else {
                            cfEffect.asComposeRenderEffect()
                        }
                    }
                }

            if (activeClip.mediaType == MediaType.IMAGE) {
                AsyncImage(
                    model = File(activeClip.sourcePath),
                    contentDescription = activeClip.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = layerModifier
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = layerModifier
                )
            }

            // Live Chroma Key badge indicator when enabled
            if (activeClip.chromaKey.enabled) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SuccessEmerald.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Text("Chroma Key", style = MaterialTheme.typography.labelSmall, color = Color.Black, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }

            // Live Animated Text & Subtitle Overlays
            timeline.textOverlays
                .filter { playheadMs in it.startMs..it.endMs }
                .forEach { ov ->
                    val elapsed = (playheadMs - ov.startMs).coerceAtLeast(0L).toFloat()
                    val p = (elapsed / 450f.coerceAtMost(ov.durationMs * 0.4f)).coerceIn(0f, 1f)
                    val animAlpha = when (ov.animation) {
                        TextAnimationType.NONE -> 1f
                        TextAnimationType.FADE, TextAnimationType.SLIDE_UP, TextAnimationType.ZOOM_POP -> p
                        TextAnimationType.PULSE -> 1f
                    }
                    val animScale = when (ov.animation) {
                        TextAnimationType.ZOOM_POP -> 0.7f + 0.3f * sin(p * Math.PI.toFloat() / 2f)
                        TextAnimationType.PULSE -> 1f + 0.04f * sin(elapsed / 220f)
                        else -> 1f
                    }
                    val textColor = runCatching { Color(android.graphics.Color.parseColor(ov.textColorHex)) }.getOrDefault(Color.White)
                    val bgColor = runCatching { Color(android.graphics.Color.parseColor(ov.bgColorHex)) }.getOrDefault(Color(0x9909090E))

                    Box(
                        modifier = Modifier
                            .offset { IntOffset((ov.posX * 140).roundToInt(), (ov.posY * 140).roundToInt()) }
                            .graphicsLayer {
                                scaleX = ov.scale * animScale
                                scaleY = ov.scale * animScale
                                rotationZ = ov.rotation
                                alpha = ov.opacity * animAlpha
                            }
                            .background(if (ov.showBg) bgColor else Color.Transparent, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = ov.text,
                            fontFamily = CairoFontFamily,
                            fontWeight = if (ov.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontSize = (ov.fontSizeSp * 0.65f).sp,
                            color = textColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
        }
    }
}

private fun buildColorMatrix(g: com.example.data.model.ColorGradingParams): android.graphics.ColorMatrix {
    val cm = android.graphics.ColorMatrix()
    // Saturation
    cm.setSaturation(g.saturation.coerceIn(0f, 2f))
    // Exposure + Brightness + Contrast + Warmth + Tint
    val c = g.contrast.coerceIn(0.4f, 2f)
    val exp = Math.pow(2.0, g.exposure.toDouble()).toFloat()
    val b = (g.brightness * 128f) + (1f - c) * 128f
    val rBoost = g.warmth * 28f
    val bBoost = -g.warmth * 28f
    val gBoost = -g.tint * 24f

    val adjust = android.graphics.ColorMatrix(
        floatArrayOf(
            c * exp, 0f, 0f, 0f, b + rBoost,
            0f, c * exp, 0f, 0f, b + gBoost,
            0f, 0f, c * exp, 0f, b + bBoost,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(adjust)
    return cm
}

@Composable
private fun TransportBar(
    playheadMs: Long,
    totalMs: Long,
    fps: Int,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onImportMedia: () -> Unit
) {
    val s = LocalAppStrings.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${formatTimecode(playheadMs, fps)} / ${formatTimecode(totalMs, fps)}",
            style = TimecodeTextStyle,
            color = ElectricBlue
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onStepBack, modifier = Modifier.testTag("btn_frame_back")) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = s.frameBack)
            }
            Surface(
                shape = CircleShape,
                color = ElectricViolet,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onTogglePlay)
                    .testTag("btn_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) s.pause else s.play,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            IconButton(onClick = onStepForward, modifier = Modifier.testTag("btn_frame_forward")) {
                Icon(Icons.Rounded.SkipNext, contentDescription = s.frameForward)
            }
        }

        IconButton(onClick = onImportMedia, modifier = Modifier.testTag("editor_import_media_button")) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = s.importMedia, tint = ElectricBlue)
        }
    }
}

@Composable
private fun EditorToolDock(
    activeTool: EditorTool,
    onToolSelected: (EditorTool) -> Unit
) {
    val s = LocalAppStrings.current
    val items = listOf(
        Triple(EditorTool.CLIP, Icons.Rounded.ContentCut, s.clipTools),
        Triple(EditorTool.EFFECTS, Icons.Rounded.FilterBAndW, s.effects),
        Triple(EditorTool.CHROMA_MASK, Icons.Rounded.Layers, s.chromaKey),
        Triple(EditorTool.KEYFRAMES, Icons.Rounded.Diamond, s.keyframes),
        Triple(EditorTool.TRANSITIONS, Icons.Rounded.AutoAwesomeMotion, s.transitions),
        Triple(EditorTool.TEXT, Icons.Rounded.TextFields, s.text),
        Triple(EditorTool.AUDIO, Icons.Rounded.GraphicEq, s.audio),
        Triple(EditorTool.AI, Icons.Rounded.AutoAwesome, s.aiTools)
    )

    Surface(
        color = CharcoalSurface,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            items.forEach { (tool, icon, label) ->
                val selected = activeTool == tool
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) ElectricViolet.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, ElectricViolet) else null,
                    modifier = Modifier
                        .clickable { onToolSelected(tool) }
                        .testTag("tool_${tool.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (selected) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun ContextualToolContainer(
    activeTool: EditorTool,
    onClose: () -> Unit,
    selectedClip: VideoClip?,
    selectedAudio: com.example.data.model.AudioClip?,
    timeline: com.example.data.model.TimelineState,
    selectedTextId: String?,
    reverseProgress: Float?,
    isRecording: Boolean,
    recordingElapsed: Long,
    recordingAmp: Float,
    silentSegments: List<com.example.data.model.SilentSegment>,
    isDetectingSilence: Boolean,
    detectedScenes: List<com.example.data.model.DetectedScene>,
    isDetectingScenes: Boolean,
    aiSubtitlesState: com.example.ui.AiSubtitlesState,
    aiAnalysisState: com.example.ui.AiAnalysisState,
    nanoBananaState: com.example.ui.NanoBananaState,
    viewModel: ProCutViewModel,
    onImportAudio: () -> Unit,
    onRequestRecord: () -> Unit
) {
    val s = LocalAppStrings.current
    val title = when (activeTool) {
        EditorTool.CLIP -> s.clipTools
        EditorTool.EFFECTS -> s.colorCorrection
        EditorTool.CHROMA_MASK -> "${s.chromaKey} • ${s.masking}"
        EditorTool.KEYFRAMES -> "${s.keyframes} • ${s.transform}"
        EditorTool.TRANSITIONS -> s.transitions
        EditorTool.TEXT -> s.text
        EditorTool.AUDIO -> s.audio
        EditorTool.AI -> s.aiStudioTitle
        EditorTool.NONE -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_tool_sheet")) {
                Icon(Icons.Rounded.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
            }
        }

        when (activeTool) {
            EditorTool.CLIP -> ClipEditSheet(
                clip = selectedClip,
                aspectRatio = timeline.aspectRatio,
                reverseProgress = reverseProgress,
                onSplit = { viewModel.splitSelectedClipAtPlayhead() },
                onTrimChange = { start, end -> viewModel.trimSelectedClip(start, end) },
                onSpeedChange = { viewModel.setSelectedClipSpeed(it) },
                onCropZoomChange = { viewModel.setSelectedClipCropZoom(it) },
                onAspectRatioChange = { viewModel.setProjectAspectRatio(it) },
                onMergeNext = { viewModel.mergeWithNextClip() },
                onMoveEarlier = { viewModel.moveSelectedClip(true) },
                onMoveLater = { viewModel.moveSelectedClip(false) },
                onDuplicate = { viewModel.duplicateSelectedClip() },
                onDelete = { viewModel.deleteSelectedClip() },
                onReverse = { viewModel.reverseSelectedClip() },
                onExtractAudio = { viewModel.extractAudioFromSelectedClip() }
            )
            EditorTool.EFFECTS -> EffectsGradingSheet(
                clip = selectedClip,
                onPresetSelected = { viewModel.applyColorPreset(it) },
                onGradingChange = { viewModel.updateColorGrading(it) }
            )
            EditorTool.CHROMA_MASK -> ChromaMaskBlendSheet(
                clip = selectedClip,
                onChromaChange = { viewModel.updateChromaKey(it) },
                onMaskChange = { viewModel.updateMask(it) },
                onBlendChange = { viewModel.updateBlendMode(it) }
            )
            EditorTool.KEYFRAMES -> KeyframesTransformSheet(
                clip = selectedClip,
                fps = timeline.fps,
                onTransformChange = { x, y, sc, r, o -> viewModel.updateClipTransform(x, y, sc, r, o) },
                onAddKeyframe = { viewModel.addOrUpdateKeyframeAtPlayhead(it) },
                onRemoveKeyframe = { viewModel.removeKeyframe(it) }
            )
            EditorTool.TRANSITIONS -> TransitionsSheet(
                clip = selectedClip,
                onTransitionChange = { t, d -> viewModel.updateTransition(t, d) }
            )
            EditorTool.TEXT -> TextOverlaysSheet(
                overlays = timeline.textOverlays,
                selectedTextId = selectedTextId,
                onSelectText = { viewModel.selectTextOverlay(it) },
                onAddText = { text, sub -> viewModel.addTextOverlay(text, sub) },
                onUpdateText = { viewModel.updateTextOverlay(it) },
                onDeleteText = { viewModel.deleteTextOverlay(it) }
            )
            EditorTool.AUDIO -> AudioStudioSheet(
                clip = selectedClip,
                selectedAudio = selectedAudio,
                isRecording = isRecording,
                recordingElapsedMs = recordingElapsed,
                recordingAmplitude = recordingAmp,
                silentSegments = silentSegments,
                isDetectingSilence = isDetectingSilence,
                onEqChange = { viewModel.updateSelectedAudioEq(it) },
                onStartRecord = onRequestRecord,
                onStopRecord = { viewModel.stopVoiceOverRecording() },
                onImportAudio = onImportAudio,
                onExtractAudio = { viewModel.extractAudioFromSelectedClip() },
                onDeleteAudioClip = { viewModel.deleteSelectedAudioClip() },
                onDetectSilence = { viewModel.runSilenceDetection() },
                onJumpToMs = { viewModel.setPlayhead(it) }
            )
            EditorTool.AI -> AiStudioSheet(
                subtitlesState = aiSubtitlesState,
                analysisState = aiAnalysisState,
                nanoBananaState = nanoBananaState,
                detectedScenes = detectedScenes,
                isDetectingScenes = isDetectingScenes,
                onGenerateSubtitles = { viewModel.generateAiSubtitles(it) },
                onAddSubtitles = { viewModel.addOverlaysBatch(it) },
                onAnalyzeFrame = { viewModel.analyzeCurrentFrameWithAi() },
                onApplyGrading = { viewModel.updateColorGrading(it) },
                onDetectScenes = { viewModel.runSceneDetection() },
                onJumpToMs = { viewModel.setPlayhead(it) },
                onGenerateNanoBanana = { viewModel.generateNanoBananaAsset(it) },
                onAddGeneratedImage = { bmp, label -> viewModel.addGeneratedBitmapToTimeline(bmp, label) }
            )
            EditorTool.NONE -> Unit
        }
    }
}
