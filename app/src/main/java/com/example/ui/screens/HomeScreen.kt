package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.SupportedPlatform
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleIconButton
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PlatformCircleIcon
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    onUrlChanged: (String) -> Unit,
    onPasteClick: () -> Unit,
    onDismissLinkFound: () -> Unit,
    onDownloadClick: () -> Unit,
    onPlatformClick: (SupportedPlatform) -> Unit,
    onSeeAllPlatformsClick: () -> Unit,
    onDismissPlatformsDialog: () -> Unit,
    onNotificationClick: () -> Unit,
    isEngineInitializing: Boolean = false,
    onInstagramLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current
    val scrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Header Row (App identity on start, Notification bell on end)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLogoBadge(size = 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.appNameFirst,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                ),
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.appNameSecond,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                ),
                                color = BrightSkyBlue
                            )
                        }
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                GlassCircleIconButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = strings.navDownloads,
                    onClick = onNotificationClick,
                    testTag = "home_notifications_button"
                )
            }

            Spacer(Modifier.height(6.dp))

            // Hero Banner Card (max height 120dp)
            HomeHeroBanner()

            Spacer(Modifier.height(6.dp))

            // Link Input Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                borderColor = colors.cardBorderGlow.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.cardBgElevated)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = BrightSkyBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.linkBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = "MP4 • MP3",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.textMuted
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    // Link Input Field + Paste Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.inputBg)
                            .border(
                                width = 1.dp,
                                color = if (state.detectedPlatform != null) ElectricBlue.copy(alpha = 0.7f)
                                else colors.cardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = if (state.detectedPlatform != null) BrightSkyBlue else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.urlInput.isEmpty()) {
                                Text(
                                    text = strings.linkPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                val urlScrollState = rememberScrollState()
                                BasicTextField(
                                    value = state.urlInput,
                                    onValueChange = onUrlChanged,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textPrimary,
                                        textDirection = TextDirection.Ltr
                                    ),
                                    cursorBrush = SolidColor(BrightSkyBlue),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(onGo = { onDownloadClick() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(urlScrollState)
                                        .testTag("url_input_field")
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        // Paste Button inside input box
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ElectricBlue.copy(alpha = 0.9f), IndigoGlow)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onPasteClick)
                                .padding(horizontal = 12.dp)
                                .testTag("paste_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.pasteButton,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.pasteButton,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Link Found Green Card (animated)
                    val showLinkFound = state.detectedPlatform != null && !state.linkFoundCardDismissed
                    AnimatedVisibility(
                        visible = showLinkFound,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val platform = state.detectedPlatform ?: SupportedPlatform.YOUTUBE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.linkFoundBg)
                                .border(1.dp, colors.linkFoundBorder, RoundedCornerShape(14.dp))
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                .testTag("link_found_card"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.linkFoundAccent.copy(alpha = 0.2f))
                                    .border(1.5.dp, colors.linkFoundAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.linkFoundAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.linkFoundTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${strings.platformName(platform)} • ${strings.linkFoundSubtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.linkFoundAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PlatformCircleIcon(platform = platform, size = 32.dp)
                            IconButton(
                                onClick = onDismissLinkFound,
                                modifier = Modifier.testTag("dismiss_link_found_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.closeLabel,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Social Media 5 Platform Icons Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.socialMediaHeader,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSeeAllPlatformsClick)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("see_all_platforms_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.seeAll,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightSkyBlue
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BrightSkyBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // STRICTLY 5 platforms: Facebook, YouTube, Instagram, TikTok, Snapchat
            val platforms = listOf(
                SupportedPlatform.FACEBOOK,
                SupportedPlatform.YOUTUBE,
                SupportedPlatform.INSTAGRAM,
                SupportedPlatform.TIKTOK,
                SupportedPlatform.SNAPCHAT
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                platforms.forEach { platform ->
                    val isDetected = state.detectedPlatform == platform
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (isDetected) colors.cardBgElevated else colors.cardBg
                            )
                            .border(
                                width = if (isDetected) 1.5.dp else 1.dp,
                                color = if (isDetected) NeonViolet else colors.cardBorder,
                                shape = shape
                            )
                            .clickable { onPlatformClick(platform) }
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                            .testTag("platform_chip_${platform.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlatformCircleIcon(platform = platform, size = 52.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.platformName(platform),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isDetected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isDetected) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Big Gradient Download Button (50dp height)
            GradientPrimaryButton(
                text = when {
                    state.isFetchingInfo -> state.fetchingStepText.ifBlank { strings.fetchingVideoInfoStep }
                    isEngineInitializing -> strings.errEngineBusy
                    else -> strings.downloadButton
                },
                icon = Icons.Rounded.ArrowDownward,
                isLoading = state.isFetchingInfo || isEngineInitializing,
                enabled = !isEngineInitializing,
                onClick = onDownloadClick,
                height = 50.dp,
                testTag = "home_download_button"
            )

            // Loading step text underneath button while analyzing or initializing engine
            AnimatedVisibility(visible = (state.isFetchingInfo && state.fetchingStepText.isNotBlank()) || isEngineInitializing) {
                Text(
                    text = if (state.isFetchingInfo) state.fetchingStepText else strings.errEngineBusy,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = BrightSkyBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("home_loading_step_text")
                )
            }

            // Accurate Kurdish Error Card + Real yt-dlp debug error + Retry button
            AnimatedVisibility(visible = !state.isFetchingInfo && !state.analysisErrorMessage.isNullOrBlank()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("home_error_card"),
                    cornerRadius = 14.dp,
                    borderColor = colors.dangerColor.copy(alpha = 0.65f),
                    backgroundColor = colors.dangerBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.analysisErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.dangerColor,
                            textAlign = TextAlign.Center
                        )
                        if (!state.analysisDebugError.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = state.analysisDebugError,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                                color = colors.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_error_debug_text")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.showInstagramLoginButton) {
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.cardBgElevated)
                                        .border(1.2.dp, Color(0xFFE1306C), RoundedCornerShape(14.dp))
                                        .clickable(onClick = onInstagramLoginClick)
                                        .padding(horizontal = 14.dp)
                                        .testTag("home_ig_login_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.igLoginButton,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primaryGradient)
                                    .clickable(onClick = onDownloadClick)
                                    .padding(horizontal = 20.dp)
                                    .testTag("home_retry_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.retryButton,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer reassurance strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.homeFooterStrip,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (state.showPlatformsInfoDialog) {
        AlertDialog(
            onDismissRequest = onDismissPlatformsDialog,
            containerColor = colors.cardBgElevated,
            title = {
                Text(
                    text = strings.supportedPlatformsTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.supportedPlatformsDesc,
                    color = colors.textSecondary,
                    lineHeight = 24.sp
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissPlatformsDialog) {
                    Text(strings.okLabel, color = BrightSkyBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HomeHeroBanner() {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_hero)
    } else null

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(shape)
            .background(Color(0xFF070C26))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(ElectricBlue.copy(alpha = 0.55f), NeonViolet.copy(alpha = 0.65f))
                ),
                shape = shape
            )
    ) {
        // Artwork backdrop
        AsyncImage(
            model = R.drawable.img_home_hero,
            contentDescription = strings.heroTitleLine1,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dark gradient overlay ensuring super crisp Sorani Kurdish text contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFF070C26).copy(alpha = 0.92f),
                        0.55f to Color(0xFF0B1136).copy(alpha = 0.72f),
                        1.0f to Color(0xFF140D3B).copy(alpha = 0.18f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = strings.heroTitleLine1,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.heroTitleLine2,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp
                    ),
                    color = Color(0xFF7DD3FC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.heroSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.11f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.heroPill,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            // Visual mini play cluster complementing artwork
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
