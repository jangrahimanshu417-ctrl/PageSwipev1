package com.pageswipe.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

data class StudioPalette(val dark: Boolean, val background: Color, val panel: Color, val ink: Color, val accent: Color, val paper: Color, val paperInk: Color)

fun palette(theme: VisualTheme) = when (theme) {
    VisualTheme.VINTAGE -> StudioPalette(true, Color(0xFF211C15), Color(0xFF30271B), Color(0xFFE6DBC5), Color(0xFFC6A568), Color(0xFFE4D7BD), Color(0xFF4B3A20))
    VisualTheme.CLEAN -> StudioPalette(false, Color(0xFFF4F3EE), Color.White, Color(0xFF253B38), Color(0xFF285C4C), Color(0xFFFFFEF8), Color(0xFF243D34))
    VisualTheme.BOTANICAL -> StudioPalette(false, Color(0xFFE8EEE0), Color(0xFFF4F7ED), Color(0xFF2B432C), Color(0xFF3E663C), Color(0xFFFFF9E6), Color(0xFF3A512E))
    VisualTheme.MIDNIGHT -> StudioPalette(true, Color(0xFF141827), Color(0xFF242A40), Color(0xFFE4E1F2), Color(0xFFB5A3E6), Color(0xFFE0DCEB), Color(0xFF352D4A))
    VisualTheme.AMOLED -> StudioPalette(true, Color.Black, Color.Black, Color(0xFFEEF2FA), Color(0xFFAFCBFF), Color.Black, Color(0xFFDEE8FC))
}

@Composable
fun PageSwipeTheme(theme: VisualTheme, content: @Composable () -> Unit) {
    val p = palette(theme)
    val scheme = if (p.dark) darkColorScheme(
        primary = p.accent, onPrimary = p.background, background = p.background, onBackground = p.ink,
        surface = p.panel, onSurface = p.ink, surfaceVariant = p.panel, onSurfaceVariant = p.ink,
        primaryContainer = p.paper, onPrimaryContainer = p.paperInk
    ) else lightColorScheme(
        primary = p.accent, onPrimary = Color.White, background = p.background, onBackground = p.ink,
        surface = p.panel, onSurface = p.ink, surfaceVariant = p.panel, onSurfaceVariant = p.ink,
        primaryContainer = p.paper, onPrimaryContainer = p.paperInk
    )
    val studioScheme = if (theme == VisualTheme.AMOLED) scheme.copy(
        secondary = p.accent, onSecondary = Color.Black,
        secondaryContainer = Color.Black, onSecondaryContainer = p.accent,
        surface = Color.Black.copy(alpha = 0.76f), surfaceVariant = Color.Black.copy(alpha = 0.76f),
        primaryContainer = Color.Black.copy(alpha = 0.76f), surfaceTint = Color.Transparent,
        surfaceDim = Color.Black, surfaceBright = Color.Black,
        surfaceContainerLowest = Color.Black, surfaceContainerLow = Color.Black,
        surfaceContainer = Color.Black, surfaceContainerHigh = Color.Black, surfaceContainerHighest = Color.Black
    ) else scheme
    MaterialTheme(colorScheme = studioScheme, typography = Typography(
        headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 30.sp),
        headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 25.sp),
        titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 21.sp),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
        labelLarge = TextStyle(fontSize = 12.sp)
    ), content = content)
}
