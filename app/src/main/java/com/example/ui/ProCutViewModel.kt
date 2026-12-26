package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.ai.AiFrameAnalysisResult
import com.example.ai.GeminiAiRepository
import com.example.data.db.AppDatabase
import com.example.data.db.MediaAssetEntity
import com.example.data.db.ProjectEntity
import com.example.data.db.ProjectRepository
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioClip
import com.example.data.model.AudioEqParams
import com.example.data.model.BlendModeType
import com.example.data.model.ChromaKeyParams
import com.example.data.model.ColorGradingParams
import com.example.data.model.ColorPreset
import com.example.data.model.DetectedScene
import com.example.data.model.EasingType
import com.example.data.model.ExportResult
import com.example.data.model.ExportSettings
import com.example.data.model.Keyframe
import com.example.data.model.KeyframeEvaluator
import com.example.data.model.MaskType
import com.example.data.model.MediaType
import com.example.data.model.ResolutionPreset
import com.example.data.model.SilentSegment
import com.example.data.model.TextOverlay
import com.example.data.model.TimelineState
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.model.formatTimecode
import com.example.data.prefs.AppSettings
import com.example.data.prefs.PreferencesManager
import com.example.localization.AppLanguage
import com.example.localization.stringsForLanguage
import com.example.media.ExportEngine
import com.example.media.HardwareCapabilities
import com.example.media.MAX_REVERSE_DURATION_MS
import com.example.media.MediaImportHelper
import com.example.media.VideoReverser
import com.example.media.VoiceRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "ProCutViewModel"

sealed interface AppDestination {
    data object Projects : AppDestination
    data object MediaLibrary : AppDestination
    data object Settings : AppDestination
    data class Editor(val projectId: String) : AppDestination
    data class Export(val projectId: String) : AppDestination
}

enum class EditorTool {
    NONE,
    CLIP,
    EFFECTS,
    CHROMA_MASK,
    KEYFRAMES,
    TRANSITIONS,
    TEXT,
    AUDIO,
    AI
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float) : ExportUiState
    data class Success(val result: ExportResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

sealed interface AiSubtitlesState {
    data object Idle : AiSubtitlesState
    data object Loading : AiSubtitlesState
    data class Ready(val captions: List<TextOverlay>) : AiSubtitlesState
    data class Error(val message: String) : AiSubtitlesState
}

sealed interface AiAnalysisState {
    data object Idle : AiAnalysisState
    data object Loading : AiAnalysisState
    data class Ready(val result: AiFrameAnalysisResult) : AiAnalysisState
    data class Error(val message: String) : AiAnalysisState
}

sealed interface NanoBananaState {
    data object Idle : NanoBananaState
    data object Loading : NanoBananaState
    data class Ready(val bitmap: Bitmap, val prompt: String) : NanoBananaState
    data class Error(val message: String) : NanoBananaState
}

@UnstableApi
class ProCutViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    val repository = ProjectRepository(db.projectDao(), db.mediaAssetDao())
    private val prefs = PreferencesManager(application)
    val mediaHelper = MediaImportHelper(application)
    private val voiceRecorder = VoiceRecorder(application)
    private val videoReverser = VideoReverser(application)
    val exportEngine = ExportEngine(application)
    private val aiRepository = GeminiAiRepository()

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaAssets: StateFlow<List<MediaAssetEntity>> = repository.allMediaAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Projects)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _activeProject = MutableStateFlow<ProjectEntity?>(null)
    val activeProject: StateFlow<ProjectEntity?> = _activeProject.asStateFlow()

    private val _recoverableProject = MutableStateFlow<ProjectEntity?>(null)
    val recoverableProject: StateFlow<ProjectEntity?> = _recoverableProject.asStateFlow()

    private val _timeline = MutableStateFlow(TimelineState())
    val timeline: StateFlow<TimelineState> = _timeline.asStateFlow()

    private val undoStack = ArrayDeque<TimelineState>()
    private val redoStack = ArrayDeque<TimelineState>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedAudioId = MutableStateFlow<String?>(null)
    val selectedAudioId: StateFlow<String?> = _selectedAudioId.asStateFlow()

    private val _selectedTextId = MutableStateFlow<String?>(null)
    val selectedTextId: StateFlow<String?> = _selectedTextId.asStateFlow()

    private val _activeTool = MutableStateFlow(EditorTool.NONE)
    val activeTool: StateFlow<EditorTool> = _activeTool.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _timelineZoom = MutableStateFlow(1f)
    val timelineZoom: StateFlow<Float> = _timelineZoom.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _reverseProgress = MutableStateFlow<Float?>(null)
    val reverseProgress: StateFlow<Float?> = _reverseProgress.asStateFlow()

    // Voice-over recording state
    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private var recordMeterJob: Job? = null
    private var voiceRecordOffsetMs: Long = 0L

    // Audio / Scene analysis state
    private val _silentSegments = MutableStateFlow<List<SilentSegment>>(emptyList())
    val silentSegments: StateFlow<List<SilentSegment>> = _silentSegments.asStateFlow()

    private val _isDetectingSilence = MutableStateFlow(false)
    val isDetectingSilence: StateFlow<Boolean> = _isDetectingSilence.asStateFlow()

    private val _detectedScenes = MutableStateFlow<List<DetectedScene>>(emptyList())
    val detectedScenes: StateFlow<List<DetectedScene>> = _detectedScenes.asStateFlow()

    private val _isDetectingScenes = MutableStateFlow(false)
    val isDetectingScenes: StateFlow<Boolean> = _isDetectingScenes.asStateFlow()

    // Export state
    val hardwareCaps: HardwareCapabilities = exportEngine.queryHardwareCapabilities()

    private val _exportSettings = MutableStateFlow(ExportSettings())
    val exportSettings: StateFlow<ExportSettings> = _exportSettings.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private var exportJob: Job? = null

    // AI Studio states
    private val _aiSubtitlesState = MutableStateFlow<AiSubtitlesState>(AiSubtitlesState.Idle)
    val aiSubtitlesState: StateFlow<AiSubtitlesState> = _aiSubtitlesState.asStateFlow()

    private val _aiAnalysisState = MutableStateFlow<AiAnalysisState>(AiAnalysisState.Idle)
    val aiAnalysisState: StateFlow<AiAnalysisState> = _aiAnalysisState.asStateFlow()

    private val _nanoBananaState = MutableStateFlow<NanoBananaState>(NanoBananaState.Idle)
    val nanoBananaState: StateFlow<NanoBananaState> = _nanoBananaState.asStateFlow()

    // Storage size
    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    // Toast / Snackbar events
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var autosaveJob: Job? = null

    init {
        viewModelScope.launch {
            _recoverableProject.value = repository.getLastDirtyProject()
            refreshStorageUsage()
        }
    }

    private fun str() = stringsForLanguage(settings.value.language)

    fun postMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    // ==================== Navigation ====================

    fun navigateTo(dest: AppDestination) {
        if (_destination.value is AppDestination.Editor && dest !is AppDestination.Editor) {
            _isPlaying.value = false
            flushSaveNow(markDirty = false)
        }
        _destination.value = dest
        if (dest is AppDestination.Settings) {
            refreshStorageUsage()
        }
    }

    fun openProject(project: ProjectEntity) {
        viewModelScope.launch {
            val fresh = repository.getProject(project.id) ?: project
            repository.clearRecoveryFlag(fresh.id)
            _recoverableProject.value = null
            _activeProject.value = fresh
            val loaded = repository.decodeTimeline(fresh.timelineJson)
            _timeline.value = loaded
            undoStack.clear()
            redoStack.clear()
            syncUndoRedoFlags()
            _selectedClipId.value = loaded.clips.firstOrNull()?.id
            _selectedAudioId.value = null
            _selectedTextId.value = null
            _playheadMs.value = 0L
            _isPlaying.value = false
            _activeTool.value = EditorTool.NONE
            _silentSegments.value = emptyList()
            _detectedScenes.value = emptyList()
            _aiSubtitlesState.value = AiSubtitlesState.Idle
            _aiAnalysisState.value = AiAnalysisState.Idle
            _nanoBananaState.value = NanoBananaState.Idle
            _exportSettings.value = ExportSettings(
                resolution = loaded.resolution,
                fps = loaded.fps,
                bitrateMbps = if (loaded.resolution == ResolutionPreset.UHD_4K) 24 else 12
            )
            _exportState.value = ExportUiState.Idle
            _destination.value = AppDestination.Editor(fresh.id)
        }
    }

    fun navigateBack(): Boolean {
        return when (_destination.value) {
            is AppDestination.Export -> {
                val id = (_destination.value as AppDestination.Export).projectId
                _exportState.value = ExportUiState.Idle
                _destination.value = AppDestination.Editor(id)
                true
            }
            is AppDestination.Editor -> {
                if (_activeTool.value != EditorTool.NONE) {
                    _activeTool.value = EditorTool.NONE
                } else {
                    _isPlaying.value = false
                    flushSaveNow(markDirty = false)
                    _destination.value = AppDestination.Projects
                }
                true
            }
            AppDestination.MediaLibrary, AppDestination.Settings -> {
                _destination.value = AppDestination.Projects
                true
            }
            AppDestination.Projects -> false
        }
    }

    // ==================== Settings ====================

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSave(enabled) }
    }

    fun setDefaultFps(fps: Int) {
        viewModelScope.launch { prefs.setDefaultFps(fps) }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch(Dispatchers.IO) {
            val total = folderSize(mediaHelper.mediaDir) +
                folderSize(mediaHelper.thumbDir) +
                folderSize(mediaHelper.exportsDir)
            _storageBytes.value = total
        }
    }

    fun clearTempCache() {
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            refreshStorageUsage()
            postMessage(str().cacheCleared)
        }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    // ==================== Project Management ====================

    fun createAndOpenProject(
        name: String,
        aspectRatio: AspectRatioPreset,
        fps: Int,
        resolution: ResolutionPreset
    ) {
        viewModelScope.launch {
            val project = repository.createProject(name, aspectRatio, fps, resolution)
            openProject(project)
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch {
            repository.renameProject(projectId, newName)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = _activeProject.value?.copy(name = newName.trim())
            }
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            repository.duplicateProject(projectId)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_recoverableProject.value?.id == projectId) {
                _recoverableProject.value = null
            }
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
                _destination.value = AppDestination.Projects
            }
        }
    }

    fun exportProjectJsonToUri(project: ProjectEntity, destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = repository.exportProjectToJson(project)
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                postMessage(str().projectExportedSuccess)
            } catch (e: Exception) {
                Log.e(TAG, "Project export failed", e)
                postMessage(str().projectImportFailed)
            }
        }
    }

    fun importProjectJsonFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@launch
                val entity = repository.importProjectFromJson(json)
                if (entity != null) {
                    postMessage(str().projectImportedSuccess)
                } else {
                    postMessage(str().projectImportFailed)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Project import failed", e)
                postMessage(str().projectImportFailed)
            }
        }
    }

    // ==================== Timeline Mutations & Undo/Redo ====================

    private fun commitTimeline(recordUndo: Boolean = true, transform: (TimelineState) -> TimelineState) {
        val prev = _timeline.value
        val next = transform(prev)
        if (next == prev) return

        if (recordUndo) {
            undoStack.addLast(prev)
            while (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
            syncUndoRedoFlags()
        }
        _timeline.value = next
        if (_playheadMs.value > next.totalDurationMs) {
            _playheadMs.value = next.totalDurationMs.coerceAtLeast(0L)
        }
        scheduleAutosave()
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_timeline.value)
        _timeline.value = prev
        syncUndoRedoFlags()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_timeline.value)
        _timeline.value = next
        syncUndoRedoFlags()
        scheduleAutosave()
    }

    private fun scheduleAutosave() {
        val projectId = _activeProject.value?.id ?: return
        if (!settings.value.autoSaveEnabled) return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            _isSaving.value = true
            delay(450L)
            repository.saveTimeline(projectId, _timeline.value, markDirty = false)
            _isSaving.value = false
        }
    }

    private fun flushSaveNow(markDirty: Boolean = false) {
        val projectId = _activeProject.value?.id ?: return
        autosaveJob?.cancel()
        viewModelScope.launch {
            repository.saveTimeline(projectId, _timeline.value, markDirty = markDirty)
            _isSaving.value = false
        }
    }

    // ==================== Playback Controls ====================

    fun setPlayhead(ms: Long) {
        _playheadMs.value = ms.coerceIn(0L, _timeline.value.totalDurationMs.coerceAtLeast(0L))
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun togglePlayback() {
        if (_timeline.value.clips.isEmpty()) return
        if (_playheadMs.value >= _timeline.value.videoDurationMs && _timeline.value.videoDurationMs > 0) {
            _playheadMs.value = 0L
        }
        _isPlaying.value = !_isPlaying.value
    }

    fun stepFrame(forward: Boolean) {
        _isPlaying.value = false
        val fps = _timeline.value.fps.coerceAtLeast(1)
        val stepMs = (1000L / fps).coerceAtLeast(16L)
        val target = if (forward) _playheadMs.value + stepMs else _playheadMs.value - stepMs
        setPlayhead(target)
    }

    fun setTimelineZoom(zoom: Float) {
        _timelineZoom.value = zoom.coerceIn(0.5f, 4.0f)
    }

    fun setActiveTool(tool: EditorTool) {
        _activeTool.value = if (_activeTool.value == tool) EditorTool.NONE else tool
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
        if (clipId != null) {
            _selectedAudioId.value = null
            _selectedTextId.value = null
        }
    }

    fun selectAudioClip(audioId: String?) {
        _selectedAudioId.value = audioId
        if (audioId != null) {
            _selectedClipId.value = null
            _selectedTextId.value = null
        }
    }

    fun selectTextOverlay(textId: String?) {
        _selectedTextId.value = textId
        if (textId != null) {
            _selectedClipId.value = null
            _selectedAudioId.value = null
        }
    }

    // ==================== Media Import ====================

    fun importMediaUris(uris: List<Uri>, addToTimeline: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var count = 0
            val projectId = _activeProject.value?.id
            for (uri in uris) {
                val asset = mediaHelper.importUri(uri, projectId)
                if (asset != null) {
                    repository.upsertMediaAsset(asset)
                    if (addToTimeline) {
                        addAssetToTimeline(asset)
                    }
                    count++
                }
            }
            _isImporting.value = false
            refreshStorageUsage()
            if (count > 0) {
                postMessage(String.format(str().mediaImportedCount, count))
            } else {
                postMessage(str().mediaImportError)
            }
        }
    }

    fun addAssetToTimeline(asset: MediaAssetEntity) {
        val type = MediaType.entries.firstOrNull { it.name == asset.mediaTypeName } ?: MediaType.VIDEO
        val waveform = repository.decodeWaveform(asset.waveformJson)
        if (type == MediaType.AUDIO) {
            val newAudio = AudioClip(
                mediaAssetId = asset.id,
                sourcePath = asset.localPath,
                displayName = asset.displayName,
                startOffsetMs = _playheadMs.value,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                trackIndex = 1,
                waveform = waveform
            )
            commitTimeline { it.copy(audioClips = it.audioClips + newAudio) }
            selectAudioClip(newAudio.id)
        } else {
            val newClip = VideoClip(
                mediaAssetId = asset.id,
                sourcePath = asset.localPath,
                displayName = asset.displayName,
                mediaType = type,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                thumbnailPath = asset.thumbnailPath,
                hasAudio = asset.hasAudio,
                waveform = waveform
            )
            commitTimeline { it.copy(clips = it.clips + newClip) }
            selectClip(newClip.id)
        }
    }

    fun deleteMediaAsset(asset: MediaAssetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                File(asset.localPath).delete()
                asset.thumbnailPath?.let { File(it).delete() }
            } catch (_: Exception) {
            }
            repository.deleteMediaAsset(asset.id)
            refreshStorageUsage()
        }
    }

    // ==================== Clip Editing ====================

    private fun updateSelectedClip(recordUndo: Boolean = true, updater: (VideoClip) -> VideoClip) {
        val id = _selectedClipId.value ?: _timeline.value.clips.firstOrNull()?.id ?: return
        commitTimeline(recordUndo = recordUndo) { state ->
            state.copy(
                clips = state.clips.map { if (it.id == id) updater(it) else it }
            )
        }
    }

    fun currentSelectedClip(): VideoClip? {
        val id = _selectedClipId.value
        return _timeline.value.clips.firstOrNull { it.id == id }
            ?: _timeline.value.clips.firstOrNull()
    }

    fun splitSelectedClipAtPlayhead() {
        val state = _timeline.value
        val pair = state.clipAtTimelinePosition(_playheadMs.value)
        val clip = pair?.first ?: run {
            postMessage(str().selectClipFirst)
            return
        }
        val localEffectiveMs = pair.second
        if (localEffectiveMs < 200L || localEffectiveMs > clip.effectiveDurationMs - 200L) {
            postMessage(str().cannotSplitHere)
            return
        }
        val splitOffsetRaw = (localEffectiveMs * clip.speed).toLong()
        val splitSourceMs = (clip.trimStartMs + splitOffsetRaw)
            .coerceIn(clip.trimStartMs + 100L, clip.trimEndMs - 100L)

        val firstHalf = clip.copy(
            trimEndMs = splitSourceMs
        )
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitSourceMs,
            keyframes = emptyList()
        )
        val idx = state.clips.indexOfFirst { it.id == clip.id }
        if (idx < 0) return

        val updated = state.clips.toMutableList()
        updated[idx] = firstHalf
        updated.add(idx + 1, secondHalf)
        commitTimeline { it.copy(clips = updated) }
        selectClip(secondHalf.id)
    }

    fun trimSelectedClip(trimStartMs: Long, trimEndMs: Long) {
        updateSelectedClip(recordUndo = false) { clip ->
            val maxDur = if (clip.mediaType == MediaType.IMAGE) 60_000L else clip.sourceDurationMs
            val safeStart = trimStartMs.coerceIn(0L, (maxDur - 200L).coerceAtLeast(0L))
            val safeEnd = trimEndMs.coerceIn(safeStart + 200L, maxDur.coerceAtLeast(safeStart + 200L))
            clip.copy(
                trimStartMs = safeStart,
                trimEndMs = safeEnd,
                sourceDurationMs = if (clip.mediaType == MediaType.IMAGE) safeEnd else clip.sourceDurationMs
            )
        }
    }

    fun setSelectedClipSpeed(speed: Float) {
        updateSelectedClip { it.copy(speed = speed.coerceIn(0.25f, 4.0f)) }
    }

    fun setSelectedClipCropZoom(zoom: Float) {
        updateSelectedClip(recordUndo = false) { it.copy(cropZoom = zoom.coerceIn(1f, 3f)) }
    }

    fun setProjectAspectRatio(ratio: AspectRatioPreset) {
        commitTimeline { it.copy(aspectRatio = ratio) }
    }

    fun duplicateSelectedClip() {
        val clip = currentSelectedClip() ?: return
        val idx = _timeline.value.clips.indexOfFirst { it.id == clip.id }
        if (idx < 0) return
        val copy = clip.copy(id = UUID.randomUUID().toString())
        val updated = _timeline.value.clips.toMutableList()
        updated.add(idx + 1, copy)
        commitTimeline { it.copy(clips = updated) }
        selectClip(copy.id)
    }

    fun deleteSelectedClip() {
        val id = _selectedClipId.value ?: return
        val updated = _timeline.value.clips.filterNot { it.id == id }
        commitTimeline { it.copy(clips = updated) }
        _selectedClipId.value = updated.firstOrNull()?.id
    }

    fun moveSelectedClip(earlier: Boolean) {
        val state = _timeline.value
        val id = _selectedClipId.value ?: return
        val idx = state.clips.indexOfFirst { it.id == id }
        if (idx < 0) return
        val target = if (earlier) idx - 1 else idx + 1
        if (target !in state.clips.indices) return
        val list = state.clips.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        commitTimeline { it.copy(clips = list) }
        postMessage(str().clipReordered)
    }

    fun mergeWithNextClip() {
        val state = _timeline.value
        val clip = currentSelectedClip() ?: return
        val idx = state.clips.indexOfFirst { it.id == clip.id }
        if (idx < 0 || idx >= state.clips.lastIndex) {
            postMessage(str().cannotMergeLast)
            return
        }
        val next = state.clips[idx + 1]
        if (clip.sourcePath == next.sourcePath && clip.mediaType == MediaType.VIDEO) {
            val merged = clip.copy(
                trimStartMs = minOf(clip.trimStartMs, next.trimStartMs),
                trimEndMs = maxOf(clip.trimEndMs, next.trimEndMs)
            )
            val list = state.clips.toMutableList()
            list[idx] = merged
            list.removeAt(idx + 1)
            commitTimeline { it.copy(clips = list) }
            postMessage(str().mergedSuccess)
        } else {
            // Seamlessly bind as a combined transition sequence
            val list = state.clips.toMutableList()
            list[idx + 1] = next.copy(transitionIn = TransitionType.CROSS_DISSOLVE, transitionDurationMs = 450L)
            commitTimeline { it.copy(clips = list) }
            postMessage(str().mergedSuccess)
        }
    }

    fun reverseSelectedClip() {
        val clip = currentSelectedClip() ?: return
        if (clip.mediaType != MediaType.VIDEO) return
        if (clip.rawDurationMs > MAX_REVERSE_DURATION_MS) {
            postMessage(str().reverseMaxDurationError)
            return
        }
        viewModelScope.launch {
            _reverseProgress.value = 0.01f
            try {
                val revFile = videoReverser.reverseClip(
                    sourcePath = clip.sourcePath,
                    trimStartMs = clip.trimStartMs,
                    trimEndMs = clip.trimEndMs,
                    targetFps = 15,
                    onProgress = { p -> _reverseProgress.value = p }
                )
                val asset = mediaHelper.buildAssetFromFile(
                    file = revFile,
                    projectId = _activeProject.value?.id,
                    displayName = "↺ ${clip.displayName}",
                    mimeType = "video/mp4",
                    mediaType = MediaType.VIDEO
                )
                repository.upsertMediaAsset(asset)
                updateSelectedClip {
                    it.copy(
                        mediaAssetId = asset.id,
                        sourcePath = asset.localPath,
                        displayName = asset.displayName,
                        sourceDurationMs = asset.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = asset.durationMs,
                        isReversed = !it.isReversed,
                        thumbnailPath = asset.thumbnailPath,
                        hasAudio = false
                    )
                }
                refreshStorageUsage()
                postMessage(str().reverseComplete)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reverse failed", e)
                postMessage(e.localizedMessage ?: str().errorTitle)
            } finally {
                _reverseProgress.value = null
            }
        }
    }

    // ==================== Effects, Chroma Key, Masking, Transitions ====================

    fun updateColorGrading(grading: ColorGradingParams) {
        updateSelectedClip(recordUndo = false) { it.copy(colorGrading = grading) }
    }

    fun applyColorPreset(preset: ColorPreset) {
        updateSelectedClip { it.copy(colorGrading = ColorGradingParams.forPreset(preset)) }
    }

    fun updateChromaKey(chromaKey: ChromaKeyParams) {
        updateSelectedClip(recordUndo = false) { it.copy(chromaKey = chromaKey) }
    }

    fun updateMask(mask: MaskType) {
        updateSelectedClip { it.copy(maskType = mask) }
    }

    fun updateBlendMode(blend: BlendModeType) {
        updateSelectedClip { it.copy(blendMode = blend) }
    }

    fun updateTransition(type: TransitionType, durationMs: Long) {
        updateSelectedClip { it.copy(transitionIn = type, transitionDurationMs = durationMs.coerceIn(200L, 2000L)) }
    }

    // ==================== Transform & Keyframes ====================

    fun updateClipTransform(posX: Float, posY: Float, scale: Float, rotation: Float, opacity: Float) {
        updateSelectedClip(recordUndo = false) {
            it.copy(
                posX = posX.coerceIn(-1f, 1f),
                posY = posY.coerceIn(-1f, 1f),
                scale = scale.coerceIn(0.3f, 3f),
                rotation = rotation.coerceIn(-180f, 180f),
                opacity = opacity.coerceIn(0f, 1f)
            )
        }
    }

    fun addOrUpdateKeyframeAtPlayhead(easing: EasingType = EasingType.EASE_IN_OUT) {
        val state = _timeline.value
        val clip = currentSelectedClip() ?: return
        val offset = state.clipStartOffsetMs(clip.id)
        val localMs = (_playheadMs.value - offset).coerceIn(0L, clip.effectiveDurationMs)
        val eval = KeyframeEvaluator.evaluate(clip, localMs)
        val newKf = Keyframe(
            timeOffsetMs = localMs,
            posX = clip.posX.takeIf { clip.keyframes.isEmpty() } ?: eval.posX,
            posY = clip.posY.takeIf { clip.keyframes.isEmpty() } ?: eval.posY,
            scale = clip.scale.takeIf { clip.keyframes.isEmpty() } ?: eval.scale,
            rotation = clip.rotation.takeIf { clip.keyframes.isEmpty() } ?: eval.rotation,
            opacity = clip.opacity.takeIf { clip.keyframes.isEmpty() } ?: eval.opacity,
            easing = easing
        )
        updateSelectedClip {
            val filtered = it.keyframes.filterNot { k -> kotlin.math.abs(k.timeOffsetMs - localMs) < 120L }
            it.copy(keyframes = (filtered + newKf).sortedBy { k -> k.timeOffsetMs })
        }
        postMessage("${str().keyframeAddedAt} ${formatTimecode(localMs, state.fps)}")
    }

    fun removeKeyframe(kfId: String) {
        updateSelectedClip { clip ->
            clip.copy(keyframes = clip.keyframes.filterNot { it.id == kfId })
        }
    }

    // ==================== Text & Subtitles ====================

    fun addTextOverlay(text: String, isSubtitle: Boolean) {
        val overlay = TextOverlay(
            text = text.ifBlank { if (isSubtitle) "ترجمة جديدة" else "عنوان سينمائي" },
            startMs = _playheadMs.value,
            durationMs = 3000L,
            posY = if (isSubtitle) 0.68f else 0.0f,
            fontSizeSp = if (isSubtitle) 22f else 32f,
            isSubtitle = isSubtitle
        )
        commitTimeline { it.copy(textOverlays = it.textOverlays + overlay) }
        selectTextOverlay(overlay.id)
    }

    fun updateTextOverlay(updated: TextOverlay) {
        commitTimeline(recordUndo = false) { state ->
            state.copy(textOverlays = state.textOverlays.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteTextOverlay(id: String) {
        commitTimeline { state ->
            state.copy(textOverlays = state.textOverlays.filterNot { it.id == id })
        }
        if (_selectedTextId.value == id) _selectedTextId.value = null
    }

    fun addOverlaysBatch(captions: List<TextOverlay>) {
        if (captions.isEmpty()) return
        commitTimeline { state ->
            state.copy(textOverlays = state.textOverlays + captions)
        }
    }

    // ==================== Audio Studio ====================

    fun updateSelectedAudioEq(eq: AudioEqParams) {
        val audioId = _selectedAudioId.value
        if (audioId != null) {
            commitTimeline(recordUndo = false) { state ->
                state.copy(audioClips = state.audioClips.map { if (it.id == audioId) it.copy(audioEq = eq) else it })
            }
        } else {
            updateSelectedClip(recordUndo = false) { it.copy(audioEq = eq) }
        }
    }

    fun deleteSelectedAudioClip() {
        val audioId = _selectedAudioId.value ?: return
        commitTimeline { state ->
            state.copy(audioClips = state.audioClips.filterNot { it.id == audioId })
        }
        _selectedAudioId.value = null
    }

    fun extractAudioFromSelectedClip() {
        val clip = currentSelectedClip() ?: run {
            postMessage(str().selectClipFirst)
            return
        }
        if (clip.mediaType != MediaType.VIDEO || !clip.hasAudio) {
            postMessage(str().noAudioTrackFound)
            return
        }
        viewModelScope.launch {
            _isImporting.value = true
            val outFile = mediaHelper.extractAudioTrackToM4a(
                videoPath = clip.sourcePath,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.trimEndMs
            )
            if (outFile == null) {
                _isImporting.value = false
                postMessage(str().noAudioTrackFound)
                return@launch
            }
            val asset = mediaHelper.buildAssetFromFile(
                file = outFile,
                projectId = _activeProject.value?.id,
                displayName = "♪ ${clip.displayName}",
                mimeType = "audio/mp4",
                mediaType = MediaType.AUDIO
            )
            repository.upsertMediaAsset(asset)
            val startOffset = _timeline.value.clipStartOffsetMs(clip.id)
            val newAudio = AudioClip(
                mediaAssetId = asset.id,
                sourcePath = asset.localPath,
                displayName = asset.displayName,
                startOffsetMs = startOffset,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                trackIndex = 0,
                waveform = repository.decodeWaveform(asset.waveformJson)
            )
            commitTimeline { it.copy(audioClips = it.audioClips + newAudio) }
            selectAudioClip(newAudio.id)
            _isImporting.value = false
            refreshStorageUsage()
            postMessage(str().audioExtractedSuccess)
        }
    }

    fun startVoiceOverRecording() {
        voiceRecordOffsetMs = _playheadMs.value
        val file = voiceRecorder.startRecording()
        if (file == null) {
            postMessage(str().errorTitle)
            return
        }
        _isRecordingVoice.value = true
        _recordingElapsedMs.value = 0L
        recordMeterJob?.cancel()
        recordMeterJob = viewModelScope.launch {
            while (_isRecordingVoice.value) {
                _recordingElapsedMs.value = voiceRecorder.elapsedMs()
                _recordingAmplitude.value = voiceRecorder.maxAmplitudeNormalized()
                delay(80L)
            }
        }
    }

    fun stopVoiceOverRecording() {
        if (!_isRecordingVoice.value) return
        _isRecordingVoice.value = false
        recordMeterJob?.cancel()
        _recordingAmplitude.value = 0f
        val recorded = voiceRecorder.stopRecording() ?: return

        viewModelScope.launch {
            val asset = mediaHelper.buildAssetFromFile(
                file = recorded,
                projectId = _activeProject.value?.id,
                displayName = "🎙 تعليق صوتي",
                mimeType = "audio/mp4",
                mediaType = MediaType.AUDIO
            )
            repository.upsertMediaAsset(asset)
            val audioClip = AudioClip(
                mediaAssetId = asset.id,
                sourcePath = asset.localPath,
                displayName = asset.displayName,
                startOffsetMs = voiceRecordOffsetMs,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                trackIndex = 1,
                waveform = repository.decodeWaveform(asset.waveformJson)
            )
            commitTimeline { it.copy(audioClips = it.audioClips + audioClip) }
            selectAudioClip(audioClip.id)
            refreshStorageUsage()
            postMessage(str().voiceOverSaved)
        }
    }

    fun runSilenceDetection() {
        val selectedAudio = _timeline.value.audioClips.firstOrNull { it.id == _selectedAudioId.value }
        val clip = currentSelectedClip()
        val path = selectedAudio?.sourcePath ?: clip?.takeIf { it.hasAudio }?.sourcePath ?: run {
            postMessage(str().noAudioTrackFound)
            return
        }
        viewModelScope.launch {
            _isDetectingSilence.value = true
            val found = mediaHelper.detectSilentSegments(path)
            _silentSegments.value = found
            _isDetectingSilence.value = false
            if (found.isEmpty()) postMessage(str().noSilenceFound)
        }
    }

    fun runSceneDetection() {
        val clip = currentSelectedClip()?.takeIf { it.mediaType == MediaType.VIDEO } ?: run {
            postMessage(str().noTimelineClipsToAnalyze)
            return
        }
        viewModelScope.launch {
            _isDetectingScenes.value = true
            val scenes = mediaHelper.detectSceneChanges(clip.sourcePath, clip.sourceDurationMs)
            _detectedScenes.value = scenes
            _isDetectingScenes.value = false
            if (scenes.isEmpty()) postMessage(str().noScenesFound)
        }
    }

    // ==================== Export Studio ====================

    fun openExportStudio() {
        val project = _activeProject.value ?: return
        _isPlaying.value = false
        flushSaveNow(markDirty = false)
        _exportSettings.value = ExportSettings(
            resolution = _timeline.value.resolution,
            fps = _timeline.value.fps,
            bitrateMbps = if (_timeline.value.resolution == ResolutionPreset.UHD_4K) 24 else 12
        )
        _exportState.value = ExportUiState.Idle
        _destination.value = AppDestination.Export(project.id)
    }

    fun updateExportSettings(settings: ExportSettings) {
        _exportSettings.value = settings
    }

    fun startExport() {
        val project = _activeProject.value ?: return
        val tl = _timeline.value
        if (tl.clips.isEmpty()) {
            _exportState.value = ExportUiState.Error(str().exportEmptyTimelineError)
            return
        }
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0f)
            try {
                val result = exportEngine.exportTimelineWithProgress(
                    projectName = project.name,
                    timeline = tl,
                    settings = _exportSettings.value,
                    onProgress = { progress ->
                        _exportState.value = ExportUiState.Exporting(progress)
                    }
                )
                refreshStorageUsage()
                _exportState.value = ExportUiState.Success(result)
            } catch (e: CancellationException) {
                _exportState.value = ExportUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: str().exportFailedTitle)
            }
        }
    }

    fun cancelExport() {
        exportEngine.cancelExport()
        exportJob?.cancel()
        _exportState.value = ExportUiState.Idle
    }

    // ==================== AI Tools (Firebase AI Logic + Nano Banana) ====================

    fun generateAiSubtitles(scriptOrTopic: String) {
        if (scriptOrTopic.isBlank()) return
        viewModelScope.launch {
            _aiSubtitlesState.value = AiSubtitlesState.Loading
            try {
                val targetDur = _timeline.value.videoDurationMs.coerceAtLeast(10_000L)
                val captions = aiRepository.generateSubtitles(
                    scriptOrTopic = scriptOrTopic,
                    totalDurationMs = targetDur,
                    language = settings.value.language
                )
                _aiSubtitlesState.value = AiSubtitlesState.Ready(captions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI subtitles failed", e)
                _aiSubtitlesState.value = AiSubtitlesState.Error(e.localizedMessage ?: str().errorTitle)
            }
        }
    }

    fun analyzeCurrentFrameWithAi() {
        val clip = currentSelectedClip() ?: run {
            _aiAnalysisState.value = AiAnalysisState.Error(str().noTimelineClipsToAnalyze)
            return
        }
        viewModelScope.launch {
            _aiAnalysisState.value = AiAnalysisState.Loading
            try {
                val offset = _timeline.value.clipStartOffsetMs(clip.id)
                val localMs = (_playheadMs.value - offset).coerceAtLeast(0L)
                val sourceMs = (clip.trimStartMs + (localMs * clip.speed).toLong())
                    .coerceIn(clip.trimStartMs, clip.trimEndMs)
                val bitmap = mediaHelper.extractFrameBitmap(clip.sourcePath, sourceMs, maxDimension = 960)
                    ?: throw IllegalStateException(str().noTimelineClipsToAnalyze)

                val result = aiRepository.analyzeVideoFrame(bitmap, settings.value.language)
                _aiAnalysisState.value = AiAnalysisState.Ready(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI frame analysis failed", e)
                _aiAnalysisState.value = AiAnalysisState.Error(e.localizedMessage ?: str().errorTitle)
            }
        }
    }

    fun generateNanoBananaAsset(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _nanoBananaState.value = NanoBananaState.Loading
            try {
                val bmp = aiRepository.generateVisualAsset(prompt)
                _nanoBananaState.value = NanoBananaState.Ready(bmp, prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nano Banana generation failed", e)
                _nanoBananaState.value = NanoBananaState.Error(e.localizedMessage ?: str().errorTitle)
            }
        }
    }

    fun addGeneratedBitmapToTimeline(bitmap: Bitmap, label: String) {
        viewModelScope.launch {
            val asset = mediaHelper.importBitmapAsset(
                bitmap = bitmap,
                displayName = label.take(28).ifBlank { "Nano Banana" },
                projectId = _activeProject.value?.id
            )
            repository.upsertMediaAsset(asset)
            addAssetToTimeline(asset)
            refreshStorageUsage()
            postMessage(String.format(str().mediaImportedCount, 1))
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorder.stopRecording()
        exportEngine.cancelExport()
    }
}
