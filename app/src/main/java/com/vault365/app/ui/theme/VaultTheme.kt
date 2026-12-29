package com.vault365.app.ui.theme

import androidx.compose.material3.ColorScheme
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

/**
 * Calm, low-glare palette. The accent is reserved for the `OK` pill and tiny active indicators;
 * everything else is graphite, off-white and muted sage.
 */
@Immutable
data class VaultColors(
    val isDark: Boolean,
    /** Canvas behind every screen. */
    val background: Color,
    /** Inactive tiles and subtle flat surfaces. */
    val surface: Color,
    /** Bottom sheets and dialogs, one step off the canvas. */
    val surfaceRaised: Color,
    val completedFill: Color,
    val completedText: Color,
    val tileText: Color,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val divider: Color,
    val danger: Color,
    val pillBackground: Color,
    val pillText: Color,
    val pillAction: Color
)

private val DarkPalette = VaultColors(
    isDark = true,
    background = Color(0xFF090C0A),
    surface = Color(0xFF181C19),
    surfaceRaised = Color(0xFF111512),
    completedFill = Color(0xFF24332A),
    completedText = Color(0xFFA7C9B7),
    tileText = Color(0xFFB8C2BC),
    accent = Color(0xFF8FB8A2),
    onAccent = Color(0xFF0B110E),
    textPrimary = Color(0xFFF4F6F5),
    textMuted = Color(0xFF6B7770),
    divider = Color(0xFF1F2421),
    danger = Color(0xFFC9918A),
    pillBackground = Color(0xFF232925),
    pillText = Color(0xFFF4F6F5),
    pillAction = Color(0xFF8FB8A2)
)

private val LightPalette = VaultColors(
    isDark = false,
    background = Color(0xFFF7F8F7),
    surface = Color(0xFFEAECEB),
    surfaceRaised = Color(0xFFFFFFFF),
    completedFill = Color(0xFFD6E5DC),
    completedText = Color(0xFF1F3B2D),
    tileText = Color(0xFF39433D),
    accent = Color(0xFF4D7C64),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF111613),
    textMuted = Color(0xFF6B7770),
    divider = Color(0xFFDFE3E0),
    danger = Color(0xFFA9554C),
    pillBackground = Color(0xFF1E2621),
    pillText = Color(0xFFF4F6F5),
    pillAction = Color(0xFFA7C9B7)
)

private fun VaultColors.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = completedFill,
        onPrimaryContainer = completedText,
        secondary = accent,
        onSecondary = onAccent,
        background = background,
        onBackground = textPrimary,
        surface = surfaceRaised,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceVariant = textMuted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surfaceRaised,
        surfaceContainer = surfaceRaised,
        surfaceContainerHigh = surfaceRaised,
        surfaceContainerHighest = surface,
        outline = divider,
        outlineVariant = divider,
        error = danger,
        onError = onAccent
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = completedFill,
        onPrimaryContainer = completedText,
        secondary = accent,
        onSecondary = onAccent,
        background = background,
        onBackground = textPrimary,
        surface = surfaceRaised,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceVariant = textMuted,
        surfaceContainerLowest = surfaceRaised,
        surfaceContainerLow = surfaceRaised,
        surfaceContainer = surfaceRaised,
        surfaceContainerHigh = surfaceRaised,
        surfaceContainerHighest = surface,
        outline = divider,
        outlineVariant = divider,
        error = danger,
        onError = onAccent
    )
}

private val DarkScheme = DarkPalette.toColorScheme()
private val LightScheme = LightPalette.toColorScheme()

private const val TABULAR = "tnum"

private val VaultTypography = Typography(
    // Keypad amount display.
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        lineHeight = 72.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = TABULAR
    ),
    // Totals on Stats and in the tile sheet.
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TABULAR
    ),
    // Keypad digits.
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontFeatureSettings = TABULAR
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = TABULAR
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
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR
    )
)

val LocalVaultColors = staticCompositionLocalOf { DarkPalette }

@Composable
fun Vault365Theme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == ThemeMode.DARK_SAGE
    CompositionLocalProvider(LocalVaultColors provides if (isDark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (isDark) DarkScheme else LightScheme,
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
