package com.example.service

import android.content.Context
import android.util.Log
import com.example.data.engine.Formatters
import com.example.data.engine.InstagramCookieManager
import com.example.data.engine.MediaEngine
import com.example.data.engine.MediaStoreSaver
import com.example.data.i18n.AppStrings
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.model.ActiveDownload
import com.example.data.model.AudioFormat
import com.example.data.model.AudioQuality
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaInfo
import com.example.data.model.SupportedPlatform
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class DownloadTaskConfig(
    val info: MediaInfo,
    val isAudio: Boolean,
    val videoHeight: Int,
    val estimatedTotalBytes: Long,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val customBaseName: String = info.title
)

class DownloadController(
    private val context: Context,
    private val mediaEngine: MediaEngine,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val taskConfigs = ConcurrentHashMap<String, DownloadTaskConfig>()

    private val _activeDownloads = MutableStateFlow<List<ActiveDownload>>(emptyList())
    val activeDownloads: StateFlow<List<ActiveDownload>> = _activeDownloads.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun enqueueDownload(config: DownloadTaskConfig, strings: AppStrings): String {
        val taskId = UUID.randomUUID().toString().take(8)
        taskConfigs[taskId] = config

        val qualityLabel = if (config.isAudio) {
            "${config.audioQuality.kbps}kbps"
        } else {
            "${config.videoHeight}p"
        }
        val formatLabel = if (config.isAudio) config.audioFormat.displayLabel else "MP4"

        val initial = ActiveDownload(
            taskId = taskId,
            url = config.info.url,
            title = config.customBaseName.ifBlank { config.info.title },
            platform = config.info.platform,
            thumbnailUrl = config.info.thumbnailUrl,
            isAudio = config.isAudio,
            formatLabel = formatLabel,
            qualityLabel = qualityLabel,
            durationSeconds = config.info.durationSeconds,
            progressPercent = 0,
            speedBytesPerSec = 0L,
            downloadedBytes = 0L,
            totalBytes = config.estimatedTotalBytes,
            etaSeconds = 0L,
            status = DownloadStatus.DOWNLOADING
        )
        _activeDownloads.update { listOf(initial) + it }
        launchTask(taskId, config, strings)
        return taskId
    }

    private fun launchTask(taskId: String, config: DownloadTaskConfig, strings: AppStrings) {
        val startTime = System.currentTimeMillis()
        val tempDir = File(context.cacheDir, "dl_tmp_$taskId").apply { if (!exists()) mkdirs() }

        val job = scope.launch {
            try {
                val directUrl = config.info.directMediaUrl
                if (!directUrl.isNullOrBlank()) {
                    val directTarget = File(tempDir, "snap_$taskId.mp4")
                    var lastNotifTime = 0L
                    val dlRes = mediaEngine.downloadDirectMedia(directUrl, directTarget) { pct, dl, tot, speed, eta ->
                        updateTask(taskId) {
                            it.copy(
                                progressPercent = pct,
                                downloadedBytes = dl,
                                totalBytes = tot,
                                speedBytesPerSec = speed,
                                etaSeconds = eta,
                                status = DownloadStatus.DOWNLOADING
                            )
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastNotifTime > 900L || pct == 100) {
                            lastNotifTime = now
                            val activeCount = _activeDownloads.value.count {
                                it.status == DownloadStatus.DOWNLOADING
                            }.coerceAtLeast(1)
                            DownloadForegroundService.notifyProgress(
                                context = context,
                                title = config.customBaseName.ifBlank { config.info.title },
                                progress = pct,
                                activeCount = activeCount
                            )
                        }
                    }
                    dlRes.getOrThrow()
                } else {
                    if (!mediaEngine.ensureInitialized()) {
                        val detail = mediaEngine.lastInitError ?: "unknown error"
                        Log.e("DownloadController", "yt-dlp init failed before download: $detail")
                        val fullMsg = "${strings.errEngineBusy}\nyt-dlp init failed: $detail"
                        updateTask(taskId) {
                            it.copy(status = DownloadStatus.FAILED, errorMessage = fullMsg)
                        }
                        _events.tryEmit(fullMsg)
                        return@launch
                    }

                    val request = mediaEngine.buildDownloadRequest(
                        taskId = taskId,
                        url = config.info.url,
                        platform = config.info.platform,
                        outputDir = tempDir,
                        isAudio = config.isAudio,
                        videoHeight = config.videoHeight,
                        audioFormat = config.audioFormat,
                        audioQuality = config.audioQuality,
                        desiredFileBase = config.customBaseName.ifBlank { config.info.title }
                    )

                    var lastNotifTime = 0L
                    try {
                        YoutubeDL.getInstance().execute(request, taskId) { progress, etaInSeconds, line ->
                            val pct = progress.toInt().coerceIn(0, 100)
                            val totalEst = config.estimatedTotalBytes.coerceAtLeast(1L)
                            val downloadedEst = (totalEst * pct) / 100L
                            val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000.0).coerceAtLeast(0.5)
                            val speedEst = parseSpeedBytes(line) ?: (downloadedEst / elapsedSec).toLong()

                            updateTask(taskId) {
                                it.copy(
                                    progressPercent = pct,
                                    downloadedBytes = downloadedEst,
                                    totalBytes = totalEst,
                                    speedBytesPerSec = speedEst.coerceAtLeast(0L),
                                    etaSeconds = etaInSeconds.coerceAtLeast(0L),
                                    status = DownloadStatus.DOWNLOADING
                                )
                            }

                            val now = System.currentTimeMillis()
                            if (now - lastNotifTime > 900L || pct == 100) {
                                lastNotifTime = now
                                val activeCount = _activeDownloads.value.count {
                                    it.status == DownloadStatus.DOWNLOADING
                                }.coerceAtLeast(1)
                                DownloadForegroundService.notifyProgress(
                                    context = context,
                                    title = config.customBaseName.ifBlank { config.info.title },
                                    progress = pct,
                                    activeCount = activeCount
                                )
                            }
                        }
                    } catch (ytErr: Throwable) {
                        if (config.info.platform == SupportedPlatform.SNAPCHAT && !config.isAudio) {
                            val fb = mediaEngine.extractSnapchatFallback(config.info.url, strings)
                            val fbUrl = fb.getOrNull()?.directMediaUrl
                            if (!fbUrl.isNullOrBlank()) {
                                val directTarget = File(tempDir, "snap_$taskId.mp4")
                                mediaEngine.downloadDirectMedia(fbUrl, directTarget) { pct, dl, tot, speed, eta ->
                                    updateTask(taskId) {
                                        it.copy(
                                            progressPercent = pct,
                                            downloadedBytes = dl,
                                            totalBytes = tot,
                                            speedBytesPerSec = speed,
                                            etaSeconds = eta,
                                            status = DownloadStatus.DOWNLOADING
                                        )
                                    }
                                }.getOrThrow()
                            } else {
                                val fbErr = fb.exceptionOrNull()?.message.orEmpty()
                                throw IllegalStateException("${ytErr.message} | fallback: $fbErr", ytErr)
                            }
                        } else {
                            throw ytErr
                        }
                    }
                }

                val producedFile = tempDir.listFiles()
                    ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                    ?.maxByOrNull { it.length() }

                if (producedFile == null || producedFile.length() == 0L) {
                    throw IllegalStateException(strings.errDownloadFailed)
                }

                val cleanTitle = Formatters.cleanVideoTitle(
                    config.customBaseName.ifBlank { config.info.title }
                )
                val ext = if (config.isAudio) config.audioFormat.extension else producedFile.extension.ifBlank { "mp4" }
                val saved = MediaStoreSaver.saveToPublicDownloads(
                    context = context,
                    sourceFile = producedFile,
                    desiredBaseName = cleanTitle,
                    extension = ext,
                    isAudio = config.isAudio
                )
                tempDir.deleteRecursively()

                downloadDao.insert(
                    DownloadEntity(
                        title = cleanTitle,
                        fileName = saved.finalFileName,
                        filePath = saved.filePath,
                        contentUri = saved.contentUri,
                        platformId = config.info.platform.id,
                        isAudio = config.isAudio,
                        format = if (config.isAudio) config.audioFormat.displayLabel else "MP4",
                        quality = if (config.isAudio) "${config.audioQuality.kbps}kbps" else "${config.videoHeight}p",
                        sizeBytes = saved.sizeBytes,
                        durationSeconds = config.info.durationSeconds,
                        thumbnailUrl = config.info.thumbnailUrl,
                        createdAtMillis = System.currentTimeMillis()
                    )
                )

                _activeDownloads.update { list -> list.filterNot { it.taskId == taskId } }
                activeJobs.remove(taskId)
                taskConfigs.remove(taskId)
                DownloadForegroundService.notifyCompleted(
                    context = context,
                    title = config.customBaseName.ifBlank { config.info.title },
                    uriString = saved.contentUri,
                    isAudio = config.isAudio
                )
                _events.tryEmit(if (config.isAudio) strings.msgAudioComplete else strings.msgDownloadComplete)
                stopServiceIfIdle()
            } catch (_: CancellationException) {
                // Handled by pause or cancel caller
                stopServiceIfIdle()
            } catch (t: Throwable) {
                val fullError = mediaEngine.formatFullYtDlpError(t.message.orEmpty())
                Log.e("DownloadController", "Download failed (${config.info.platform}):\n$fullError", t)
                val needsIgLogin = config.info.platform == SupportedPlatform.INSTAGRAM &&
                    !InstagramCookieManager.hasValidSession(context) &&
                    (fullError.contains("Traceback", ignoreCase = true) ||
                        fullError.contains("cookies", ignoreCase = true) ||
                        fullError.contains("login", ignoreCase = true) ||
                        fullError.contains("empty media", ignoreCase = true))
                val displayError = if (needsIgLogin) {
                    strings.errInstagramNeedsLogin
                } else {
                    val localized = mediaEngine.mapErrorToLocalized(fullError, strings)
                    if (fullError.isNotBlank()) "$localized\n$fullError" else localized
                }
                updateTask(taskId) {
                    it.copy(status = DownloadStatus.FAILED, errorMessage = displayError)
                }
                activeJobs.remove(taskId)
                _events.tryEmit(if (needsIgLogin) strings.errInstagramNeedsLogin else mediaEngine.mapErrorToLocalized(fullError, strings))
                stopServiceIfIdle()
            }
        }
        activeJobs[taskId] = job
    }

    fun pauseDownload(taskId: String) {
        try {
            YoutubeDL.getInstance().destroyProcessById(taskId)
        } catch (_: Throwable) {
        }
        activeJobs.remove(taskId)?.cancel()
        updateTask(taskId) { it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L) }
        stopServiceIfIdle()
    }

    fun resumeDownload(taskId: String, strings: AppStrings) {
        val config = taskConfigs[taskId] ?: return
        updateTask(taskId) { it.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null) }
        launchTask(taskId, config, strings)
    }

    fun cancelDownload(taskId: String) {
        try {
            YoutubeDL.getInstance().destroyProcessById(taskId)
        } catch (_: Throwable) {
        }
        activeJobs.remove(taskId)?.cancel()
        taskConfigs.remove(taskId)
        _activeDownloads.update { list -> list.filterNot { it.taskId == taskId } }
        try {
            File(context.cacheDir, "dl_tmp_$taskId").deleteRecursively()
        } catch (_: Exception) {
        }
        stopServiceIfIdle()
    }

    private fun updateTask(taskId: String, transform: (ActiveDownload) -> ActiveDownload) {
        _activeDownloads.update { list ->
            list.map { if (it.taskId == taskId) transform(it) else it }
        }
    }

    private fun stopServiceIfIdle() {
        val anyRunning = _activeDownloads.value.any { it.status == DownloadStatus.DOWNLOADING }
        if (!anyRunning) {
            DownloadForegroundService.stop(context)
        }
    }

    private fun parseSpeedBytes(line: String): Long? {
        val match = Regex("""(\d+(?:\.\d+)?)\s*(KiB|MiB|GiB|KB|MB|GB)/s""", RegexOption.IGNORE_CASE)
            .find(line) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].lowercase()
        val multiplier = when {
            unit.startsWith("g") -> 1024.0 * 1024.0 * 1024.0
            unit.startsWith("m") -> 1024.0 * 1024.0
            else -> 1024.0
        }
        return (value * multiplier).toLong()
    }
}
