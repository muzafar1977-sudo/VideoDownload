package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AppExtendedColors(
    val isDark: Boolean,
    val bgDeep: Color,
    val cardBg: Color,
    val cardBgElevated: Color,
    val inputBg: Color,
    val cardBorder: Color,
    val cardBorderGlow: Color,
    val navBarBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val linkFoundBg: Color,
    val linkFoundBorder: Color,
    val linkFoundAccent: Color,
    val dangerBg: Color,
    val dangerColor: Color,
    val primaryGradient: Brush,
    val storageCardGradient: Brush,
    val activePillGradient: Brush
)

private val DarkExtended = AppExtendedColors(
    isDark = true,
    bgDeep = NavyDeep,
    cardBg = NavyCard.copy(alpha = 0.78f),
    cardBgElevated = NavyCardElevated.copy(alpha = 0.9f),
    inputBg = NavyInput.copy(alpha = 0.92f),
    cardBorder = NavyBorder.copy(alpha = 0.55f),
    cardBorderGlow = NavyBorderBright.copy(alpha = 0.85f),
    navBarBg = Color(0xFF0A0F28).copy(alpha = 0.94f),
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    linkFoundBg = EmeraldBg.copy(alpha = 0.86f),
    linkFoundBorder = EmeraldBorder.copy(alpha = 0.75f),
    linkFoundAccent = EmeraldText,
    dangerBg = ErrorBg.copy(alpha = 0.85f),
    dangerColor = ErrorRed,
    primaryGradient = Brush.horizontalGradient(listOf(ElectricBlue, IndigoGlow, NeonViolet)),
    storageCardGradient = Brush.linearGradient(
        listOf(Color(0xFF2855F6), Color(0xFF5D3FD3), Color(0xFF8C3AF5))
    ),
    activePillGradient = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF7C3AED)))
)

private val LightExtended = AppExtendedColors(
    isDark = false,
    bgDeep = LightBg,
    cardBg = LightCard,
    cardBgElevated = LightCardElevated,
    inputBg = LightInput,
    cardBorder = LightBorder,
    cardBorderGlow = ElectricBlue.copy(alpha = 0.65f),
    navBarBg = Color(0xFFFFFFFF).copy(alpha = 0.96f),
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight,
    linkFoundBg = Color(0xFFE7F9F1),
    linkFoundBorder = Color(0xFF16B978),
    linkFoundAccent = Color(0xFF059669),
    dangerBg = Color(0xFFFFEDF1),
    dangerColor = Color(0xFFE11D48),
    primaryGradient = Brush.horizontalGradient(listOf(ElectricBlue, IndigoGlow, NeonViolet)),
    storageCardGradient = Brush.linearGradient(
        listOf(Color(0xFF2563EB), Color(0xFF6366F1), Color(0xFF9333EA))
    ),
    activePillGradient = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF7C3AED)))
)

val LocalAppColors = staticCompositionLocalOf { DarkExtended }

private val DarkColorScheme = darkColorScheme(
    primary = IndigoGlow,
    onPrimary = Color.White,
    secondary = NeonViolet,
    onSecondary = Color.White,
    tertiary = BrightSkyBlue,
    background = NavyDeep,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = NavyBorder,
    error = ErrorRed
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    secondary = VibrantPurple,
    onSecondary = Color.White,
    tertiary = IndigoGlow,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    error = Color(0xFFE11D48)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VideoDownloadTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) DarkExtended else LightExtended
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAppColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
