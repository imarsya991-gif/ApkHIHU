package com.hihu.app.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hihu.app.settings.SettingsStore

// Dark Anime / Neo-Tokyo HUD tokens
val BgVoid       = Color(0xFF07070D)
val BgSurface    = Color(0xFF10111C)
val BgSurface2   = Color(0xFF171928)
val BgTerminal   = Color(0xFF090A14)

val BorderSubtle = Color(0x18FFFFFF)
val BorderCyan   = Color(0x5538BDF8)
val BorderSakura = Color(0x55FF4D8D)

val SakuraNeon     = Color(0xFFFF4D8D)
val SpiritCyan     = Color(0xFF38BDF8)
val VioletAura     = Color(0xFFA855F7)
val OnAccent       = Color(0xFF09050B)

val TextPrimary   = Color(0xFFF6F7FC)
val TextSecondary = Color(0xFF9499B3)
val TextMuted     = Color(0xFF5D6380)

val ErrorNeon  = Color(0xFFFF5C7C)

val StorageSystem = Color(0xFF38BDF8)
val StorageMedia  = Color(0xFFFF4D8D)
val StorageDown   = Color(0xFFA855F7)
val StorageOther  = Color(0xFF475569)

val AnimeNeonGradient = Brush.horizontalGradient(
    colors = listOf(SakuraNeon, VioletAura, SpiritCyan)
)

@Composable
fun HihuTheme(darkTheme: Boolean = SettingsStore.darkMode, content: @Composable () -> Unit) {
    val accent = SettingsStore.accentColor()
    val accent2 = SettingsStore.accent2Color()
    val glass = SettingsStore.glassEnabled
    val radius = SettingsStore.cornerRadius.dp
    val amoled = SettingsStore.amoled
    val opacity = SettingsStore.cardOpacity.coerceIn(0.15f, 1f)
    val borderA = SettingsStore.borderAlpha.coerceIn(0f, 0.6f)
    val shapeStyle = SettingsStore.iconShape

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((radius.value + 4f).coerceAtMost(32f).dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    val isLightMode = !darkTheme || SettingsStore.surfaceMode == "LIGHT"
    val darkColors = darkColorScheme(
        primary = accent,
        onPrimary = OnAccent,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = accent,
        secondary = accent2,
        onSecondary = OnAccent,
        background = when {
            amoled -> Color(0xFF000000)
            glass -> Color(0xFF0B0E17).copy(alpha = opacity.coerceAtLeast(0.55f))
            else -> BgVoid
        },
        onBackground = TextPrimary,
        surface = when {
            amoled -> Color(0xFF0B0C10).copy(alpha = opacity)
            glass -> Color(0xFF151926).copy(alpha = opacity)
            else -> BgSurface.copy(alpha = opacity.coerceAtLeast(0.90f))
        },
        onSurface = TextPrimary,
        surfaceVariant = when {
            amoled -> Color(0xFF14161C).copy(alpha = opacity)
            glass -> Color(0xFF1A2030).copy(alpha = opacity)
            else -> BgSurface2.copy(alpha = opacity.coerceAtLeast(0.90f))
        },
        onSurfaceVariant = TextSecondary,
        outline = Color.White.copy(alpha = borderA),
        error = ErrorNeon,
    )

    val lightColors = lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = Color(0xFF1A1020),
        secondary = accent2,
        onSecondary = Color.White,
        background = Color(0xFFF4F6FB),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF).copy(alpha = opacity.coerceAtLeast(0.85f)),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFEEF1F7).copy(alpha = opacity.coerceAtLeast(0.85f)),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFF0F172A).copy(alpha = 0.10f),
        error = ErrorNeon,
    )

    MaterialTheme(
        colorScheme = if (isLightMode) lightColors else darkColors,
        shapes = shapes,
        content = content
    )
}

fun iconShapeFor(name: String, radiusDp: Float): androidx.compose.ui.graphics.Shape = when (name) {
    "CIRCLE" -> RoundedCornerShape(50)
    "ROUNDED" -> RoundedCornerShape(radiusDp.dp)
    "CUT_CORNER" -> CutCornerShape((radiusDp * 0.7f).dp)
    "HEXAGON" -> CutCornerShape((radiusDp * 0.45f).dp)
    else -> RoundedCornerShape((radiusDp * 0.9f).dp) // SQUIRCLE-ish
}
