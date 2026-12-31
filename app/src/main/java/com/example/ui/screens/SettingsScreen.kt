package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AudioQuality
import com.example.data.model.NetworkPreference
import com.example.data.model.SupportedPlatform
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleIconButton
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PlatformCircleIcon
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NeonViolet

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isCheckingEngine: Boolean,
    isCheckingAppUpdate: Boolean,
    onBack: () -> Unit,
    onNetworkChanged: (NetworkPreference) -> Unit,
    onDefaultVideoQualityChanged: (Int) -> Unit,
    onDefaultAudioQualityChanged: (AudioQuality) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onCheckEngineUpdate: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    isInstagramLoggedIn: Boolean = false,
    onInstagramLoginClick: () -> Unit = {},
    onInstagramLogoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassCircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backToHome,
                        onClick = onBack,
                        testTag = "settings_back_button"
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                AppLogoBadge(size = 38.dp)
            }

            // Network Mode
            SettingsSectionCard(
                icon = Icons.Rounded.Wifi,
                title = strings.networkSettingTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SelectablePillChip(
                        label = strings.networkWifiAndData,
                        selected = settings.networkPreference == NetworkPreference.WIFI_AND_DATA,
                        onClick = { onNetworkChanged(NetworkPreference.WIFI_AND_DATA) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_network_both"
                    )
                    SelectablePillChip(
                        label = strings.networkWifiOnly,
                        selected = settings.networkPreference == NetworkPreference.WIFI_ONLY,
                        onClick = { onNetworkChanged(NetworkPreference.WIFI_ONLY) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_network_wifi"
                    )
                }
            }

            // Default Video Quality
            SettingsSectionCard(
                icon = Icons.Rounded.HighQuality,
                title = strings.defaultVideoQualityTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1080, 720, 480, 360).forEach { height ->
                        SelectablePillChip(
                            label = "${height}p",
                            selected = settings.defaultVideoQuality == height,
                            onClick = { onDefaultVideoQualityChanged(height) },
                            modifier = Modifier.weight(1f),
                            testTag = "setting_video_q_$height"
                        )
                    }
                }
            }

            // Default Audio Quality
            SettingsSectionCard(
                icon = Icons.Rounded.MusicNote,
                title = strings.defaultAudioQualityTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(AudioQuality.HIGH, AudioQuality.MEDIUM, AudioQuality.STANDARD).forEach { q ->
                        SelectablePillChip(
                            label = "${q.kbps}kbps",
                            selected = settings.defaultAudioQuality == q,
                            onClick = { onDefaultAudioQualityChanged(q) },
                            modifier = Modifier.weight(1f),
                            testTag = "setting_audio_q_${q.kbps}"
                        )
                    }
                }
            }

            // Download Folder
            SettingsSectionCard(
                icon = Icons.Rounded.Folder,
                title = strings.downloadFolderTitle
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.inputBg)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = BrightSkyBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = settings.downloadFolderLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Appearance (Dark / Light mode)
            SettingsSectionCard(
                icon = if (settings.darkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                title = strings.appearanceTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SelectablePillChip(
                        label = strings.darkModeLabel,
                        selected = settings.darkMode,
                        onClick = { onDarkModeChanged(true) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_theme_dark"
                    )
                    SelectablePillChip(
                        label = strings.lightModeLabel,
                        selected = !settings.darkMode,
                        onClick = { onDarkModeChanged(false) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_theme_light"
                    )
                }
            }

            // Language (Kurdish default / Arabic / English)
            SettingsSectionCard(
                icon = Icons.Rounded.Language,
                title = strings.languageTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        SelectablePillChip(
                            label = lang.displayName,
                            selected = settings.language == lang,
                            onClick = { onLanguageChanged(lang) },
                            modifier = Modifier.weight(1f),
                            testTag = "setting_lang_${lang.code}"
                        )
                    }
                }
            }

            // Instagram Login Section (official WebView cookies.txt)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            PlatformCircleIcon(platform = SupportedPlatform.INSTAGRAM, size = 28.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isInstagramLoggedIn) strings.igLoggedInStatus else strings.instagram,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (isInstagramLoggedIn) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.dangerBg)
                                .border(1.dp, colors.dangerColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onInstagramLogoutClick)
                                .testTag("settings_ig_logout_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.igLogoutButton,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = colors.dangerColor
                            )
                        }
                    } else {
                        GradientPrimaryButton(
                            text = strings.igLoginButton,
                            onClick = onInstagramLoginClick,
                            height = 48.dp,
                            testTag = "settings_ig_login_button"
                        )
                    }
                }
            }

            // Engine Section (yt-dlp version + manual update button)
            SettingsSectionCard(
                icon = Icons.Rounded.Memory,
                title = strings.engineSectionTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.engineVersionLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElectricBlue.copy(alpha = 0.25f))
                            .border(1.dp, BrightSkyBlue.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = settings.engineVersion,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                GradientPrimaryButton(
                    text = strings.checkEngineUpdateBtn,
                    icon = Icons.Rounded.Refresh,
                    isLoading = isCheckingEngine,
                    onClick = onCheckEngineUpdate,
                    height = 48.dp,
                    testTag = "check_engine_update_button"
                )
            }

            // App Update Section (GitHub Releases)
            SettingsSectionCard(
                icon = Icons.Rounded.SystemUpdate,
                title = strings.appUpdateTitle
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardBgElevated)
                        .border(1.2.dp, NeonViolet.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .clickable(enabled = !isCheckingAppUpdate, onClick = onCheckAppUpdate)
                        .testTag("check_app_update_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCheckingAppUpdate) {
                        CircularProgressIndicator(
                            color = BrightSkyBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = BrightSkyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.checkAppUpdateBtn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // About Card (ڤیدیۆ داونلۆد, version 1.0, developer مظفر طه)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                borderColor = colors.cardBorderGlow.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.aboutTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    AboutInfoRow(strings.aboutAppLabel, "${strings.appNameFirst} ${strings.appNameSecond}")
                    Spacer(Modifier.height(6.dp))
                    AboutInfoRow(strings.aboutVersionLabel, BuildConfig.VERSION_NAME)
                    Spacer(Modifier.height(6.dp))
                    AboutInfoRow(strings.aboutDeveloperLabel, strings.developerName, icon = Icons.Rounded.Code)
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ElectricBlue.copy(alpha = 0.3f), NeonViolet.copy(alpha = 0.3f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BrightSkyBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun SelectablePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(
                if (selected) colors.activePillGradient
                else Brush.horizontalGradient(listOf(colors.inputBg, colors.inputBg))
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.35f) else colors.cardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            ),
            color = if (selected) Color.White else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
    icon: ImageVector? = null
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.inputBg)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = BrightSkyBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
    }
}
