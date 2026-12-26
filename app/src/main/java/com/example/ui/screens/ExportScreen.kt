package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.ExportSettings
import com.example.data.model.ResolutionPreset
import com.example.data.model.TimelineState
import com.example.data.model.formatBytes
import com.example.data.model.formatDurationShort
import com.example.localization.LocalAppStrings
import com.example.media.HardwareCapabilities
import com.example.ui.ExportUiState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessEmeraldContainer
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle
import java.io.File

@Composable
fun ExportScreen(
    projectName: String,
    timeline: TimelineState,
    settings: ExportSettings,
    hardwareCaps: HardwareCapabilities,
    exportState: ExportUiState,
    onSettingsChange: (ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val estBytes = ((timeline.videoDurationMs.coerceAtLeast(1000L) / 1000.0) * settings.bitrateMbps * 125_000.0).toLong()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("export_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
            }
            Spacer(Modifier.width(4.dp))
            Column {
                Text(s.exportStudioTitle, style = MaterialTheme.typography.headlineMedium)
                Text(projectName, style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
            }
        }

        // Settings Card
        Card(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                Text(s.exportSettings, style = MaterialTheme.typography.titleMedium, color = Color.White)

                // Resolution
                Text(s.resolution, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ResolutionPreset.entries.forEach { res ->
                        val supported = res != ResolutionPreset.UHD_4K || hardwareCaps.supports4kAvc
                        FilterChip(
                            selected = settings.resolution == res,
                            enabled = supported && exportState !is ExportUiState.Exporting,
                            onClick = { onSettingsChange(settings.copy(resolution = res)) },
                            label = { Text(res.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricVioletContainer,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // FPS
                Text(s.frameRate, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(24, 30, 60).forEach { fps ->
                        FilterChip(
                            selected = settings.fps == fps,
                            enabled = exportState !is ExportUiState.Exporting,
                            onClick = { onSettingsChange(settings.copy(fps = fps)) },
                            label = { Text("$fps FPS") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricVioletContainer,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bitrate
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(s.bitrate, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                    Text("${settings.bitrateMbps} Mbps", style = TimecodeTextStyle, color = Color.White)
                }
                Slider(
                    value = settings.bitrateMbps.toFloat(),
                    onValueChange = { onSettingsChange(settings.copy(bitrateMbps = it.toInt())) },
                    valueRange = 2f..40f,
                    enabled = exportState !is ExportUiState.Exporting,
                    colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricViolet)
                )

                // Summary chips
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(s.estimatedSize, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("~${formatBytes(estBytes)} • ${formatDurationShort(timeline.videoDurationMs)}", style = TimecodeTextStyle, color = SuccessEmerald)
                }
            }
        }

        // Pipeline status badges
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.encodingEngine, style = MaterialTheme.typography.titleSmall)
                }
                Text("• ${s.shadersActive}", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                Text("• ${s.overlaysBurnIn} (${timeline.textOverlays.size})", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                Text("• ${s.audioMixActive} (${timeline.audioClips.size})", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                Text(
                    "• ${if (hardwareCaps.supports4kAvc) s.supported4k else s.unsupported4k}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hardwareCaps.supports4kAvc) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Export State Feedback
        when (exportState) {
            is ExportUiState.Idle -> {
                Button(
                    onClick = onStartExport,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_export_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.startExport, style = MaterialTheme.typography.titleMedium)
                }
            }

            is ExportUiState.Exporting -> {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ElectricViolet),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { exportState.progress },
                                color = ElectricBlue,
                                trackColor = SurfaceBorder,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(84.dp)
                            )
                            Text(
                                text = "${(exportState.progress * 100).toInt()}%",
                                style = TimecodeTextStyle,
                                color = Color.White
                            )
                        }
                        Text(s.exportingProgress, style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(
                            progress = { exportState.progress },
                            color = ElectricViolet,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.cancelExport)
                        }
                    }
                }
            }

            is ExportUiState.Success -> {
                val res = exportState.result
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SuccessEmerald),
                    colors = CardDefaults.cardColors(containerColor = SuccessEmeraldContainer),
                    modifier = Modifier.fillMaxWidth().testTag("export_success_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(s.exportSuccessTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(s.exportSuccessDesc, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = 0.25f)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text("${res.width} × ${res.height} • ${res.fps} FPS", style = TimecodeTextStyle, color = Color.White)
                                Text("${formatBytes(res.sizeBytes)} • ${formatDurationShort(res.durationMs)}", style = TimecodeTextStyle, color = SuccessEmerald)
                                if (res.galleryUriString != null) {
                                    Text(s.savedToGallery, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val file = File(res.outputPath)
                                    if (file.exists()) {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.openExportedVideo)
                            }
                            OutlinedButton(
                                onClick = {
                                    val file = File(res.outputPath)
                                    if (file.exists()) {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, s.share)) }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text(s.share, color = Color.White)
                            }
                        }
                    }
                }
            }

            is ExportUiState.Error -> {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(s.exportFailedTitle, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Button(
                            onClick = onStartExport,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(s.retry)
                        }
                    }
                }
            }
        }
    }
}
