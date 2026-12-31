package com.example

import android.app.Application
import android.util.Log
import android.widget.Toast
import com.example.data.engine.EngineUpdateResult
import com.example.data.engine.MediaEngine
import com.example.data.i18n.stringsForLanguage
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.DownloadStatus
import com.example.service.DownloadController
import com.example.service.DownloadForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

        // Initialize yt-dlp on background thread and check official GitHub releases on every start.
        // Works on Wi-Fi and mobile data; never blocks active downloads; stays silent on failure.
        appScope.launch {
            try {
                val ready = mediaEngine.ensureInitialized()
                val now = System.currentTimeMillis()
                if (ready) {
                    val realVersion = mediaEngine.getCurrentEngineVersion()
                    if (realVersion != "unknown") {
                        settingsRepository.setEngineVersion(realVersion, now)
                    }
                }

                val result = mediaEngine.checkAndUpdateEngine(
                    waitIfDownloading = {
                        downloadController.activeDownloads.first { list ->
                            list.none { it.status == DownloadStatus.DOWNLOADING }
                        }
                    }
                )
                val updatedTime = System.currentTimeMillis()
                when (result) {
                    is EngineUpdateResult.Updated -> {
                        settingsRepository.setEngineVersion(result.newVersion, updatedTime)
                        val lang = settingsRepository.currentSettings().language
                        val msg = "${stringsForLanguage(lang).engineUpdatedMsg} (${result.newVersion})"
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@VideoDownloadApp, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    is EngineUpdateResult.AlreadyUpToDate -> {
                        if (result.currentVersion != "unknown") {
                            settingsRepository.setEngineVersion(result.currentVersion, updatedTime)
                        }
                    }
                    EngineUpdateResult.Failed -> {
                        settingsRepository.markEngineChecked(updatedTime)
                    }
                }
            } catch (t: Throwable) {
                Log.w("VideoDownloadApp", "Silent background engine init/update error: ${t.message}", t)
            }
        }
    }
}
