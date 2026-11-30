package com.xcluice.pexipdf

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
class PxColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val onInk: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val accent: Color,
    val green: Color,
    val amber: Color,
    val indigo: Color,
    val dark: Boolean
)

val LightPx = PxColors(
    bg = Color(0xFFF4F4F5),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEDEDEF),
    ink = Color(0xFF0A0A0C),
    onInk = Color(0xFFFFFFFF),
    text = Color(0xFF0A0A0C),
    muted = Color(0xFF6C6C72),
    border = Color(0xFFE2E2E6),
    accent = Color(0xFFC81E1E),
    green = Color(0xFF2E8B62),
    amber = Color(0xFFC98A2B),
    indigo = Color(0xFF5B76F5),
    dark = false
)

val DarkPx = PxColors(
    bg = Color(0xFF0A0A0C),
    surface = Color(0xFF141417),
    surface2 = Color(0xFF1D1D21),
    ink = Color(0xFFF4F4F5),
    onInk = Color(0xFF0A0A0C),
    text = Color(0xFFF4F4F5),
    muted = Color(0xFF9A9AA2),
    border = Color(0xFF27272C),
    accent = Color(0xFFE5484D),
    green = Color(0xFF4DB887),
    amber = Color(0xFFE0A446),
    indigo = Color(0xFF7B93FF),
    dark = true
)

val LocalPx = staticCompositionLocalOf { LightPx }

object Px {
    val c: PxColors @Composable @ReadOnlyComposable get() = LocalPx.current
}

/** mode: 0 = system, 1 = light (default), 2 = dark */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PexiTheme(mode: Int, content: @Composable (Boolean) -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val px = if (dark) DarkPx else LightPx
    val scheme = if (dark) {
        darkColorScheme(
            primary = px.ink,
            onPrimary = px.onInk,
            background = px.bg,
            surface = px.surface,
            onSurface = px.text,
            onBackground = px.text,
            surfaceVariant = px.surface2,
            outline = px.border
        )
    } else {
        lightColorScheme(
            primary = px.ink,
            onPrimary = px.onInk,
            background = px.bg,
            surface = px.surface,
            onSurface = px.text,
            onBackground = px.text,
            surfaceVariant = px.surface2,
            outline = px.border
        )
    }
    CompositionLocalProvider(LocalPx provides px, LocalRippleConfiguration provides null) {
        MaterialTheme(colorScheme = scheme) { content(dark) }
    }
}
