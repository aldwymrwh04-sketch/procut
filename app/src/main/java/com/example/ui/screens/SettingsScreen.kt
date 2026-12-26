package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.formatBytes
import com.example.data.prefs.AppSettings
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.media.HardwareCapabilities
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TimecodeTextStyle

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hardwareCaps: HardwareCapabilities,
    storageBytes: Long,
    onLanguageChange: (AppLanguage) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onDefaultFpsChange: (Int) -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    BackHandler(onBack = onBack)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = s.settings,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Language Toggle (Arabic default RTL / Optional English LTR)
        SettingsCard(icon = Icons.Rounded.Language, title = s.languageSetting) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = settings.language == AppLanguage.AR,
                    onClick = { onLanguageChange(AppLanguage.AR) },
                    label = { Text(s.arabicDefault, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_arabic_chip")
                )
                FilterChip(
                    selected = settings.language == AppLanguage.EN,
                    onClick = { onLanguageChange(AppLanguage.EN) },
                    label = { Text(s.englishOptional, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricVioletContainer,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_english_chip")
                )
            }
        }

        // Autosave & FPS
        SettingsCard(icon = Icons.Rounded.Save, title = s.autosaveSetting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.autosaveDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.autoSaveEnabled,
                    onCheckedChange = onAutoSaveChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricViolet)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(s.defaultFpsSetting, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    FilterChip(
                        selected = settings.defaultFps == fps,
                        onClick = { onDefaultFpsChange(fps) },
                        label = { Text("$fps FPS") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricVioletContainer,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Hardware Capabilities
        SettingsCard(icon = Icons.Rounded.Memory, title = s.hardwareInfo) {
            InfoRow("H.264 / AVC", hardwareCaps.encoderName)
            InfoRow("4K UHD", if (hardwareCaps.supports4kAvc) s.supported4k else s.unsupported4k)
            InfoRow("HEVC / H.265", if (hardwareCaps.supportsHevc) s.enabled else s.disabled)
            InfoRow(s.resolution, "${hardwareCaps.maxAvcWidth} × ${hardwareCaps.maxAvcHeight}")
        }

        // Storage
        SettingsCard(icon = Icons.Rounded.Storage, title = s.storageUsage) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(formatBytes(storageBytes), style = TimecodeTextStyle, color = SuccessEmerald)
                OutlinedButton(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.clearCache)
                }
            }
        }

        // Live API & Nano Banana Guide (Arabic/English)
        SettingsCard(icon = Icons.Rounded.AutoAwesome, title = s.liveApiGuideTitle) {
            Text(
                text = s.liveApiGuideBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // About
        SettingsCard(icon = Icons.Rounded.Info, title = s.aboutStudio) {
            Text(s.versionLabel, style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
            Spacer(Modifier.height(4.dp))
            Text(
                s.noAdsNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TimecodeTextStyle, color = MaterialTheme.colorScheme.onSurface)
    }
}
