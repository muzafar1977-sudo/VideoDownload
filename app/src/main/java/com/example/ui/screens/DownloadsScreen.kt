package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.engine.Formatters
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.ActiveDownload
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadTab
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleIconButton
import com.example.ui.components.PlatformCircleIcon
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.DownloadsUiState

@Composable
fun DownloadsScreen(
    state: DownloadsUiState,
    records: List<DownloadRecord>,
    allRecordsCount: Int,
    totalDownloadedBytes: Long,
    activeDownloads: List<ActiveDownload>,
    onBack: () -> Unit,
    onSelectTab: (DownloadTab) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onSelectAllVisible: () -> Unit,
    onToggleRecordSelection: (Long) -> Unit,
    onDeleteAllClick: () -> Unit,
    onConfirmDeleteAll: () -> Unit,
    onDismissDeleteAll: () -> Unit,
    onDeleteSelectedClick: () -> Unit,
    onConfirmDeleteSelected: () -> Unit,
    onDismissDeleteSelected: () -> Unit,
    onPlayRecord: (DownloadRecord) -> Unit,
    onShareRecord: (DownloadRecord) -> Unit,
    onDeleteRecord: (DownloadRecord) -> Unit,
    onPauseActive: (String) -> Unit,
    onResumeActive: (String) -> Unit,
    onCancelActive: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.isSelectionMode) {
        onToggleSelectionMode()
    }

    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Bar matching Image 1
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassCircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backToHome,
                            onClick = if (state.isSelectionMode) onToggleSelectionMode else onBack,
                            testTag = "downloads_back_button"
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.downloadsTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (state.isSelectionMode) {
                                    "${state.selectedIds.size} ${strings.selectedCountSuffix}"
                                } else {
                                    "$allRecordsCount ${strings.filesCountSuffix}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassCircleIconButton(
                            icon = if (state.isSelectionMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = strings.deleteSelected,
                            onClick = {
                                if (state.isSelectionMode) onSelectAllVisible()
                                else onToggleSelectionMode()
                            },
                            testTag = "downloads_multiselect_button"
                        )
                        GlassCircleIconButton(
                            icon = if (state.isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = strings.searchPlaceholder,
                            onClick = onToggleSearch,
                            testTag = "downloads_search_toggle"
                        )
                    }
                }
            }

            // Expandable Search Bar
            item {
                AnimatedVisibility(visible = state.isSearchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.inputBg)
                            .border(1.dp, BrightSkyBlue.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = BrightSkyBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = strings.searchPlaceholder,
                                    color = colors.textMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChanged,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(BrightSkyBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("downloads_search_input")
                            )
                        }
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(Icons.Rounded.Close, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Compact Total Downloads Card (NO phone storage percent, NO percent bar)
            item {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, shape, ambientColor = ElectricBlue, spotColor = NeonViolet)
                        .clip(shape)
                        .background(colors.storageCardGradient)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.totalDownloadsSize,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = "${Formatters.formatBytes(totalDownloadedBytes)} • $allRecordsCount ${strings.filesWord}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("downloads_total_summary_text")
                                )
                            }
                        }

                        // Delete All / Delete Selected Pill Button
                        val isMultiDelete = state.isSelectionMode && state.selectedIds.isNotEmpty()
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isMultiDelete) onDeleteSelectedClick()
                                    else onDeleteAllClick()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag(if (isMultiDelete) "delete_selected_button" else "delete_all_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isMultiDelete) "${strings.deleteSelected} (${state.selectedIds.size})"
                                else strings.deleteAll,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Segmented Tabs Bar (All / Video / Audio)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.cardBg)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        Triple(DownloadTab.ALL, strings.tabAll, Icons.Rounded.Folder),
                        Triple(DownloadTab.VIDEO, strings.tabVideo, Icons.Rounded.VideoLibrary),
                        Triple(DownloadTab.AUDIO, strings.tabAudio, Icons.Rounded.MusicNote)
                    )
                    tabs.forEach { (tab, label, icon) ->
                        val selected = state.selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) colors.activePillGradient
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { onSelectTab(tab) }
                                .testTag("downloads_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else colors.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Active Concurrent Downloads section
            if (activeDownloads.isNotEmpty()) {
                item {
                    Text(
                        text = strings.activeDownloadsTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = BrightSkyBlue
                    )
                }
                items(activeDownloads, key = { "active_${it.taskId}" }) { active ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = Formatters.cleanVideoTitle(active.title),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        DownloadProgressCard(
                            active = active,
                            onPause = { onPauseActive(active.taskId) },
                            onResume = { onResumeActive(active.taskId) },
                            onCancel = { onCancelActive(active.taskId) }
                        )
                    }
                }
            }

            // Completed Records or Empty State
            if (records.isEmpty() && activeDownloads.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        cornerRadius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryGradient.let { Brush.linearGradient(listOf(ElectricBlue.copy(alpha = 0.2f), NeonViolet.copy(alpha = 0.25f))) })
                                    .border(1.dp, BrightSkyBlue.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = BrightSkyBlue,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = strings.emptyDownloadsTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.emptyDownloadsDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(records, key = { it.id }) { record ->
                    DownloadListItemCard(
                        record = record,
                        isSelectionMode = state.isSelectionMode,
                        isSelected = record.id in state.selectedIds,
                        onLongPress = { onToggleRecordSelection(record.id) },
                        onClick = {
                            if (state.isSelectionMode) onToggleRecordSelection(record.id)
                            else onPlayRecord(record)
                        },
                        onPlay = { onPlayRecord(record) },
                        onShare = { onShareRecord(record) },
                        onDelete = { onDeleteRecord(record) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (state.showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDeleteAll,
            containerColor = colors.cardBgElevated,
            title = {
                Text(strings.confirmDeleteAllTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(strings.confirmDeleteAllDesc, color = colors.textSecondary)
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteAll) {
                    Text(strings.confirm, color = colors.dangerColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteAll) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    if (state.showDeleteSelectedConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDeleteSelected,
            containerColor = colors.cardBgElevated,
            title = {
                Text(
                    "${strings.confirmDeleteSelectedTitle} (${state.selectedIds.size})",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteSelected) {
                    Text(strings.confirm, color = colors.dangerColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteSelected) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadListItemCard(
    record: DownloadRecord,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onLongPress: () -> Unit,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current
    val previewFallback = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_audio_cover)
    } else null

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .testTag("download_item_${record.id}"),
        cornerRadius = 14.dp,
        borderColor = if (isSelected) NeonViolet else colors.cardBorder,
        borderWidth = if (isSelected) 1.6.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (isSelected) NeonViolet else colors.textMuted,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(20.dp)
                )
            }

            // Thumbnail (88x60dp)
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (record.isAudio) {
                            Brush.linearGradient(listOf(BrightSkyBlue, ElectricBlue, NeonViolet))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFF0A0F28), Color(0xFF151E42)))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (record.isAudio) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    AsyncImage(
                        model = record.thumbnailUrl ?: R.drawable.img_audio_cover,
                        contentDescription = record.title,
                        placeholder = previewFallback,
                        error = previewFallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    PlatformCircleIcon(
                        platform = record.platform,
                        size = 18.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                    )
                }

                if (record.durationSeconds > 0L && !record.isAudio) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = Formatters.formatDuration(record.durationSeconds),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Formatters.cleanVideoTitle(record.title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val chipColor = when {
                        record.isAudio -> VibrantChipColor
                        record.quality.contains("1080") -> ElectricBlue
                        else -> IndigoGlow
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(chipColor.copy(alpha = 0.25f))
                            .border(0.8.dp, chipColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (record.isAudio) record.format else record.quality,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (colors.isDark) Color.White else chipColor
                        )
                    }
                    Text(
                        text = "${Formatters.formatBytes(record.sizeBytes)} • ${Formatters.formatRelativeDate(record.createdAtMillis, strings)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Action Buttons Row (34dp visual circles inside 48dp IconButton touch targets)
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPlay, modifier = Modifier.testTag("play_btn_${record.id}")) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(BrightSkyBlue, NeonViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, strings.playLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("share_btn_${record.id}")) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.cardBgElevated)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Share, strings.shareLabel, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_btn_${record.id}")) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.dangerBg)
                                .border(1.dp, colors.dangerColor.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, strings.deleteLabel, tint = colors.dangerColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

private val VibrantChipColor = NeonViolet
