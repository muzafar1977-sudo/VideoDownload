package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * Strictly the 5 supported social media platforms.
 */
enum class SupportedPlatform(val id: String) {
    FACEBOOK("facebook"),
    YOUTUBE("youtube"),
    INSTAGRAM("instagram"),
    TIKTOK("tiktok"),
    SNAPCHAT("snapchat");

    companion object {
        fun fromId(id: String): SupportedPlatform =
            entries.firstOrNull { it.id == id } ?: YOUTUBE
    }
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    KURDISH("ckb", "کوردی", true),
    ARABIC("ar", "عربي", true),
    ENGLISH("en", "English", false);

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: KURDISH
    }
}

enum class NetworkPreference(val code: String) {
    WIFI_AND_DATA("both"),
    WIFI_ONLY("wifi");

    companion object {
        fun fromCode(code: String): NetworkPreference =
            entries.firstOrNull { it.code == code } ?: WIFI_AND_DATA
    }
}

enum class AudioFormat(val extension: String, val displayLabel: String) {
    MP3("mp3", "MP3"),
    M4A("m4a", "M4A")
}

enum class AudioQuality(val kbps: Int) {
    HIGH(320),
    MEDIUM(256),
    STANDARD(128);

    companion object {
        fun fromKbps(kbps: Int): AudioQuality =
            entries.firstOrNull { it.kbps == kbps } ?: HIGH
    }
}

enum class DownloadTab {
    ALL,
    VIDEO,
    AUDIO
}

enum class AppDestination(val route: String) {
    HOME("home"),
    PREVIEW("preview"),
    AUDIO("audio"),
    DOWNLOADS("downloads"),
    SETTINGS("settings")
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Immutable
data class VideoQualityOption(
    val height: Int,
    val label: String,
    val subLabel: String,
    val formatId: String,
    val estimatedSizeBytes: Long,
    val isHd: Boolean
)

@Immutable
data class MediaInfo(
    val url: String,
    val platform: SupportedPlatform,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDate: String,
    val thumbnailUrl: String?,
    val qualities: List<VideoQualityOption>,
    val isAudioAvailable: Boolean = true,
    val estimatedAudioBytesBase: Long = 0L,
    val directMediaUrl: String? = null
)

@Immutable
data class ActiveDownload(
    val taskId: String,
    val url: String,
    val title: String,
    val platform: SupportedPlatform,
    val thumbnailUrl: String?,
    val isAudio: Boolean,
    val formatLabel: String,
    val qualityLabel: String,
    val durationSeconds: Long,
    val progressPercent: Int,
    val speedBytesPerSec: Long,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val etaSeconds: Long,
    val status: DownloadStatus,
    val errorMessage: String? = null
)

@Immutable
data class DownloadRecord(
    val id: Long,
    val title: String,
    val fileName: String,
    val filePath: String,
    val contentUri: String,
    val platform: SupportedPlatform,
    val isAudio: Boolean,
    val format: String,
    val quality: String,
    val sizeBytes: Long,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val createdAtMillis: Long
)

@Immutable
data class DeviceStorageStats(
    val totalDeviceBytes: Long,
    val usedDeviceBytes: Long,
    val availableDeviceBytes: Long
)

@Immutable
data class AppSettings(
    val networkPreference: NetworkPreference = NetworkPreference.WIFI_AND_DATA,
    val defaultVideoQuality: Int = 1080,
    val defaultAudioQuality: AudioQuality = AudioQuality.HIGH,
    val darkMode: Boolean = true,
    val language: AppLanguage = AppLanguage.KURDISH,
    val engineVersion: String = "0.18.1",
    val lastEngineUpdateCheckMillis: Long = 0L,
    val downloadFolderLabel: String = "Download/ڤیدیۆ داونلۆد"
)

@Immutable
data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isUpdateAvailable: Boolean
)
