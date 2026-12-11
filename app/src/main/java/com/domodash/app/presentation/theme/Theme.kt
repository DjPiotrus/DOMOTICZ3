package com.domodash.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WallDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),
    secondary = Color(0xFF38BDF8),
    tertiary = Color(0xFF10B981),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E24),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun DomoDashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WallDarkColorScheme,
        content = content
    )
}
