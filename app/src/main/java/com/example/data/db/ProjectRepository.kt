package com.example.data.db

import com.example.data.model.AspectRatioPreset
import com.example.data.model.ExportableProjectFile
import com.example.data.model.ResolutionPreset
import com.example.data.model.TimelineState
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val mediaAssetDao: MediaAssetDao
) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val timelineAdapter = moshi.adapter(TimelineState::class.java)
    private val projectFileAdapter = moshi.adapter(ExportableProjectFile::class.java)
    private val floatListType = Types.newParameterizedType(List::class.java, Float::class.javaObjectType)
    private val waveformAdapter = moshi.adapter<List<Float>>(floatListType)

    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjects()
    val allMediaAssets: Flow<List<MediaAssetEntity>> = mediaAssetDao.getAllAssets()

    suspend fun createProject(
        name: String,
        aspectRatio: AspectRatioPreset,
        fps: Int,
        resolution: ResolutionPreset = ResolutionPreset.FHD_1080
    ): ProjectEntity {
        val now = System.currentTimeMillis()
        val initialTimeline = TimelineState(
            aspectRatio = aspectRatio,
            fps = fps,
            resolution = resolution
        )
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "مشروع جديد" },
            aspectRatioName = aspectRatio.name,
            fps = fps,
            resolutionName = resolution.name,
            timelineJson = timelineAdapter.toJson(initialTimeline),
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(entity)
        return entity
    }

    suspend fun getProject(id: String): ProjectEntity? = projectDao.getProjectById(id)

    suspend fun getLastDirtyProject(): ProjectEntity? = projectDao.getLastDirtyProject()

    suspend fun clearRecoveryFlag(id: String) = projectDao.clearRecoveryFlag(id)

    suspend fun saveTimeline(projectId: String, state: TimelineState, markDirty: Boolean = false) {
        val existing = projectDao.getProjectById(projectId) ?: return
        val thumb = state.clips.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
        val updated = existing.copy(
            aspectRatioName = state.aspectRatio.name,
            fps = state.fps,
            resolutionName = state.resolution.name,
            timelineJson = timelineAdapter.toJson(state),
            thumbnailPath = thumb,
            clipCount = state.clips.size,
            totalDurationMs = state.totalDurationMs,
            isDirtyRecovery = markDirty,
            updatedAt = System.currentTimeMillis()
        )
        projectDao.upsertProject(updated)
    }

    suspend fun renameProject(projectId: String, newName: String) {
        val existing = projectDao.getProjectById(projectId) ?: return
        projectDao.upsertProject(
            existing.copy(
                name = newName.trim().ifBlank { existing.name },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun duplicateProject(projectId: String): ProjectEntity? {
        val existing = projectDao.getProjectById(projectId) ?: return null
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            name = "${existing.name} (نسخة)",
            isDirtyRecovery = false,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(copy)
        return copy
    }

    suspend fun deleteProject(projectId: String) = projectDao.deleteProjectById(projectId)

    fun decodeTimeline(json: String): TimelineState {
        return try {
            timelineAdapter.fromJson(json) ?: TimelineState()
        } catch (_: Exception) {
            TimelineState()
        }
    }

    fun exportProjectToJson(project: ProjectEntity): String {
        val timeline = decodeTimeline(project.timelineJson)
        val fileObj = ExportableProjectFile(
            formatVersion = 1,
            app = "ProCut Studio",
            name = project.name,
            timeline = timeline
        )
        return projectFileAdapter.toJson(fileObj)
    }

    suspend fun importProjectFromJson(json: String): ProjectEntity? {
        val parsed = projectFileAdapter.fromJson(json) ?: return null
        val now = System.currentTimeMillis()
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = parsed.name,
            aspectRatioName = parsed.timeline.aspectRatio.name,
            fps = parsed.timeline.fps,
            resolutionName = parsed.timeline.resolution.name,
            timelineJson = timelineAdapter.toJson(parsed.timeline),
            thumbnailPath = parsed.timeline.clips.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath,
            clipCount = parsed.timeline.clips.size,
            totalDurationMs = parsed.timeline.totalDurationMs,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(entity)
        return entity
    }

    suspend fun upsertMediaAsset(asset: MediaAssetEntity) = mediaAssetDao.upsertAsset(asset)

    suspend fun deleteMediaAsset(id: String) = mediaAssetDao.deleteAssetById(id)

    fun encodeWaveform(samples: List<Float>): String = waveformAdapter.toJson(samples)

    fun decodeWaveform(json: String): List<Float> {
        return try {
            waveformAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
