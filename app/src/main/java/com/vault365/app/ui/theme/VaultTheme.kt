package com.vault365.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vault365.app.domain.ThemeMode

@Immutable
data class VaultColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val highValue: Color,
    val highValueSurface: Color,
    val highValueBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val danger: Color,
    val dangerSurface: Color,
    val progressTrack: Color
)

private val DarkSagePalette = VaultColors(
    isDark = true,
    background = Color(0xFF0D110F),
    surface = Color(0xFF161D19),
    surfaceVariant = Color(0xFF1E2822),
    border = Color(0xFF26332C),
    accent = Color(0xFF6EE7B7),
    onAccent = Color(0xFF052E1F),
    accentSoft = Color(0x246EE7B7),
    highValue = Color(0xFFFBBF24),
    highValueSurface = Color(0x14FBBF24),
    highValueBorder = Color(0x73FBBF24),
    textPrimary = Color(0xFFF0FDF4),
    textMuted = Color(0xFF86A395),
    danger = Color(0xFFF87171),
    dangerSurface = Color(0x1FF87171),
    progressTrack = Color(0xFF223029)
)

private val LightSagePalette = VaultColors(
    isDark = false,
    background = Color(0xFFF4F7F5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEAF1ED),
    border = Color(0xFFDCE6E0),
    accent = Color(0xFF059669),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1F059669),
    highValue = Color(0xFFD97706),
    highValueSurface = Color(0x14D97706),
    highValueBorder = Color(0x7AD97706),
    textPrimary = Color(0xFF0F1F18),
    textMuted = Color(0xFF527063),
    danger = Color(0xFFDC2626),
    dangerSurface = Color(0x1ADC2626),
    progressTrack = Color(0xFFE1ECE6)
)

val LocalVaultColors = staticCompositionLocalOf { DarkSagePalette }

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkSagePalette.accent,
    onPrimary = DarkSagePalette.onAccent,
    primaryContainer = DarkSagePalette.accentSoft,
    onPrimaryContainer = DarkSagePalette.accent,
    secondary = DarkSagePalette.highValue,
    onSecondary = Color(0xFF2A1900),
    background = DarkSagePalette.background,
    onBackground = DarkSagePalette.textPrimary,
    surface = DarkSagePalette.surface,
    onSurface = DarkSagePalette.textPrimary,
    surfaceVariant = DarkSagePalette.surfaceVariant,
    onSurfaceVariant = DarkSagePalette.textMuted,
    outline = DarkSagePalette.border,
    outlineVariant = DarkSagePalette.border,
    error = DarkSagePalette.danger,
    onError = Color(0xFF3B0909)
)

private val LightMaterialScheme = lightColorScheme(
    primary = LightSagePalette.accent,
    onPrimary = LightSagePalette.onAccent,
    primaryContainer = LightSagePalette.accentSoft,
    onPrimaryContainer = LightSagePalette.accent,
    secondary = LightSagePalette.highValue,
    onSecondary = Color(0xFFFFFFFF),
    background = LightSagePalette.background,
    onBackground = LightSagePalette.textPrimary,
    surface = LightSagePalette.surface,
    onSurface = LightSagePalette.textPrimary,
    surfaceVariant = LightSagePalette.surfaceVariant,
    onSurfaceVariant = LightSagePalette.textMuted,
    outline = LightSagePalette.border,
    outlineVariant = LightSagePalette.border,
    error = LightSagePalette.danger,
    onError = Color(0xFFFFFFFF)
)

private val VaultTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)

@Composable
fun Vault365Theme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == ThemeMode.DARK_SAGE) DarkSagePalette else LightSagePalette
    val colorScheme = if (themeMode == ThemeMode.DARK_SAGE) DarkMaterialScheme else LightMaterialScheme

    CompositionLocalProvider(LocalVaultColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VaultTypography,
            content = content
        )
    }
}

object VaultTheme {
    val colors: VaultColors
        @Composable
        get() = LocalVaultColors.current
}
