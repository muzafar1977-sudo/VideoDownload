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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.model.AudioFormat
import com.example.data.model.AudioQuality
import com.example.data.model.MediaInfo
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleIconButton
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PlatformCircleIcon
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.AudioScreenState
import kotlinx.coroutines.delay

@Composable
fun AudioScreen(
    mediaInfo: MediaInfo?,
    state: AudioScreenState,
    onBack: () -> Unit,
    onClearMedia: () -> Unit,
    onSelectFormat: (AudioFormat) -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onFileNameChanged: (String) -> Unit,
    onExtractClick: () -> Unit,
    onGoHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var waveformProgress by remember { mutableFloatStateOf(0f) }
    val totalSecs = mediaInfo?.durationSeconds?.coerceAtLeast(0L) ?: 0L

    LaunchedEffect(isPreviewPlaying, totalSecs) {
        while (isPreviewPlaying && totalSecs > 0L) {
            delay(200)
            waveformProgress = (waveformProgress + (0.2f / totalSecs.coerceAtLeast(1L)))
                .let { if (it >= 1f) 0f else it }
        }
    }

    val coverFallback = if (LocalInspectionMode.current) {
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
            // Top bar matching Image 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backToHome,
                    onClick = onBack,
                    testTag = "audio_back_button"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.audioScreenTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = strings.audioScreenSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                GlassCircleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = strings.settingsTitle,
                    onClick = onGoHomeClick,
                    testTag = "audio_more_button"
                )
            }

            Spacer(Modifier.height(6.dp))

            // Source Media Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                borderColor = colors.cardBorder
            ) {
                if (mediaInfo == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.primaryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = strings.noAudioSourceDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientPrimaryButton(
                            text = strings.backToHome,
                            onClick = onGoHomeClick,
                            height = 48.dp,
                            testTag = "audio_pick_link_button"
                        )
                    }
                } else {
                    val estSize = Formatters.estimateAudioSizeBytes(
                        mediaInfo.durationSeconds,
                        state.selectedQuality.kbps
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Thumbnail becomes audio cover
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0F28))
                        ) {
                            AsyncImage(
                                model = mediaInfo.thumbnailUrl ?: R.drawable.img_audio_cover,
                                contentDescription = mediaInfo.title,
                                placeholder = coverFallback,
                                error = coverFallback,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            Box(
                                modifier = Modifier
                                    .padding(6.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = Formatters.formatDuration(totalSecs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(BrightSkyBlue, NeonViolet)))
                                    .clickable { isPreviewPlaying = !isPreviewPlaying },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = strings.previewAudioLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Formatters.cleanVideoTitle(mediaInfo.title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlatformCircleIcon(platform = mediaInfo.platform, size = 18.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${strings.platformName(mediaInfo.platform)} • ${state.selectedFormat.displayLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SmallInfoPill(Icons.Rounded.Schedule, Formatters.formatDuration(totalSecs))
                                SmallInfoPill(Icons.Rounded.Description, Formatters.formatBytes(estSize))
                            }
                        }

                        IconButton(
                            onClick = onClearMedia,
                            modifier = Modifier.testTag("audio_clear_media_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardBgElevated)
                                    .border(1.dp, colors.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteLabel,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (mediaInfo != null) {
                Spacer(Modifier.height(6.dp))

                // Waveform Player Card (real video duration only)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    borderColor = colors.cardBorder
                ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = BrightSkyBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.previewAudioLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = "${Formatters.formatDuration((totalSecs * waveformProgress).toLong())} / ${Formatters.formatDuration(totalSecs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AudioWaveformVisualizer(
                            progress = waveformProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(BrightSkyBlue, IndigoGlow, NeonViolet))
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                .clickable { isPreviewPlaying = !isPreviewPlaying }
                                .testTag("audio_waveform_play_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = strings.playLabel,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { waveformProgress = 0f }) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardBgElevated)
                                    .border(1.dp, colors.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(onClick = { waveformProgress = (waveformProgress - 0.08f).coerceAtLeast(0f) }) {
                            Icon(Icons.Rounded.Replay10, "-10s", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                        }
                        IconButton(onClick = { waveformProgress = (waveformProgress + 0.08f).coerceAtMost(1f) }) {
                            Icon(Icons.Rounded.Forward10, "+10s", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                        }
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (isMuted) colors.dangerColor else colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Audio Format Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Description, null, tint = BrightSkyBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.audioFormatHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AudioFormatCard(
                    title = "MP3",
                    subtitle = strings.bestQuality,
                    selected = state.selectedFormat == AudioFormat.MP3,
                    onClick = { onSelectFormat(AudioFormat.MP3) },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_format_mp3"
                )
                AudioFormatCard(
                    title = "M4A",
                    subtitle = strings.smallerSize,
                    selected = state.selectedFormat == AudioFormat.M4A,
                    onClick = { onSelectFormat(AudioFormat.M4A) },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_format_m4a"
                )
            }

            Spacer(Modifier.height(6.dp))

            // Audio Quality Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, tint = BrightSkyBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.audioQualityHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioQualityCard(
                    kbps = 320,
                    badgeLabel = strings.highestLabel,
                    sizeText = Formatters.formatBytes(Formatters.estimateAudioSizeBytes(totalSecs, 320)),
                    selected = state.selectedQuality == AudioQuality.HIGH,
                    highlightBadge = true,
                    onClick = { onSelectQuality(AudioQuality.HIGH) },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_quality_320"
                )
                AudioQualityCard(
                    kbps = 256,
                    badgeLabel = strings.mediumLabel,
                    sizeText = Formatters.formatBytes(Formatters.estimateAudioSizeBytes(totalSecs, 256)),
                    selected = state.selectedQuality == AudioQuality.MEDIUM,
                    highlightBadge = false,
                    onClick = { onSelectQuality(AudioQuality.MEDIUM) },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_quality_256"
                )
                AudioQualityCard(
                    kbps = 128,
                    badgeLabel = strings.standardLabel,
                    sizeText = Formatters.formatBytes(Formatters.estimateAudioSizeBytes(totalSecs, 128)),
                    selected = state.selectedQuality == AudioQuality.STANDARD,
                    highlightBadge = false,
                    onClick = { onSelectQuality(AudioQuality.STANDARD) },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_quality_128"
                )
            }

            Spacer(Modifier.height(10.dp))

            // Editable File Name Input
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Edit, null, tint = BrightSkyBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.fileNameHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.inputBg)
                    .border(1.2.dp, ElectricBlue.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = state.fileName,
                    onValueChange = onFileNameChanged,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(BrightSkyBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_filename_input")
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            GradientPrimaryButton(
                text = strings.extractAudioButton,
                icon = Icons.Rounded.MusicNote,
                enabled = mediaInfo != null,
                onClick = onExtractClick,
                height = 50.dp,
                testTag = "audio_extract_submit_button"
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.audioFooterReassurance,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SmallInfoPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardBgElevated)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.textSecondary
        )
    }
}

@Composable
private fun AudioFormatCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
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
                        listOf(ElectricBlue.copy(alpha = 0.3f), NeonViolet.copy(alpha = 0.25f))
                    )
                } else Brush.linearGradient(listOf(colors.cardBg, colors.cardBg))
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) BrightSkyBlue else colors.cardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) Brush.linearGradient(listOf(ElectricBlue, NeonViolet))
                        else Brush.linearGradient(listOf(colors.cardBgElevated, colors.cardBgElevated))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (selected) Color.White else colors.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) Color.Transparent else colors.textMuted.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioQualityCard(
    kbps: Int,
    badgeLabel: String,
    sizeText: String,
    selected: Boolean,
    highlightBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(ElectricBlue.copy(alpha = 0.28f), NeonViolet.copy(alpha = 0.28f))
                    )
                } else Brush.verticalGradient(listOf(colors.cardBg, colors.cardBg))
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) NeonViolet else colors.cardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = kbps.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "kbps",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = colors.textSecondary
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$badgeLabel • $sizeText",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 9.5.sp
                ),
                color = if (highlightBadge && selected) BrightSkyBlue else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
