package com.ankan.nofaptracker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Scheme = darkColorScheme(
    primary = Color(0xFF22C55E),
    onPrimary = Color(0xFF052E16),
    background = Color(0xFF0B0F1A),
    onBackground = Color(0xFFE8ECF7),
    surface = Color(0xFF141A2B),
    onSurface = Color(0xFFE8ECF7),
    surfaceVariant = Color(0xFF1F2740),
    onSurfaceVariant = Color(0xFF8A94B0),
    error = Color(0xFFEF4444)
)

@Composable
fun NoFapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
