package com.zer0.smartvoice.ui.theme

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
import com.zer0.smartvoice.model.AppThemeMode

@Immutable
data class Zer0Palette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentMuted: Color,
    val positive: Color,
    val warning: Color,
    val isDark: Boolean
)

val HitamMerahPutihPalette = Zer0Palette(
    background = Color(0xFF0A0A0C),
    surface = Color(0xFF141418),
    surfaceElevated = Color(0xFF1C1C22),
    border = Color(0xFF2A2A32),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA1A1AA),
    accent = Color(0xFFDC2626),       // Crimson Red
    onAccent = Color(0xFFFFFFFF),
    accentMuted = Color(0xFF3B1214),
    positive = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    isDark = true
)

val PutihHijauPalette = Zer0Palette(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F8F6),
    surfaceElevated = Color(0xFFEBF2EE),
    border = Color(0xFFD6E3DB),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accent = Color(0xFF16A34A),       // Emerald Green
    onAccent = Color(0xFFFFFFFF),
    accentMuted = Color(0xFFDCFCE7),
    positive = Color(0xFF15803D),
    warning = Color(0xFFD97706),
    isDark = false
)

val ChristmasPalette = Zer0Palette(
    background = Color(0xFF06130D),   // Deep Pine Night
    surface = Color(0xFF0C2117),      // Holly Pine
    surfaceElevated = Color(0xFF143123),
    border = Color(0xFF22543D),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFBBF7D0),
    accent = Color(0xFFDC2626),       // Festive Crimson Red
    onAccent = Color(0xFFFFFFFF),
    accentMuted = Color(0xFF451418),
    positive = Color(0xFF22C55E),     // Pine Green LED highlight
    warning = Color(0xFFF59E0B),      // Warm Christmas Gold
    isDark = true
)

val LocalZer0Palette = staticCompositionLocalOf { HitamMerahPutihPalette }

private val Zer0Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun Zer0SmartVoiceTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val palette = when (themeMode) {
        AppThemeMode.DARK_CRIMSON -> HitamMerahPutihPalette
        AppThemeMode.LIGHT_EMERALD -> PutihHijauPalette
        AppThemeMode.CHRISTMAS -> ChristmasPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalZer0Palette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Zer0Typography,
            content = content
        )
    }
}
