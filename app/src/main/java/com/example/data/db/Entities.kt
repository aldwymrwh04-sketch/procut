package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aspectRatioName: String,
    val fps: Int,
    val resolutionName: String,
    val timelineJson: String,
    val thumbnailPath: String? = null,
    val clipCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val isDirtyRecovery: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val mediaTypeName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean,
    val sizeBytes: Long,
    val thumbnailPath: String? = null,
    val waveformJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
)
