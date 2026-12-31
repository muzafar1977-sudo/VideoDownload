package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.engine.Formatters
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.DownloadRecord
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet
import kotlinx.coroutines.delay

@Composable
fun InAppMediaPlayerDialog(
    record: DownloadRecord,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    var isPlaying by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf((record.durationSeconds * 1000L).toInt().coerceAtLeast(1)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var audioPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    if (record.isAudio) {
        DisposableEffect(record.contentUri) {
            val player = MediaPlayer()
            try {
                player.setDataSource(context, Uri.parse(record.contentUri))
                player.setOnPreparedListener { mp ->
                    durationMs = mp.duration.coerceAtLeast(1)
                    mp.start()
                    isPlaying = true
                }
                player.setOnCompletionListener {
                    isPlaying = false
                }
                player.setOnErrorListener { _, _, _ ->
                    errorText = strings.errFileNotFound
                    true
                }
                player.prepareAsync()
                audioPlayerRef = player
            } catch (_: Exception) {
                errorText = strings.errFileNotFound
            }
            onDispose {
                try {
                    player.release()
                } catch (_: Exception) {
                }
                audioPlayerRef = null
            }
        }
    }

    LaunchedEffect(isPlaying, videoViewRef, audioPlayerRef) {
        while (true) {
            try {
                if (record.isAudio) {
                    val mp = audioPlayerRef
                    if (mp != null && mp.isPlaying) {
                        currentPosMs = mp.currentPosition
                        durationMs = mp.duration.coerceAtLeast(1)
                    }
                } else {
                    val vv = videoViewRef
                    if (vv != null && vv.isPlaying) {
                        currentPosMs = vv.currentPosition
                        durationMs = vv.duration.coerceAtLeast(1)
                    }
                }
            } catch (_: Exception) {
            }
            delay(300)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            cornerRadius = 14.dp,
            borderColor = colors.cardBorderGlow,
            backgroundColor = colors.cardBgElevated
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassCircleIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.closeLabel,
                        onClick = onDismiss,
                        testTag = "player_close_button"
                    )
                    Text(
                        text = Formatters.cleanVideoTitle(record.title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    GlassCircleIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = strings.shareLabel,
                        onClick = onShare,
                        testTag = "player_share_button"
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (errorText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.dangerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorText.orEmpty(),
                            color = colors.dangerColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (record.isAudio) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.inputBg)
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricBlue, NeonViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        AudioWaveformVisualizer(
                            progress = (currentPosMs.toFloat() / durationMs.coerceAtLeast(1)).coerceIn(0f, 1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.parse(record.contentUri))
                                    setOnPreparedListener { mp ->
                                        durationMs = mp.duration.coerceAtLeast(1)
                                        start()
                                        isPlaying = true
                                    }
                                    setOnCompletionListener { isPlaying = false }
                                    setOnErrorListener { _, _, _ ->
                                        errorText = strings.errFileNotFound
                                        true
                                    }
                                    videoViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Slider(
                    value = currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { newPos ->
                        currentPosMs = newPos.toInt()
                        try {
                            if (record.isAudio) audioPlayerRef?.seekTo(currentPosMs)
                            else videoViewRef?.seekTo(currentPosMs)
                        } catch (_: Exception) {
                        }
                    },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = BrightSkyBlue,
                        inactiveTrackColor = colors.cardBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Formatters.formatDuration((currentPosMs / 1000L)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = Formatters.formatDuration((durationMs / 1000L)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val target = (currentPosMs - 10_000).coerceAtLeast(0)
                            currentPosMs = target
                            if (record.isAudio) audioPlayerRef?.seekTo(target)
                            else videoViewRef?.seekTo(target)
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Replay10,
                            contentDescription = "-10s",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.primaryGradient)
                            .testTag("player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                if (isPlaying) {
                                    if (record.isAudio) audioPlayerRef?.pause()
                                    else videoViewRef?.pause()
                                    isPlaying = false
                                } else {
                                    if (record.isAudio) audioPlayerRef?.start()
                                    else videoViewRef?.start()
                                    isPlaying = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = strings.playLabel,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    IconButton(
                        onClick = {
                            val target = (currentPosMs + 10_000).coerceAtMost(durationMs)
                            currentPosMs = target
                            if (record.isAudio) audioPlayerRef?.seekTo(target)
                            else videoViewRef?.seekTo(target)
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Forward10,
                            contentDescription = "+10s",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
