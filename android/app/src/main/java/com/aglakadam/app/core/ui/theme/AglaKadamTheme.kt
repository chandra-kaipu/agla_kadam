package com.aglakadam.app.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.model.ThemeMode

@Immutable
data class AglaKadamPalette(
    val background: Color,
    val text: Color,
    val accent: Color,
    val readableAccentText: Color,
    val subtleBorder: Color,
    val interactiveBorder: Color,
    val emergencyBorder: Color,
    val isNight: Boolean
)

val LightPalette = AglaKadamPalette(
    background = Color(0xFFFAF9F5),
    text = Color(0xFF141413),
    accent = Color(0xFFD97757),
    readableAccentText = Color(0xFFA8492B),
    subtleBorder = Color(0xFFE8E6DC),
    interactiveBorder = Color(0xFF6E6C64),
    emergencyBorder = Color(0xFFA8492B),
    isNight = false
)

val NightPalette = AglaKadamPalette(
    background = Color(0xFF262624),
    text = Color(0xFFFAF9F5),
    accent = Color(0xFFE08A6D),
    readableAccentText = Color(0xFFE08A6D),
    subtleBorder = Color(0xFF4A4945),
    interactiveBorder = Color(0xFF9C9990),
    emergencyBorder = Color(0xFFE08A6D),
    isNight = true
)

val LocalAglaKadamPalette = staticCompositionLocalOf { LightPalette }

private val AglaKadamTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 25.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun AglaKadamTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useNight = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.NIGHT -> true
    }

    val palette = if (useNight) NightPalette else LightPalette

    val colorScheme = if (useNight) {
        darkColorScheme(
            background = palette.background,
            surface = palette.background,
            onBackground = palette.text,
            onSurface = palette.text,
            primary = palette.accent,
            onPrimary = palette.background,
            outline = palette.interactiveBorder,
            outlineVariant = palette.subtleBorder
        )
    } else {
        lightColorScheme(
            background = palette.background,
            surface = palette.background,
            onBackground = palette.text,
            onSurface = palette.text,
            primary = palette.accent,
            onPrimary = palette.background,
            outline = palette.interactiveBorder,
            outlineVariant = palette.subtleBorder
        )
    }

    CompositionLocalProvider(LocalAglaKadamPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AglaKadamTypography,
            content = content
        )
    }
}
