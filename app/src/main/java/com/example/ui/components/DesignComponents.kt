package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.AppDestination
import com.example.data.model.SupportedPlatform
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlatformFacebookBlue
import com.example.ui.theme.PlatformInstagramEnd
import com.example.ui.theme.PlatformInstagramMid
import com.example.ui.theme.PlatformInstagramStart
import com.example.ui.theme.PlatformSnapchatYellow
import com.example.ui.theme.PlatformTikTokBg
import com.example.ui.theme.PlatformTikTokCyan
import com.example.ui.theme.PlatformTikTokPink
import com.example.ui.theme.PlatformYouTubeRed

/**
 * Signature atmospheric dark navy background with soft glowing radial blue & purple light clouds.
 */
@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgDeep)
            .drawBehind {
                if (colors.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF28196E).copy(alpha = 0.46f), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.08f),
                            radius = size.width * 0.85f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0E3A8A).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.25f),
                            radius = size.width * 0.8f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF4C1D95).copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.88f),
                            radius = size.width * 0.95f
                        )
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFDBEAFE).copy(alpha = 0.7f), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.08f),
                            radius = size.width * 0.75f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFEDE9FE).copy(alpha = 0.7f), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.8f),
                            radius = size.width * 0.75f
                        )
                    )
                }
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderColor: Color = LocalAppColors.current.cardBorder,
    backgroundColor: Color = LocalAppColors.current.cardBg,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(borderWidth, borderColor, shape),
        content = content
    )
}

@Composable
fun AppLogoBadge(size: Dp = 38.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(12.dp, RoundedCornerShape(size * 0.3f), ambientColor = ElectricBlue, spotColor = NeonViolet)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(
                Brush.linearGradient(listOf(BrightSkyBlue, ElectricBlue, NeonViolet))
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ArrowDownward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun GlassCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    tint: Color = LocalAppColors.current.textPrimary
) {
    val colors = LocalAppColors.current
    IconButton(
        onClick = onClick,
        modifier = modifier.let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.cardBgElevated.copy(alpha = if (colors.isDark) 0.72f else 0.95f))
                .border(1.dp, colors.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    testTag: String = ""
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = ElectricBlue,
                spotColor = NeonViolet
            )
            .clip(shape)
            .background(
                if (enabled) colors.primaryGradient
                else Brush.horizontalGradient(listOf(colors.cardBgElevated, colors.cardBgElevated))
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.28f else 0.08f),
                shape = shape
            )
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = if (enabled) Color.White else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GlowingProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 9.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f),
        label = "progress_bar"
    )
    val colors = LocalAppColors.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + 6.dp)
    ) {
        val trackHeight = height.toPx()
        val cy = size.height / 2f
        val top = cy - trackHeight / 2f

        drawRoundRect(
            color = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )

        val fillWidth = (size.width * animated).coerceAtLeast(if (animated > 0f) trackHeight else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(BrightSkyBlue, ElectricBlue, NeonViolet)),
                topLeft = Offset(0f, top),
                size = Size(fillWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            // Glowing thumb dot
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = trackHeight * 1.15f,
                center = Offset(fillWidth, cy)
            )
            drawCircle(
                color = Color.White,
                radius = trackHeight * 0.62f,
                center = Offset(fillWidth, cy)
            )
        }
    }
}

/**
 * Circular colorful platform icons strictly matching the 5 requested platforms.
 */
@Composable
fun PlatformCircleIcon(
    platform: SupportedPlatform,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    when (platform) {
        SupportedPlatform.FACEBOOK -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(PlatformFacebookBlue),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.62f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val path = Path().apply {
                        moveTo(w * 0.6f, h)
                        lineTo(w * 0.6f, h * 0.56f)
                        lineTo(w * 0.78f, h * 0.56f)
                        lineTo(w * 0.82f, h * 0.38f)
                        lineTo(w * 0.6f, h * 0.38f)
                        lineTo(w * 0.6f, h * 0.28f)
                        cubicTo(w * 0.6f, h * 0.2f, w * 0.65f, h * 0.16f, w * 0.75f, h * 0.16f)
                        lineTo(w * 0.83f, h * 0.16f)
                        lineTo(w * 0.83f, h * 0.02f)
                        cubicTo(w * 0.77f, h * 0.01f, w * 0.68f, 0f, w * 0.6f, 0f)
                        cubicTo(w * 0.42f, 0f, w * 0.34f, h * 0.12f, w * 0.34f, h * 0.29f)
                        lineTo(w * 0.34f, h * 0.38f)
                        lineTo(w * 0.17f, h * 0.38f)
                        lineTo(w * 0.17f, h * 0.56f)
                        lineTo(w * 0.34f, h * 0.56f)
                        lineTo(w * 0.34f, h)
                        close()
                    }
                    drawPath(path = path, color = Color.White)
                }
            }
        }
        SupportedPlatform.YOUTUBE -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(PlatformYouTubeRed),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.42f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val path = Path().apply {
                        moveTo(w * 0.24f, h * 0.14f)
                        lineTo(w * 0.88f, h * 0.5f)
                        lineTo(w * 0.24f, h * 0.86f)
                        close()
                    }
                    drawPath(path = path, color = Color.White)
                }
            }
        }
        SupportedPlatform.INSTAGRAM -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(PlatformInstagramEnd, PlatformInstagramMid, PlatformInstagramStart),
                            start = Offset(0f, 0f),
                            end = Offset(100f, 100f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.52f)) {
                    val s = this.size.minDimension
                    val stroke = Stroke(width = s * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(s * 0.06f, s * 0.06f),
                        size = Size(s * 0.88f, s * 0.88f),
                        cornerRadius = CornerRadius(s * 0.26f, s * 0.26f),
                        style = stroke
                    )
                    drawCircle(
                        color = Color.White,
                        radius = s * 0.21f,
                        center = Offset(s * 0.5f, s * 0.5f),
                        style = stroke
                    )
                    drawCircle(
                        color = Color.White,
                        radius = s * 0.07f,
                        center = Offset(s * 0.74f, s * 0.26f)
                    )
                }
            }
        }
        SupportedPlatform.TIKTOK -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(PlatformTikTokBg)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.56f)) {
                    val w = this.size.width
                    val h = this.size.height
                    fun drawNote(dx: Float, dy: Float, tint: Color) {
                        val sw = w * 0.14f
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.56f + dx, h * 0.14f + dy),
                            end = Offset(w * 0.56f + dx, h * 0.68f + dy),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.56f + dx, h * 0.16f + dy),
                            end = Offset(w * 0.82f + dx, h * 0.30f + dy),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = tint,
                            radius = w * 0.19f,
                            center = Offset(w * 0.38f + dx, h * 0.71f + dy),
                            style = Stroke(width = sw)
                        )
                    }
                    drawNote(-w * 0.045f, -h * 0.03f, PlatformTikTokCyan)
                    drawNote(w * 0.045f, h * 0.03f, PlatformTikTokPink)
                    drawNote(0f, 0f, Color.White)
                }
            }
        }
        SupportedPlatform.SNAPCHAT -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(PlatformSnapchatYellow),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.58f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val ghost = Path().apply {
                        moveTo(w * 0.5f, h * 0.09f)
                        cubicTo(w * 0.31f, h * 0.09f, w * 0.25f, h * 0.24f, w * 0.25f, h * 0.43f)
                        lineTo(w * 0.15f, h * 0.48f)
                        lineTo(w * 0.24f, h * 0.55f)
                        cubicTo(w * 0.22f, h * 0.68f, w * 0.12f, h * 0.76f, w * 0.12f, h * 0.79f)
                        cubicTo(w * 0.22f, h * 0.84f, w * 0.32f, h * 0.82f, w * 0.37f, h * 0.88f)
                        cubicTo(w * 0.44f, h * 0.93f, w * 0.56f, h * 0.93f, w * 0.63f, h * 0.88f)
                        cubicTo(w * 0.68f, h * 0.82f, w * 0.78f, h * 0.84f, w * 0.88f, h * 0.79f)
                        cubicTo(w * 0.88f, h * 0.76f, w * 0.78f, h * 0.68f, w * 0.76f, h * 0.55f)
                        lineTo(w * 0.85f, h * 0.48f)
                        lineTo(w * 0.75f, h * 0.43f)
                        cubicTo(w * 0.75f, h * 0.24f, w * 0.69f, h * 0.09f, w * 0.5f, h * 0.09f)
                        close()
                    }
                    drawPath(ghost, Color.White)
                    drawPath(
                        ghost,
                        Color.Black,
                        style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun PlatformPillBadge(platform: SupportedPlatform, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.64f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PlatformCircleIcon(platform = platform, size = 18.dp)
            Text(
                text = strings.platformName(platform),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AudioWaveformVisualizer(
    progress: Float,
    modifier: Modifier = Modifier,
    barHeights: List<Float> = defaultWaveformBars
) {
    val colors = LocalAppColors.current
    Canvas(modifier = modifier) {
        val count = barHeights.size
        if (count == 0) return@Canvas
        val gap = size.width / (count * 1.9f)
        val barWidth = (size.width - gap * (count - 1)) / count
        val cy = size.height / 2f
        val playX = size.width * progress.coerceIn(0f, 1f)

        barHeights.forEachIndexed { i, ratio ->
            val x = i * (barWidth + gap)
            val bh = (size.height * ratio.coerceIn(0.14f, 0.92f))
            val passed = x + barWidth / 2f <= playX
            val brush = if (passed) {
                Brush.verticalGradient(listOf(BrightSkyBlue, IndigoGlow, NeonViolet))
            } else {
                Brush.verticalGradient(
                    listOf(
                        colors.textMuted.copy(alpha = 0.45f),
                        colors.textMuted.copy(alpha = 0.25f)
                    )
                )
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, cy - bh / 2f),
                size = Size(barWidth.coerceAtLeast(3f), bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
        // Central playhead indicator line
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(playX, size.height * 0.06f),
            end = Offset(playX, size.height * 0.94f),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
    }
}

private val defaultWaveformBars = listOf(
    0.18f, 0.30f, 0.48f, 0.26f, 0.56f, 0.72f, 0.38f, 0.84f, 0.62f, 0.44f,
    0.90f, 0.52f, 0.32f, 0.68f, 0.78f, 0.42f, 0.92f, 0.64f, 0.50f, 0.76f,
    0.88f, 0.48f, 0.62f, 0.80f, 0.36f, 0.58f, 0.70f, 0.44f, 0.54f, 0.28f,
    0.42f, 0.24f, 0.34f, 0.20f
)

@Composable
fun GlossyBottomNavBar(
    currentDestination: AppDestination,
    activeDownloadCount: Int,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    val items = listOf(
        Triple(AppDestination.HOME, strings.navHome, Icons.Rounded.Home),
        Triple(AppDestination.DOWNLOADS, strings.navDownloads, Icons.Rounded.Download),
        Triple(AppDestination.AUDIO, strings.navAudio, Icons.Rounded.MusicNote),
        Triple(AppDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings)
    )

    val effectiveDest = if (currentDestination == AppDestination.PREVIEW) {
        AppDestination.HOME
    } else {
        currentDestination
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navBarBg)
            .drawBehind {
                drawLine(
                    color = colors.cardBorder.copy(alpha = 0.65f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (dest, label, icon) ->
                val selected = effectiveDest == dest
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .padding(horizontal = 2.dp)
                        .clip(shape)
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(
                                        ElectricBlue.copy(alpha = 0.42f),
                                        IndigoGlow.copy(alpha = 0.25f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = BrightSkyBlue.copy(alpha = 0.55f),
                                    shape = shape
                                )
                            } else Modifier
                        )
                        .clickable { onNavigate(dest) }
                        .testTag("nav_${dest.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) Color.White else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            if (dest == AppDestination.DOWNLOADS && activeDownloadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(15.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(NeonViolet),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeDownloadCount.coerceAtMost(9).toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (selected) Color.White else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Spacer(Modifier.height(1.dp))
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .clip(CircleShape)
                                    .background(BrightSkyBlue)
                            )
                        }
                    }
                }
            }
        }
    }
}
