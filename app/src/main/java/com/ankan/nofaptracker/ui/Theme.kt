package com.ankan.nofaptracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** Extra Sage colors that Material3 has no slot for. */
class SageExtras(val coral: Color, val gold: Color, val isDark: Boolean)

val LocalSage = staticCompositionLocalOf { SageExtras(Color(0xFFC8553D), Color(0xFF9A6A12), false) }

/** False when the user turned animations off in Settings. */
val LocalAnimations = staticCompositionLocalOf { true }

val LIGHT_ACCENTS = listOf(
    Color(0xFF1F5C4A), Color(0xFF2F5D8A), Color(0xFF7A4E9B), Color(0xFFB5532F), Color(0xFF3C3C3C)
)
val DARK_ACCENTS = listOf(
    Color(0xFF5FBF9F), Color(0xFF7DB4F0), Color(0xFFB79CE8), Color(0xFFF0A27A), Color(0xFFE4E4E4)
)

fun isDarkMode(mode: Int, system: Boolean): Boolean = when (mode) {
    1 -> true
    2 -> system
    else -> false
}

@Composable
private fun Color.smooth(): Color =
    animateColorAsState(this, tween(450), label = "themeColor").value

@Composable
fun NoFapTheme(
    mode: Int,
    accent: Int,
    textScale: Float = 1f,
    animations: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = isDarkMode(mode, isSystemInDarkTheme())
    val palette = if (dark) DARK_ACCENTS else LIGHT_ACCENTS
    val acc = palette[accent.coerceIn(0, palette.lastIndex)]
    val onAcc = if (acc.luminance() > 0.5f) Color(0xFF07140E) else Color.White
    val extras = if (dark) SageExtras(Color(0xFFE8795C), Color(0xFFE0B04A), true)
    else SageExtras(Color(0xFFC8553D), Color(0xFF9A6A12), false)

    val bg = (if (dark) Color(0xFF0E1613) else Color(0xFFE6EDE9)).smooth()
    val surface = (if (dark) Color(0xFF16211D) else Color(0xFFF7FAF8)).smooth()
    val line = (if (dark) Color(0xFF2A3B34) else Color(0xFFCFDAD4)).smooth()
    val fg = (if (dark) Color(0xFFE4F0EA) else Color(0xFF18322B)).smooth()
    val mute = (if (dark) Color(0xFF8FA89D) else Color(0xFF5C776D)).smooth()
    val primary = acc.smooth()
    val danger = if (dark) Color(0xFFF0786B) else Color(0xFFB3372B)

    val scheme = if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onAcc, background = bg, onBackground = fg,
            surface = surface, onSurface = fg, surfaceVariant = line, onSurfaceVariant = mute,
            error = danger, secondary = extras.coral, outline = line
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onAcc, background = bg, onBackground = fg,
            surface = surface, onSurface = fg, surfaceVariant = line, onSurfaceVariant = mute,
            error = danger, secondary = extras.coral, outline = line
        )
    }
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalSage provides extras,
        LocalAnimations provides animations,
        LocalDensity provides Density(base.density, base.fontScale * textScale)
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
