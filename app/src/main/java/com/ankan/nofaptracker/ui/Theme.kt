package com.ankan.nofaptracker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFF59E0B)
val Emerald = Color(0xFF22C55E)

private val Scheme = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF052E16),
    background = Color(0xFF0B0F1A),
    onBackground = Color(0xFFE8ECF7),
    surface = Color(0xFF131A2C),
    onSurface = Color(0xFFE8ECF7),
    surfaceVariant = Color(0xFF222C47),
    onSurfaceVariant = Color(0xFF8E99B8),
    error = Color(0xFFEF4444)
)

@Composable
fun NoFapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
