package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DownloadRecord
import com.example.data.model.SupportedPlatform

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val fileName: String,
    val filePath: String,
    val contentUri: String,
    val platformId: String,
    val isAudio: Boolean,
    val format: String,
    val quality: String,
    val sizeBytes: Long,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): DownloadRecord = DownloadRecord(
        id = id,
        title = title,
        fileName = fileName,
        filePath = filePath,
        contentUri = contentUri,
        platform = SupportedPlatform.fromId(platformId),
        isAudio = isAudio,
        format = format,
        quality = quality,
        sizeBytes = sizeBytes,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
        createdAtMillis = createdAtMillis
    )
}
