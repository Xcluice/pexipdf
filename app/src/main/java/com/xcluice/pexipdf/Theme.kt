package com.xcluice.pexipdf

import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Typography

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)
val FrauncesFamily = FontFamily(
    Font(R.font.fraunces_medium, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_semibold, FontWeight.Bold)
)

private fun interTypography(): Typography {
    val t = Typography()
    fun TextStyle.i() = copy(fontFamily = InterFamily)
    return t.copy(
        displayLarge = t.displayLarge.i(), displayMedium = t.displayMedium.i(), displaySmall = t.displaySmall.i(),
        headlineLarge = t.headlineLarge.i(), headlineMedium = t.headlineMedium.i(), headlineSmall = t.headlineSmall.i(),
        titleLarge = t.titleLarge.i(), titleMedium = t.titleMedium.i(), titleSmall = t.titleSmall.i(),
        bodyLarge = t.bodyLarge.i(), bodyMedium = t.bodyMedium.i(), bodySmall = t.bodySmall.i(),
        labelLarge = t.labelLarge.i(), labelMedium = t.labelMedium.i(), labelSmall = t.labelSmall.i()
    )
}

val PexiEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Immutable
class PxColors(
    val bg: Color,
    val surface: Color,
    val surfaceElev: Color,
    val surface2: Color,
    val ink: Color,
    val onInk: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val borderStrong: Color,
    val accent: Color,
    val accent2: Color,
    val accentSoft: Color,
    val green: Color,
    val amber: Color,
    val indigo: Color,
    val barBg: Color,
    val dark: Boolean
)

val LightPx = PxColors(
    bg = Color(0xFFF4F4F5),
    surface = Color(0xFFFFFFFF),
    surfaceElev = Color(0xFFFFFFFF),
    surface2 = Color(0xFFECECEE),
    ink = Color(0xFF0B0B0D),
    onInk = Color(0xFFFFFFFF),
    text = Color(0xFF0B0B0D),
    muted = Color(0xFF666670),
    border = Color(0xFFE2E2E6),
    borderStrong = Color(0xFFCCCCD4),
    accent = Color(0xFFC81E1E),
    accent2 = Color(0xFF991B1B),
    accentSoft = Color(0x1AC81E1E),
    green = Color(0xFF25855A),
    amber = Color(0xFFB87B1F),
    indigo = Color(0xFF2F4ACB),
    barBg = Color(0xF5FAFAFC),
    dark = false
)

val DarkPx = PxColors(
    bg = Color(0xFF0A0A0C),
    surface = Color(0xFF141417),
    surfaceElev = Color(0xFF1A1A1E),
    surface2 = Color(0xFF0F0F12),
    ink = Color(0xFFF4F4F6),
    onInk = Color(0xFF0A0A0C),
    text = Color(0xFFF4F4F6),
    muted = Color(0xFF8E8E98),
    border = Color(0xFF242429),
    borderStrong = Color(0xFF36363E),
    accent = Color(0xFFE5484D),
    accent2 = Color(0xFFF06A6E),
    accentSoft = Color(0x26E5484D),
    green = Color(0xFF4DB887),
    amber = Color(0xFFE0A84B),
    indigo = Color(0xFF5B76F5),
    barBg = Color(0xF5121216),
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
        MaterialTheme(colorScheme = scheme, typography = interTypography()) {
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(TextStyle(fontFamily = InterFamily))) {
                content(dark)
            }
        }
    }
}
