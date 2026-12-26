package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ColorGradingParams
import com.example.data.model.DetectedScene
import com.example.data.model.TextOverlay
import com.example.data.model.formatDurationShort
import com.example.localization.LocalAppStrings
import com.example.ui.AiAnalysisState
import com.example.ui.AiSubtitlesState
import com.example.ui.NanoBananaState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle

@Composable
fun AiStudioSheet(
    subtitlesState: AiSubtitlesState,
    analysisState: AiAnalysisState,
    nanoBananaState: NanoBananaState,
    detectedScenes: List<DetectedScene>,
    isDetectingScenes: Boolean,
    onGenerateSubtitles: (String) -> Unit,
    onAddSubtitles: (List<TextOverlay>) -> Unit,
    onAnalyzeFrame: () -> Unit,
    onApplyGrading: (ColorGradingParams) -> Unit,
    onDetectScenes: () -> Unit,
    onJumpToMs: (Long) -> Unit,
    onGenerateNanoBanana: (String) -> Unit,
    onAddGeneratedImage: (Bitmap, String) -> Unit
) {
    val s = LocalAppStrings.current
    var scriptInput by remember { mutableStateOf("") }
    var imagePrompt by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // 1. AI Subtitles (Gemini)
        AiFeatureCard(
            icon = Icons.Rounded.Subtitles,
            title = s.aiSubtitlesTitle,
            description = s.aiSubtitlesDesc
        ) {
            OutlinedTextField(
                value = scriptInput,
                onValueChange = { scriptInput = it },
                placeholder = { Text(s.aiSubtitlesHint) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_subtitles_input")
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onGenerateSubtitles(scriptInput) },
                enabled = subtitlesState !is AiSubtitlesState.Loading && scriptInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_generate_subtitles")
            ) {
                if (subtitlesState is AiSubtitlesState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(s.generateSubtitlesBtn)
            }
            when (subtitlesState) {
                is AiSubtitlesState.Ready -> {
                    Spacer(Modifier.height(8.dp))
                    subtitlesState.captions.take(6).forEach { cap ->
                        Text(
                            text = "[${formatDurationShort(cap.startMs)}] ${cap.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onAddSubtitles(subtitlesState.captions) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("${s.addSubtitlesToTimeline} (${subtitlesState.captions.size})", color = SuccessEmerald)
                    }
                }
                is AiSubtitlesState.Error -> {
                    Spacer(Modifier.height(6.dp))
                    Text(subtitlesState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                else -> Unit
            }
        }

        // 2. AI Color & Frame Analysis (Gemini Vision)
        AiFeatureCard(
            icon = Icons.Rounded.ColorLens,
            title = s.aiEnhanceTitle,
            description = s.aiEnhanceDesc
        ) {
            Button(
                onClick = onAnalyzeFrame,
                enabled = analysisState !is AiAnalysisState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF061A29)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_analyze_frame")
            ) {
                if (analysisState is AiAnalysisState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(s.analyzeFrameBtn)
            }
            when (analysisState) {
                is AiAnalysisState.Ready -> {
                    Spacer(Modifier.height(8.dp))
                    Text(analysisState.result.summary, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    analysisState.result.editingTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onApplyGrading(analysisState.result.grading) },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(s.applySuggestedGrading)
                    }
                }
                is AiAnalysisState.Error -> {
                    Spacer(Modifier.height(6.dp))
                    Text(analysisState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                else -> Unit
            }
        }

        // 3. Nano Banana Image Asset Generator (gemini-nano-banana-2.1)
        AiFeatureCard(
            icon = Icons.Rounded.Image,
            title = s.nanoBananaTitle,
            description = s.nanoBananaDesc
        ) {
            OutlinedTextField(
                value = imagePrompt,
                onValueChange = { imagePrompt = it },
                placeholder = { Text(s.nanoBananaPromptHint) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("nano_banana_input")
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onGenerateNanoBanana(imagePrompt) },
                enabled = nanoBananaState !is NanoBananaState.Loading && imagePrompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_nano_banana")
            ) {
                if (nanoBananaState is NanoBananaState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(s.generatingImageWait)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.generateAssetBtn)
                }
            }
            when (nanoBananaState) {
                is NanoBananaState.Ready -> {
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = nanoBananaState.bitmap.asImageBitmap(),
                        contentDescription = nanoBananaState.prompt,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onAddGeneratedImage(nanoBananaState.bitmap, nanoBananaState.prompt) },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(s.addGeneratedToTimeline)
                    }
                }
                is NanoBananaState.Error -> {
                    Spacer(Modifier.height(6.dp))
                    Text(nanoBananaState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                else -> Unit
            }
        }

        // 4. Smart On-Device Scene Detection
        AiFeatureCard(
            icon = Icons.Rounded.MovieFilter,
            title = s.sceneDetectionTitle,
            description = s.cutSilenceNote
        ) {
            OutlinedButton(
                onClick = onDetectScenes,
                enabled = !isDetectingScenes,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (isDetectingScenes) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(s.detectingScenes)
                } else {
                    Text(s.detectScenesBtn)
                }
            }
            if (detectedScenes.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("${detectedScenes.size} ${s.scenesFound}", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    detectedScenes.forEach { scene ->
                        FilterChip(
                            selected = false,
                            onClick = { onJumpToMs(scene.timestampMs) },
                            label = { Text(formatDurationShort(scene.timestampMs), style = TimecodeTextStyle) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiFeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
