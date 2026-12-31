package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.i18n.LocalAppStrings
import com.example.data.i18n.stringsForLanguage
import com.example.data.model.AppDestination
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.GlossyBottomNavBar
import com.example.ui.components.InAppMediaPlayerDialog
import com.example.ui.components.InstagramLoginDialog
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.VideoDownloadTheme
import com.example.ui.viewmodel.MainViewModel

@Composable
fun VideoDownloadAppUi(
    viewModel: MainViewModel,
    onPasteRequested: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val currentMedia by viewModel.currentMediaInfo.collectAsStateWithLifecycle()
    val selectedVideoHeight by viewModel.selectedVideoHeight.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val downloadsState by viewModel.downloadsState.collectAsStateWithLifecycle()
    val allDownloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val filteredDownloads by viewModel.filteredDownloads.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val isCheckingEngine by viewModel.isCheckingEngineUpdate.collectAsStateWithLifecycle()
    val isCheckingApp by viewModel.isCheckingAppUpdate.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()
    val playingRecord by viewModel.playingRecord.collectAsStateWithLifecycle()
    val previewStreamInfo by viewModel.previewStreamInfo.collectAsStateWithLifecycle()
    val isEngineInitializing by viewModel.isEngineInitializing.collectAsStateWithLifecycle()
    val isInstagramLoggedIn by viewModel.isInstagramLoggedIn.collectAsStateWithLifecycle()
    val showInstagramLoginDialog by viewModel.showInstagramLoginDialog.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { stringsForLanguage(settings.language) }
    val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    VideoDownloadTheme(darkTheme = settings.darkMode) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDir
        ) {
            val colors = LocalAppColors.current
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                AtmosphericBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = colors.cardBgElevated,
                                    contentColor = colors.textPrimary,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        },
                        bottomBar = {
                            if (!useNavigationRail) {
                                GlossyBottomNavBar(
                                    currentDestination = destination,
                                    activeDownloadCount = activeDownloads.size,
                                    onNavigate = { viewModel.navigateTo(it) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .statusBarsPadding()
                        ) {
                            if (useNavigationRail) {
                                val effectiveDest = if (destination == AppDestination.PREVIEW) {
                                    AppDestination.HOME
                                } else destination
                                NavigationRail(
                                    containerColor = colors.navBarBg,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .windowInsetsPadding(WindowInsets.safeDrawing)
                                ) {
                                    listOf(
                                        Triple(AppDestination.HOME, strings.navHome, Icons.Rounded.Home),
                                        Triple(AppDestination.DOWNLOADS, strings.navDownloads, Icons.Rounded.Download),
                                        Triple(AppDestination.AUDIO, strings.navAudio, Icons.Rounded.MusicNote),
                                        Triple(AppDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings)
                                    ).forEach { (dest, label, icon) ->
                                        NavigationRailItem(
                                            selected = effectiveDest == dest,
                                            onClick = { viewModel.navigateTo(dest) },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = BrightSkyBlue,
                                                indicatorColor = ElectricBlue.copy(alpha = 0.45f),
                                                unselectedIconColor = colors.textMuted,
                                                unselectedTextColor = colors.textMuted
                                            )
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Crossfade(targetState = destination, label = "screen_crossfade") { screen ->
                                    when (screen) {
                                        AppDestination.HOME -> HomeScreen(
                                            state = homeState,
                                            onUrlChanged = viewModel::onUrlChanged,
                                            onPasteClick = onPasteRequested,
                                            onDismissLinkFound = viewModel::dismissLinkFoundCard,
                                            onDownloadClick = { viewModel.fetchAndOpenPreview(openAudioInstead = false) },
                                            onPlatformClick = {
                                                viewModel.selectPlatformChip(it)
                                                viewModel.setPlatformsDialogVisible(true)
                                            },
                                            onSeeAllPlatformsClick = { viewModel.setPlatformsDialogVisible(true) },
                                            onDismissPlatformsDialog = { viewModel.setPlatformsDialogVisible(false) },
                                            onNotificationClick = { viewModel.navigateTo(AppDestination.DOWNLOADS) },
                                            isEngineInitializing = isEngineInitializing,
                                            onInstagramLoginClick = viewModel::openInstagramLoginDialog
                                        )

                                        AppDestination.PREVIEW -> PreviewScreen(
                                            mediaInfo = currentMedia,
                                            selectedHeight = selectedVideoHeight,
                                            activeDownloadForUrl = activeDownloads.firstOrNull {
                                                it.url == currentMedia?.url && !it.isAudio
                                            },
                                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                            onSelectQuality = viewModel::selectVideoQuality,
                                            onExtractAudioClick = viewModel::openAudioForCurrentMedia,
                                            onStartDownload = viewModel::startVideoDownload,
                                            onPauseDownload = viewModel::pauseDownload,
                                            onResumeDownload = viewModel::resumeDownload,
                                            onCancelDownload = viewModel::cancelDownload,
                                            onThumbnailPlayClick = { info ->
                                                viewModel.openPreviewInfoDialog(info)
                                            }
                                        )

                                        AppDestination.AUDIO -> AudioScreen(
                                            mediaInfo = currentMedia,
                                            state = audioState,
                                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                            onClearMedia = viewModel::clearCurrentMedia,
                                            onSelectFormat = viewModel::selectAudioFormat,
                                            onSelectQuality = viewModel::selectAudioQuality,
                                            onFileNameChanged = viewModel::updateAudioFileName,
                                            onExtractClick = viewModel::startAudioExtraction,
                                            onGoHomeClick = { viewModel.navigateTo(AppDestination.HOME) }
                                        )

                                        AppDestination.DOWNLOADS -> DownloadsScreen(
                                            state = downloadsState,
                                            records = filteredDownloads,
                                            allRecordsCount = allDownloads.size,
                                            totalDownloadedBytes = allDownloads.sumOf { it.sizeBytes },
                                            activeDownloads = activeDownloads,
                                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                            onSelectTab = viewModel::selectDownloadsTab,
                                            onToggleSearch = viewModel::toggleSearchOpen,
                                            onSearchQueryChanged = viewModel::updateSearchQuery,
                                            onToggleSelectionMode = viewModel::toggleSelectionMode,
                                            onSelectAllVisible = viewModel::selectAllVisible,
                                            onToggleRecordSelection = viewModel::toggleRecordSelection,
                                            onDeleteAllClick = { viewModel.setDeleteAllConfirmVisible(true) },
                                            onConfirmDeleteAll = viewModel::deleteAllRecords,
                                            onDismissDeleteAll = { viewModel.setDeleteAllConfirmVisible(false) },
                                            onDeleteSelectedClick = { viewModel.setDeleteSelectedConfirmVisible(true) },
                                            onConfirmDeleteSelected = viewModel::deleteSelectedRecords,
                                            onDismissDeleteSelected = { viewModel.setDeleteSelectedConfirmVisible(false) },
                                            onPlayRecord = viewModel::openInAppPlayer,
                                            onShareRecord = viewModel::shareRecord,
                                            onDeleteRecord = viewModel::deleteRecord,
                                            onPauseActive = viewModel::pauseDownload,
                                            onResumeActive = viewModel::resumeDownload,
                                            onCancelActive = viewModel::cancelDownload
                                        )

                                        AppDestination.SETTINGS -> SettingsScreen(
                                            settings = settings,
                                            isCheckingEngine = isCheckingEngine,
                                            isCheckingAppUpdate = isCheckingApp,
                                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                            onNetworkChanged = viewModel::setNetworkPreference,
                                            onDefaultVideoQualityChanged = viewModel::setDefaultVideoQuality,
                                            onDefaultAudioQualityChanged = viewModel::setDefaultAudioQuality,
                                            onDarkModeChanged = viewModel::setDarkMode,
                                            onLanguageChanged = viewModel::setLanguage,
                                            onCheckEngineUpdate = viewModel::checkEngineUpdateManually,
                                            onCheckAppUpdate = viewModel::checkAppUpdateManually,
                                            isInstagramLoggedIn = isInstagramLoggedIn,
                                            onInstagramLoginClick = viewModel::openInstagramLoginDialog,
                                            onInstagramLogoutClick = viewModel::logoutInstagram
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // In-app Video / Audio Player Dialog
                    playingRecord?.let { record ->
                        InAppMediaPlayerDialog(
                            record = record,
                            onDismiss = viewModel::closeInAppPlayer,
                            onShare = { viewModel.shareRecord(record) }
                        )
                    }

                    // Preview thumbnail info dialog (allows opening source link externally)
                    previewStreamInfo?.let { info ->
                        AlertDialog(
                            onDismissRequest = viewModel::dismissPreviewInfoDialog,
                            containerColor = colors.cardBgElevated,
                            title = {
                                Text(info.title, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            },
                            text = {
                                Text(
                                    "${strings.platformName(info.platform)}\n${info.url}",
                                    color = colors.textSecondary
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.dismissPreviewInfoDialog()
                                    viewModel.openExternalUrl(info.url)
                                }) {
                                    Text(strings.playLabel, color = BrightSkyBlue, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissPreviewInfoDialog) {
                                    Text(strings.closeLabel, color = colors.textSecondary)
                                }
                            }
                        )
                    }

                    // GitHub App Update Dialog
                    appUpdateInfo?.let { update ->
                        AlertDialog(
                            onDismissRequest = viewModel::dismissAppUpdateDialog,
                            containerColor = colors.cardBgElevated,
                            title = {
                                Text(
                                    "${strings.appUpdateAvailableTitle} (${update.latestVersion})",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    update.releaseNotes.ifBlank { "${update.currentVersion} → ${update.latestVersion}" },
                                    color = colors.textSecondary
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.dismissAppUpdateDialog()
                                    if (update.downloadUrl.isNotBlank()) {
                                        viewModel.openExternalUrl(update.downloadUrl)
                                    }
                                }) {
                                    Text(
                                        strings.appUpdateDownloadBtn,
                                        color = BrightSkyBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissAppUpdateDialog) {
                                    Text(strings.closeLabel, color = colors.textSecondary)
                                }
                            }
                        )
                    }
                    // Official Instagram WebView Login Dialog
                    if (showInstagramLoginDialog) {
                        InstagramLoginDialog(
                            onLoginSuccess = viewModel::onInstagramLoginSuccess,
                            onDismiss = viewModel::closeInstagramLoginDialog
                        )
                    }
                }
            }
        }
    }
}
