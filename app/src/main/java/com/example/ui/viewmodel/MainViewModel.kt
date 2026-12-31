package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VideoDownloadApp
import com.example.data.engine.AppUpdateChecker
import com.example.data.engine.EngineInitState
import com.example.data.engine.EngineUpdateResult
import com.example.data.engine.Formatters
import com.example.data.engine.InstagramCookieManager
import com.example.data.engine.MediaStoreSaver
import com.example.data.engine.NetworkCheckResult
import com.example.data.engine.NetworkChecker
import com.example.data.engine.PlatformUrlParser
import com.example.data.i18n.stringsForLanguage
import com.example.data.model.ActiveDownload
import com.example.data.model.AppDestination
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AudioFormat
import com.example.data.model.AudioQuality
import com.example.data.model.DeviceStorageStats
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadTab
import com.example.data.model.MediaInfo
import com.example.data.model.NetworkPreference
import com.example.data.model.SupportedPlatform
import com.example.service.DownloadTaskConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import com.example.data.engine.LocalizedEngineException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val urlInput: String = "",
    val detectedPlatform: SupportedPlatform? = null,
    val isLinkFoundFromClipboard: Boolean = false,
    val linkFoundCardDismissed: Boolean = false,
    val isFetchingInfo: Boolean = false,
    val fetchingStepText: String = "",
    val elapsedSeconds: Int = 0,
    val analysisErrorMessage: String? = null,
    val analysisDebugError: String? = null,
    val showInstagramLoginButton: Boolean = false,
    val selectedPlatformHint: SupportedPlatform? = null,
    val showPlatformsInfoDialog: Boolean = false
)

data class AudioScreenState(
    val selectedFormat: AudioFormat = AudioFormat.MP3,
    val selectedQuality: AudioQuality = AudioQuality.HIGH,
    val fileName: String = ""
)

data class DownloadsUiState(
    val selectedTab: DownloadTab = DownloadTab.ALL,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val showDeleteAllConfirm: Boolean = false,
    val showDeleteSelectedConfirm: Boolean = false,
    val storageStats: DeviceStorageStats = MediaStoreSaver.getDeviceStorageStats()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VideoDownloadApp
    private val settingsRepo = app.settingsRepository
    private val mediaEngine = app.mediaEngine
    private val downloadDao = app.database.downloadDao()
    private val downloadController = app.downloadController

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val isEngineInitializing: StateFlow<Boolean> = mediaEngine.initState
        .map { it is EngineInitState.Idle || it is EngineInitState.Initializing }
        .stateIn(viewModelScope, SharingStarted.Eagerly, !mediaEngine.isInitialized)

    val activeDownloads: StateFlow<List<ActiveDownload>> = downloadController.activeDownloads

    val allDownloads: StateFlow<List<DownloadRecord>> = downloadDao.observeAllDownloads()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _currentMediaInfo = MutableStateFlow<MediaInfo?>(null)
    val currentMediaInfo: StateFlow<MediaInfo?> = _currentMediaInfo.asStateFlow()

    private val _selectedVideoHeight = MutableStateFlow(1080)
    val selectedVideoHeight: StateFlow<Int> = _selectedVideoHeight.asStateFlow()

    private val _audioState = MutableStateFlow(AudioScreenState())
    val audioState: StateFlow<AudioScreenState> = _audioState.asStateFlow()

    private val _downloadsState = MutableStateFlow(DownloadsUiState())
    val downloadsState: StateFlow<DownloadsUiState> = _downloadsState.asStateFlow()

    private val _isCheckingEngineUpdate = MutableStateFlow(false)
    val isCheckingEngineUpdate: StateFlow<Boolean> = _isCheckingEngineUpdate.asStateFlow()

    private val _isCheckingAppUpdate = MutableStateFlow(false)
    val isCheckingAppUpdate: StateFlow<Boolean> = _isCheckingAppUpdate.asStateFlow()

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _playingRecord = MutableStateFlow<DownloadRecord?>(null)
    val playingRecord: StateFlow<DownloadRecord?> = _playingRecord.asStateFlow()

    private val _previewStreamInfo = MutableStateFlow<MediaInfo?>(null)
    val previewStreamInfo: StateFlow<MediaInfo?> = _previewStreamInfo.asStateFlow()

    private val _isInstagramLoggedIn = MutableStateFlow(InstagramCookieManager.hasValidSession(app))
    val isInstagramLoggedIn: StateFlow<Boolean> = _isInstagramLoggedIn.asStateFlow()

    private val _showInstagramLoginDialog = MutableStateFlow(false)
    val showInstagramLoginDialog: StateFlow<Boolean> = _showInstagramLoginDialog.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var lastAutoDetectedClipboardUrl: String? = null

    val filteredDownloads: StateFlow<List<DownloadRecord>> = combine(
        allDownloads,
        _downloadsState
    ) { items, state ->
        items.filter { record ->
            val matchesTab = when (state.selectedTab) {
                DownloadTab.ALL -> true
                DownloadTab.VIDEO -> !record.isAudio
                DownloadTab.AUDIO -> record.isAudio
            }
            val query = state.searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                record.title.contains(query, ignoreCase = true) ||
                record.format.contains(query, ignoreCase = true) ||
                record.quality.contains(query, ignoreCase = true)
            matchesTab && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            downloadController.events.collect { msg ->
                _snackbarMessage.tryEmit(msg)
                refreshStorageStats()
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                _audioState.update { it.copy(selectedQuality = s.defaultAudioQuality) }
            }
        }
    }

    private fun strings() = stringsForLanguage(settings.value.language)

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination == AppDestination.DOWNLOADS) {
            refreshStorageStats()
        } else if (destination == AppDestination.SETTINGS) {
            refreshRealEngineVersion()
        }
    }

    private fun refreshRealEngineVersion() {
        viewModelScope.launch(Dispatchers.IO) {
            val realVersion = mediaEngine.getCurrentEngineVersion()
            if (realVersion != "unknown") {
                settingsRepo.setEngineVersion(realVersion, System.currentTimeMillis())
            }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val stats = MediaStoreSaver.getDeviceStorageStats()
            _downloadsState.update { it.copy(storageStats = stats) }
        }
    }

    fun onUrlChanged(value: String) {
        val platform = PlatformUrlParser.detectPlatform(value)
        _homeState.update {
            it.copy(
                urlInput = value,
                detectedPlatform = platform,
                linkFoundCardDismissed = false
            )
        }
    }

    fun dismissLinkFoundCard() {
        _homeState.update { it.copy(linkFoundCardDismissed = true, isLinkFoundFromClipboard = false) }
    }

    fun onClipboardTextChecked(rawText: String?) {
        val url = PlatformUrlParser.extractFirstUrl(rawText) ?: return
        val platform = PlatformUrlParser.detectPlatform(url) ?: return
        if (url == lastAutoDetectedClipboardUrl && _homeState.value.urlInput.isNotBlank()) return
        lastAutoDetectedClipboardUrl = url
        _homeState.update {
            it.copy(
                urlInput = url,
                detectedPlatform = platform,
                isLinkFoundFromClipboard = true,
                linkFoundCardDismissed = false
            )
        }
    }

    fun onPasteFromClipboard(rawText: String?) {
        val s = strings()
        val url = PlatformUrlParser.extractFirstUrl(rawText)
        val platform = url?.let { PlatformUrlParser.detectPlatform(it) }
        if (url == null) {
            _snackbarMessage.tryEmit(s.errClipboardEmpty)
            return
        }
        if (platform == null) {
            _homeState.update {
                it.copy(
                    urlInput = url,
                    detectedPlatform = null,
                    analysisErrorMessage = s.errUnsupportedPlatform,
                    analysisDebugError = null
                )
            }
            return
        }
        lastAutoDetectedClipboardUrl = url
        _homeState.update {
            it.copy(
                urlInput = url,
                detectedPlatform = platform,
                isLinkFoundFromClipboard = true,
                linkFoundCardDismissed = false,
                analysisErrorMessage = null,
                analysisDebugError = null
            )
        }
        _snackbarMessage.tryEmit(s.msgLinkPasted)
    }

    fun onSharedTextReceived(sharedText: String) {
        val s = strings()
        val url = PlatformUrlParser.extractFirstUrl(sharedText) ?: return
        val platform = PlatformUrlParser.detectPlatform(url)
        if (platform == null) {
            _snackbarMessage.tryEmit(s.errUnsupportedPlatform)
            return
        }
        lastAutoDetectedClipboardUrl = url
        _homeState.update {
            it.copy(
                urlInput = url,
                detectedPlatform = platform,
                isLinkFoundFromClipboard = true,
                linkFoundCardDismissed = false
            )
        }
        _currentDestination.value = AppDestination.HOME
        fetchAndOpenPreview()
    }

    fun setPlatformsDialogVisible(visible: Boolean) {
        _homeState.update { it.copy(showPlatformsInfoDialog = visible) }
    }

    fun selectPlatformChip(platform: SupportedPlatform) {
        _homeState.update { it.copy(selectedPlatformHint = platform) }
    }

    fun fetchAndOpenPreview(openAudioInstead: Boolean = false) {
        val s = strings()
        val raw = _homeState.value.urlInput.trim()
        if (raw.isEmpty() || PlatformUrlParser.isIncompleteFacebookLink(raw)) {
            _homeState.update {
                it.copy(
                    isFetchingInfo = false,
                    fetchingStepText = "",
                    analysisErrorMessage = s.errInvalidLink,
                    analysisDebugError = if (raw.isEmpty()) "empty url" else "incomplete: $raw"
                )
            }
            return
        }
        val normalizedUrl = PlatformUrlParser.normalizeUrl(raw)
        if (normalizedUrl == null) {
            _homeState.update {
                it.copy(
                    isFetchingInfo = false,
                    fetchingStepText = "",
                    analysisErrorMessage = s.errInvalidLink,
                    analysisDebugError = "unrecognized url: $raw"
                )
            }
            return
        }
        val platform = PlatformUrlParser.detectPlatform(normalizedUrl)
        if (platform == null) {
            _homeState.update {
                it.copy(
                    isFetchingInfo = false,
                    fetchingStepText = "",
                    analysisErrorMessage = s.errUnsupportedPlatform,
                    analysisDebugError = "unsupported host: $normalizedUrl"
                )
            }
            return
        }

        // Update input field to show the normalized FULL link (with https://www.facebook.com and without tracking params)
        _homeState.update {
            it.copy(
                urlInput = normalizedUrl,
                detectedPlatform = platform,
                analysisErrorMessage = null,
                analysisDebugError = null
            )
        }

        // Instant cache hit: open Preview immediately without re-running yt-dlp
        mediaEngine.getCachedMediaInfo(normalizedUrl)?.let { cachedInfo ->
            openMediaInfo(cachedInfo, openAudioInstead)
            return
        }

        when (NetworkChecker.check(app, settings.value.networkPreference)) {
            NetworkCheckResult.OFFLINE -> {
                _homeState.update {
                    it.copy(
                        isFetchingInfo = false,
                        fetchingStepText = "",
                        elapsedSeconds = 0,
                        analysisErrorMessage = s.errNetworkOffline,
                        analysisDebugError = "offline"
                    )
                }
                return
            }
            NetworkCheckResult.WIFI_ONLY_BLOCKED -> {
                _snackbarMessage.tryEmit(s.errWifiOnlyBlocked)
                return
            }
            NetworkCheckResult.OK -> Unit
        }

        _homeState.update {
            it.copy(
                isFetchingInfo = true,
                fetchingStepText = "${s.checkingLinkStep} (0 ${s.secondsLabel})",
                elapsedSeconds = 0,
                analysisErrorMessage = null,
                analysisDebugError = null,
                detectedPlatform = platform
            )
        }

        viewModelScope.launch {
            var currentStepBase = s.checkingLinkStep
            val tickerJob = launch {
                var sec = 0
                while (isActive) {
                    delay(1000L)
                    sec++
                    _homeState.update {
                        it.copy(
                            elapsedSeconds = sec,
                            fetchingStepText = "$currentStepBase ($sec ${s.secondsLabel})"
                        )
                    }
                }
            }

            val outcome = try {
                withTimeoutOrNull(30_000L) {
                    // Step 1: resolve Facebook /share/v/, fb.watch, m.facebook.com redirects
                    val finalUrl = mediaEngine.resolveFinalUrl(normalizedUrl, platform)
                    if (finalUrl != normalizedUrl) {
                        _homeState.update { it.copy(urlInput = finalUrl) }
                        mediaEngine.getCachedMediaInfo(finalUrl)?.let { cachedFinal ->
                            mediaEngine.cacheMediaInfo(normalizedUrl, cachedFinal)
                            return@withTimeoutOrNull Result.success(cachedFinal)
                        }
                    }

                    // Step 2: fetch real video info via yt-dlp in one call only
                    currentStepBase = s.fetchingVideoInfoStep
                    _homeState.update {
                        it.copy(fetchingStepText = "$currentStepBase (${it.elapsedSeconds} ${s.secondsLabel})")
                    }
                    val result = mediaEngine.fetchMediaInfo(
                        url = finalUrl,
                        platform = platform,
                        strings = s,
                        originalUrl = normalizedUrl
                    )
                    result.getOrNull()?.let { fetched ->
                        mediaEngine.cacheMediaInfo(normalizedUrl, fetched)
                        mediaEngine.cacheMediaInfo(finalUrl, fetched)
                    }
                    result
                }
            } finally {
                tickerJob.cancel()
            }

            _homeState.update { it.copy(isFetchingInfo = false, fetchingStepText = "", elapsedSeconds = 0) }

            if (outcome == null) {
                _homeState.update {
                    it.copy(
                        analysisErrorMessage = s.errTimeout,
                        analysisDebugError = "timeout after 30s"
                    )
                }
                return@launch
            }

            outcome.onSuccess { info ->
                openMediaInfo(info, openAudioInstead)
            }.onFailure { err ->
                val debugMsg = if (err is LocalizedEngineException) err.rawDebugError else err.message.orEmpty()
                val userMsg = if (err is LocalizedEngineException) err.userMessage else (err.message ?: s.errDownloadFailed)
                val needsIgLogin = err is LocalizedEngineException && err.needsInstagramLogin
                _homeState.update {
                    it.copy(
                        analysisErrorMessage = userMsg,
                        analysisDebugError = debugMsg,
                        showInstagramLoginButton = needsIgLogin
                    )
                }
            }
        }
    }

    private fun openMediaInfo(info: MediaInfo, openAudioInstead: Boolean) {
        _currentMediaInfo.value = info
        val preferredHeight = settings.value.defaultVideoQuality
        val matched = info.qualities.firstOrNull { it.height == preferredHeight }
            ?: info.qualities.firstOrNull()
        _selectedVideoHeight.value = matched?.height ?: 720
        _audioState.update {
            it.copy(
                fileName = Formatters.sanitizeFileName(info.title),
                selectedQuality = settings.value.defaultAudioQuality
            )
        }
        _homeState.update {
            it.copy(
                analysisErrorMessage = null,
                analysisDebugError = null,
                showInstagramLoginButton = false
            )
        }
        _currentDestination.value = if (openAudioInstead) {
            AppDestination.AUDIO
        } else {
            AppDestination.PREVIEW
        }
    }

    fun selectVideoQuality(height: Int) {
        _selectedVideoHeight.value = height
    }

    fun openAudioForCurrentMedia() {
        val info = _currentMediaInfo.value
        if (info != null) {
            _audioState.update {
                it.copy(fileName = it.fileName.ifBlank { Formatters.sanitizeFileName(info.title) })
            }
        }
        _currentDestination.value = AppDestination.AUDIO
    }

    fun clearCurrentMedia() {
        _currentMediaInfo.value = null
        _audioState.update { it.copy(fileName = "") }
    }

    fun selectAudioFormat(format: AudioFormat) {
        _audioState.update { it.copy(selectedFormat = format) }
    }

    fun selectAudioQuality(quality: AudioQuality) {
        _audioState.update { it.copy(selectedQuality = quality) }
    }

    fun updateAudioFileName(name: String) {
        _audioState.update { it.copy(fileName = name) }
    }

    fun startVideoDownload() {
        val s = strings()
        val info = _currentMediaInfo.value ?: return
        when (NetworkChecker.check(app, settings.value.networkPreference)) {
            NetworkCheckResult.OFFLINE -> {
                _snackbarMessage.tryEmit(s.errNetworkOffline)
                return
            }
            NetworkCheckResult.WIFI_ONLY_BLOCKED -> {
                _snackbarMessage.tryEmit(s.errWifiOnlyBlocked)
                return
            }
            NetworkCheckResult.OK -> Unit
        }
        val qualityOption = info.qualities.firstOrNull { it.height == _selectedVideoHeight.value }
            ?: info.qualities.firstOrNull()
        val height = qualityOption?.height ?: 720
        val estimatedSize = qualityOption?.estimatedSizeBytes ?: 0L

        downloadController.enqueueDownload(
            DownloadTaskConfig(
                info = info,
                isAudio = false,
                videoHeight = height,
                estimatedTotalBytes = estimatedSize,
                customBaseName = Formatters.cleanVideoTitle(info.title)
            ),
            s
        )
        _snackbarMessage.tryEmit(s.msgDownloadStarted)
    }

    fun startAudioExtraction() {
        val s = strings()
        val info = _currentMediaInfo.value
        if (info == null) {
            _snackbarMessage.tryEmit(s.errEmptyLink)
            return
        }
        when (NetworkChecker.check(app, settings.value.networkPreference)) {
            NetworkCheckResult.OFFLINE -> {
                _snackbarMessage.tryEmit(s.errNetworkOffline)
                return
            }
            NetworkCheckResult.WIFI_ONLY_BLOCKED -> {
                _snackbarMessage.tryEmit(s.errWifiOnlyBlocked)
                return
            }
            NetworkCheckResult.OK -> Unit
        }
        val audioSt = _audioState.value
        val estBytes = Formatters.estimateAudioSizeBytes(info.durationSeconds, audioSt.selectedQuality.kbps)
        downloadController.enqueueDownload(
            DownloadTaskConfig(
                info = info,
                isAudio = true,
                videoHeight = 0,
                estimatedTotalBytes = estBytes,
                audioFormat = audioSt.selectedFormat,
                audioQuality = audioSt.selectedQuality,
                customBaseName = Formatters.sanitizeFileName(audioSt.fileName.ifBlank { info.title })
            ),
            s
        )
        _snackbarMessage.tryEmit(s.audioExtractingMsg)
        _currentDestination.value = AppDestination.DOWNLOADS
    }

    fun pauseDownload(taskId: String) = downloadController.pauseDownload(taskId)
    fun resumeDownload(taskId: String) = downloadController.resumeDownload(taskId, strings())
    fun cancelDownload(taskId: String) = downloadController.cancelDownload(taskId)

    // Downloads list actions
    fun selectDownloadsTab(tab: DownloadTab) {
        _downloadsState.update { it.copy(selectedTab = tab) }
    }

    fun toggleSearchOpen() {
        _downloadsState.update {
            it.copy(isSearchOpen = !it.isSearchOpen, searchQuery = if (it.isSearchOpen) "" else it.searchQuery)
        }
    }

    fun updateSearchQuery(query: String) {
        _downloadsState.update { it.copy(searchQuery = query) }
    }

    fun toggleSelectionMode() {
        _downloadsState.update {
            it.copy(isSelectionMode = !it.isSelectionMode, selectedIds = emptySet())
        }
    }

    fun toggleRecordSelection(id: Long) {
        _downloadsState.update { state ->
            val updated = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(isSelectionMode = true, selectedIds = updated)
        }
    }

    fun selectAllVisible() {
        val visibleIds = filteredDownloads.value.map { it.id }.toSet()
        _downloadsState.update {
            val allSelected = it.selectedIds.size == visibleIds.size && visibleIds.isNotEmpty()
            it.copy(selectedIds = if (allSelected) emptySet() else visibleIds, isSelectionMode = true)
        }
    }

    fun setDeleteAllConfirmVisible(visible: Boolean) {
        _downloadsState.update { it.copy(showDeleteAllConfirm = visible) }
    }

    fun setDeleteSelectedConfirmVisible(visible: Boolean) {
        _downloadsState.update { it.copy(showDeleteSelectedConfirm = visible) }
    }

    fun deleteRecord(record: DownloadRecord) {
        val s = strings()
        viewModelScope.launch(Dispatchers.IO) {
            MediaStoreSaver.deleteMedia(app, record.contentUri, record.filePath)
            downloadDao.deleteById(record.id)
            refreshStorageStats()
            _snackbarMessage.tryEmit(s.msgDeletedSuccess)
        }
    }

    fun deleteSelectedRecords() {
        val s = strings()
        val ids = _downloadsState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        val targets = allDownloads.value.filter { it.id in ids }
        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { MediaStoreSaver.deleteMedia(app, it.contentUri, it.filePath) }
            downloadDao.deleteByIds(ids)
            _downloadsState.update {
                it.copy(selectedIds = emptySet(), isSelectionMode = false, showDeleteSelectedConfirm = false)
            }
            refreshStorageStats()
            _snackbarMessage.tryEmit(s.msgDeletedSuccess)
        }
    }

    fun deleteAllRecords() {
        val s = strings()
        val targets = allDownloads.value
        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { MediaStoreSaver.deleteMedia(app, it.contentUri, it.filePath) }
            downloadDao.deleteAll()
            _downloadsState.update {
                it.copy(selectedIds = emptySet(), isSelectionMode = false, showDeleteAllConfirm = false)
            }
            refreshStorageStats()
            _snackbarMessage.tryEmit(s.msgDeletedSuccess)
        }
    }

    fun openInAppPlayer(record: DownloadRecord) {
        _playingRecord.value = record
    }

    fun closeInAppPlayer() {
        _playingRecord.value = null
    }

    fun shareRecord(record: DownloadRecord) {
        val s = strings()
        try {
            val uri = Uri.parse(record.contentUri)
            val cleanTitle = Formatters.sanitizeFileName(record.title)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (record.isAudio) "audio/*" else "video/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, cleanTitle)
                putExtra(Intent.EXTRA_SUBJECT, cleanTitle)
                clipData = ClipData.newUri(app.contentResolver, cleanTitle, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, cleanTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(chooser)
        } catch (_: Exception) {
            _snackbarMessage.tryEmit(s.errShareFailed)
        }
    }

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        } catch (_: Exception) {
            _snackbarMessage.tryEmit(strings().errInvalidLink)
        }
    }

    // Settings mutations
    fun setNetworkPreference(pref: NetworkPreference) {
        viewModelScope.launch { settingsRepo.setNetworkPreference(pref) }
    }

    fun setDefaultVideoQuality(height: Int) {
        viewModelScope.launch { settingsRepo.setDefaultVideoQuality(height) }
    }

    fun setDefaultAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { settingsRepo.setDefaultAudioQuality(quality) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkMode(enabled) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun checkEngineUpdateManually() {
        if (_isCheckingEngineUpdate.value) return
        val s = strings()
        _isCheckingEngineUpdate.value = true
        _snackbarMessage.tryEmit(s.engineCheckingMsg)
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val result = mediaEngine.checkAndUpdateEngine(
                waitIfDownloading = {
                    activeDownloads.first { list ->
                        list.none { it.status == DownloadStatus.DOWNLOADING }
                    }
                }
            )
            when (result) {
                is EngineUpdateResult.Updated -> {
                    settingsRepo.setEngineVersion(result.newVersion, now)
                    _snackbarMessage.tryEmit("${s.engineUpdatedMsg} (${result.newVersion})")
                }
                is EngineUpdateResult.AlreadyUpToDate -> {
                    if (result.currentVersion != "unknown") {
                        settingsRepo.setEngineVersion(result.currentVersion, now)
                    }
                    _snackbarMessage.tryEmit(s.engineUpToDateMsg)
                }
                EngineUpdateResult.Failed -> {
                    settingsRepo.markEngineChecked(now)
                    _snackbarMessage.tryEmit(s.engineUpdateFailedMsg)
                }
            }
            _isCheckingEngineUpdate.value = false
        }
    }

    fun checkAppUpdateManually() {
        if (_isCheckingAppUpdate.value) return
        val s = strings()
        _isCheckingAppUpdate.value = true
        _snackbarMessage.tryEmit(s.appUpdateCheckingMsg)
        viewModelScope.launch {
            val res = AppUpdateChecker.checkForUpdate()
            res.onSuccess { info ->
                if (info.isUpdateAvailable) {
                    _appUpdateInfo.value = info
                } else {
                    _snackbarMessage.tryEmit(s.appUpdateUpToDateMsg)
                }
            }.onFailure {
                _snackbarMessage.tryEmit(s.appUpdateFailedMsg)
            }
            _isCheckingAppUpdate.value = false
        }
    }

    fun dismissAppUpdateDialog() {
        _appUpdateInfo.value = null
    }

    fun openPreviewInfoDialog(info: MediaInfo) {
        _previewStreamInfo.value = info
    }

    fun dismissPreviewInfoDialog() {
        _previewStreamInfo.value = null
    }

    fun openInstagramLoginDialog() {
        _showInstagramLoginDialog.value = true
    }

    fun closeInstagramLoginDialog() {
        _showInstagramLoginDialog.value = false
        _isInstagramLoggedIn.value = InstagramCookieManager.hasValidSession(app)
    }

    fun onInstagramLoginSuccess() {
        _showInstagramLoginDialog.value = false
        _isInstagramLoggedIn.value = true
        _homeState.update { it.copy(showInstagramLoginButton = false) }
        _snackbarMessage.tryEmit(strings().igLoginSuccessMsg)
    }

    fun logoutInstagram() {
        InstagramCookieManager.clearCookies(app)
        _isInstagramLoggedIn.value = false
        _snackbarMessage.tryEmit(strings().igLoggedOutMsg)
    }
}
