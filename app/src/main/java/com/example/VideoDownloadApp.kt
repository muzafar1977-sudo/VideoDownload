package com.example

import android.app.Application
import com.example.data.engine.EngineUpdateResult
import com.example.data.engine.MediaEngine
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsRepository
import com.example.service.DownloadController
import com.example.service.DownloadForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VideoDownloadApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var mediaEngine: MediaEngine
        private set
    lateinit var downloadController: DownloadController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        DownloadForegroundService.createChannels(this)
        database = AppDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        mediaEngine = MediaEngine(this)
        downloadController = DownloadController(
            context = this,
            mediaEngine = mediaEngine,
            downloadDao = database.downloadDao()
        )

        // Initialize yt-dlp silently and perform daily auto-update check in background
        appScope.launch {
            try {
                mediaEngine.ensureInitialized()
                val settings = settingsRepository.currentSettings()
                val oneDayMillis = 24L * 60L * 60L * 1000L
                val now = System.currentTimeMillis()
                if (now - settings.lastEngineUpdateCheckMillis >= oneDayMillis) {
                    when (val result = mediaEngine.checkAndUpdateEngine()) {
                        is EngineUpdateResult.Updated ->
                            settingsRepository.setEngineVersion(result.newVersion, now)
                        is EngineUpdateResult.AlreadyUpToDate ->
                            settingsRepository.setEngineVersion(result.currentVersion, now)
                        EngineUpdateResult.Failed ->
                            settingsRepository.markEngineChecked(now)
                    }
                }
            } catch (_: Throwable) {
                // Keep existing engine, never crash on start
            }
        }
    }
}
