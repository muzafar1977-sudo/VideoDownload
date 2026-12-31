package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaInfo
import com.example.data.model.VideoQualityOption
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleIconButton
import com.example.ui.components.GlowingProgressBar
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PlatformPillBadge
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet

@Composable
fun PreviewScreen(
    mediaInfo: MediaInfo?,
    selectedHeight: Int,
    activeDownloadForUrl: ActiveDownload?,
    onBack: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onExtractAudioClick: () -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onThumbnailPlayClick: (MediaInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    if (mediaInfo == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppLogoBadge(size = 56.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.noVideoYetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.noVideoYetDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    GradientPrimaryButton(
                        text = strings.backToHome,
                        onClick = onBack,
                        testTag = "preview_back_home_button"
                    )
                }
            }
        }
        return
    }

    val selectedQuality = mediaInfo.qualities.firstOrNull { it.height == selectedHeight }
        ?: mediaInfo.qualities.firstOrNull()
    val previewFallbackPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_audio_cover)
    } else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Top bar matching Image 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backToHome,
                    onClick = onBack,
                    testTag = "preview_back_button"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.previewTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.primaryGradient)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${strings.appNameFirst} ${strings.appNameSecond}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.appBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = colors.textMuted
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    AppLogoBadge(size = 34.dp)
                }
            }

            Spacer(Modifier.height(6.dp))

            // Video Preview Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                borderColor = colors.cardBorder
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(Color(0xFF0B1028))
                            .clickable { onThumbnailPlayClick(mediaInfo) }
                            .testTag("preview_thumbnail_play")
                    ) {
                        AsyncImage(
                            model = mediaInfo.thumbnailUrl ?: R.drawable.img_audio_cover,
                            contentDescription = mediaInfo.title,
                            placeholder = previewFallbackPainter,
                            error = previewFallbackPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f))
                        )
                        // Center glossy play button
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(BrightSkyBlue.copy(alpha = 0.9f), NeonViolet.copy(alpha = 0.9f))
                                    )
                                )
                                .border(2.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = strings.playLabel,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        PlatformPillBadge(
                            platform = mediaInfo.platform,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        )
                        if (mediaInfo.durationSeconds > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = Formatters.formatDuration(mediaInfo.durationSeconds),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = Formatters.cleanVideoTitle(mediaInfo.title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (mediaInfo.viewCount > 0L) {
                                MetaChip(
                                    icon = Icons.Rounded.Visibility,
                                    text = Formatters.formatViews(mediaInfo.viewCount, strings.viewsLabel)
                                )
                            }
                            if (mediaInfo.uploadDate.isNotBlank()) {
                                MetaChip(
                                    icon = Icons.Rounded.CalendarToday,
                                    text = mediaInfo.uploadDate
                                )
                            }
                            MetaChip(
                                icon = Icons.Rounded.Description,
                                text = Formatters.formatBytes(selectedQuality?.estimatedSizeBytes ?: 0L)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Quality Selector Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.videoQualityHeader,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = strings.bestChoice,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            Spacer(Modifier.height(6.dp))

            // 2-Column Quality Cards (ONLY available qualities)
            val rows = mediaInfo.qualities.chunked(2)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { option ->
                        QualityOptionCard(
                            option = option,
                            selected = option.height == (selectedQuality?.height ?: -1),
                            onClick = { onSelectQuality(option.height) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Extract Audio Button + Format MP4 Card Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(52.dp)
                        .clickable(onClick = onExtractAudioClick)
                        .testTag("preview_extract_audio_button"),
                    cornerRadius = 14.dp,
                    borderColor = NeonViolet.copy(alpha = 0.55f),
                    backgroundColor = colors.cardBgElevated.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricBlue, NeonViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.extractAudioTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = strings.audioOnlyMp3,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Format MP4 Pill
                GlassCard(
                    modifier = Modifier
                        .weight(0.7f)
                        .height(52.dp),
                    cornerRadius = 14.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFDC2626).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "MP4",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFFFF6B6B)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.formatHeader,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1
                            )
                            Text(
                                text = strings.videoLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Progress Card when download is active/paused
            if (activeDownloadForUrl != null) {
                Spacer(Modifier.height(6.dp))
                DownloadProgressCard(
                    active = activeDownloadForUrl,
                    onPause = { onPauseDownload(activeDownloadForUrl.taskId) },
                    onResume = { onResumeDownload(activeDownloadForUrl.taskId) },
                    onCancel = { onCancelDownload(activeDownloadForUrl.taskId) }
                )
            }

            Spacer(Modifier.height(6.dp))

            GradientPrimaryButton(
                text = strings.startDownload,
                icon = Icons.Rounded.Download,
                onClick = onStartDownload,
                height = 50.dp,
                testTag = "start_download_button"
            )

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QualityOptionCard(
    option: VideoQualityOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.28f),
                            NeonViolet.copy(alpha = 0.24f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(colors.cardBg, colors.cardBg))
                }
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) NeonViolet else colors.cardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag("quality_card_${option.height}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) Brush.linearGradient(listOf(ElectricBlue, NeonViolet))
                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) Color.Transparent else colors.textMuted.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        ),
                        color = colors.textPrimary
                    )
                    if (option.isHd) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElectricBlue.copy(alpha = 0.35f))
                                .border(1.dp, BrightSkyBlue.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "HD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${option.subLabel} • ${Formatters.formatBytes(option.estimatedSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DownloadProgressCard(
    active: ActiveDownload,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        borderColor = IndigoGlow.copy(alpha = 0.55f),
        backgroundColor = colors.cardBgElevated
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = BrightSkyBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.progressTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = "${active.progressPercent}%",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = BrightSkyBlue
                )
            }

            Spacer(Modifier.height(10.dp))
            GlowingProgressBar(progress = active.progressPercent / 100f)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProgressMetric(
                    icon = Icons.Rounded.Speed,
                    label = strings.speedLabel,
                    value = Formatters.formatSpeed(active.speedBytesPerSec)
                )
                ProgressMetric(
                    icon = Icons.Rounded.Schedule,
                    label = strings.remainingLabel,
                    value = Formatters.formatDuration(active.etaSeconds)
                )
                ProgressMetric(
                    icon = Icons.Rounded.Download,
                    label = strings.downloadedLabel,
                    value = "${Formatters.formatBytes(active.downloadedBytes)} / ${Formatters.formatBytes(active.totalBytes)}"
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (active.status == DownloadStatus.DOWNLOADING) {
                    IconButton(onClick = onPause, modifier = Modifier.testTag("pause_download_${active.taskId}")) {
                        Icon(Icons.Rounded.Pause, contentDescription = strings.pauseLabel, tint = BrightSkyBlue)
                    }
                } else {
                    IconButton(onClick = onResume, modifier = Modifier.testTag("resume_download_${active.taskId}")) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = strings.resumeLabel, tint = colors.linkFoundAccent)
                    }
                }
                IconButton(onClick = onCancel, modifier = Modifier.testTag("cancel_download_${active.taskId}")) {
                    Icon(Icons.Rounded.Cancel, contentDescription = strings.cancelLabel, tint = colors.dangerColor)
                }
            }
        }
    }
}

@Composable
private fun ProgressMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BrightSkyBlue,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
