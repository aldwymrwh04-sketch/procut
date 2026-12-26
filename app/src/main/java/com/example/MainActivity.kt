package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.example.firebase.configureAppCheck
import com.example.localization.LocalAppStrings
import com.example.ui.AppDestination
import com.example.ui.ProCutViewModel
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.MediaLibraryScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ProCutStudioTheme

class MainActivity : ComponentActivity() {
    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge dark system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val viewModel: ProCutViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            ProCutStudioTheme(language = settings.language) {
                ProCutRootApp(viewModel = viewModel)
            }
        }
    }
}

@UnstableApi
@Composable
private fun ProCutRootApp(viewModel: ProCutViewModel) {
    val s = LocalAppStrings.current
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
    val recoverableProject by viewModel.recoverableProject.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showTopLevelNav = destination is AppDestination.Projects ||
        destination is AppDestination.MediaLibrary ||
        destination is AppDestination.Settings

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp && showTopLevelNav

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = CharcoalSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = destination is AppDestination.Projects,
                            onClick = { viewModel.navigateTo(AppDestination.Projects) },
                            icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = s.projects) },
                            label = { Text(s.projects) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            ),
                            modifier = Modifier.testTag("nav_projects")
                        )
                        NavigationBarItem(
                            selected = destination is AppDestination.MediaLibrary,
                            onClick = { viewModel.navigateTo(AppDestination.MediaLibrary) },
                            icon = { Icon(Icons.Rounded.PermMedia, contentDescription = s.mediaLibrary) },
                            label = { Text(s.mediaLibrary) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            ),
                            modifier = Modifier.testTag("nav_media_library")
                        )
                        NavigationBarItem(
                            selected = destination is AppDestination.Settings,
                            onClick = { viewModel.navigateTo(AppDestination.Settings) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = s.settings) },
                            label = { Text(s.settings) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            ),
                            modifier = Modifier.testTag("nav_settings")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CharcoalSurface) {
                        NavigationRailItem(
                            selected = destination is AppDestination.Projects,
                            onClick = { viewModel.navigateTo(AppDestination.Projects) },
                            icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = s.projects) },
                            label = { Text(s.projects) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            )
                        )
                        NavigationRailItem(
                            selected = destination is AppDestination.MediaLibrary,
                            onClick = { viewModel.navigateTo(AppDestination.MediaLibrary) },
                            icon = { Icon(Icons.Rounded.PermMedia, contentDescription = s.mediaLibrary) },
                            label = { Text(s.mediaLibrary) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            )
                        )
                        NavigationRailItem(
                            selected = destination is AppDestination.Settings,
                            onClick = { viewModel.navigateTo(AppDestination.Settings) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = s.settings) },
                            label = { Text(s.settings) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = Color.White,
                                indicatorColor = ElectricVioletContainer
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (destination) {
                        AppDestination.Projects -> ProjectsScreen(
                            projects = projects,
                            mediaCount = mediaAssets.size,
                            recoverableProject = recoverableProject,
                            defaultFps = settings.defaultFps,
                            supports4k = viewModel.hardwareCaps.supports4kAvc,
                            onCreateProject = { name, ratio, fps, res ->
                                viewModel.createAndOpenProject(name, ratio, fps, res)
                            },
                            onOpenProject = { viewModel.openProject(it) },
                            onRenameProject = { id, newName -> viewModel.renameProject(id, newName) },
                            onDuplicateProject = { id -> viewModel.duplicateProject(id) },
                            onDeleteProject = { id -> viewModel.deleteProject(id) },
                            onExportProjectJson = { project, uri -> viewModel.exportProjectJsonToUri(project, uri) },
                            onImportProjectJson = { uri -> viewModel.importProjectJsonFromUri(uri) }
                        )

                        AppDestination.MediaLibrary -> MediaLibraryScreen(
                            assets = mediaAssets,
                            onImportUris = { uris -> viewModel.importMediaUris(uris, addToTimeline = false) },
                            onDeleteAsset = { viewModel.deleteMediaAsset(it) },
                            onBack = { viewModel.navigateBack() }
                        )

                        AppDestination.Settings -> SettingsScreen(
                            settings = settings,
                            hardwareCaps = viewModel.hardwareCaps,
                            storageBytes = storageBytes,
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onAutoSaveChange = { viewModel.setAutoSave(it) },
                            onDefaultFpsChange = { viewModel.setDefaultFps(it) },
                            onClearCache = { viewModel.clearTempCache() },
                            onBack = { viewModel.navigateBack() }
                        )

                        is AppDestination.Editor -> EditorScreen(viewModel = viewModel)

                        is AppDestination.Export -> ExportScreen(
                            projectName = activeProject?.name ?: s.exportVideo,
                            timeline = timeline,
                            settings = exportSettings,
                            hardwareCaps = viewModel.hardwareCaps,
                            exportState = exportState,
                            onSettingsChange = { viewModel.updateExportSettings(it) },
                            onStartExport = { viewModel.startExport() },
                            onCancelExport = { viewModel.cancelExport() },
                            onBack = { viewModel.navigateBack() }
                        )
                    }
                }
            }
        }
    }
}
