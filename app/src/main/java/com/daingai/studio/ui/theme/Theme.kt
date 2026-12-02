package com.daingai.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = PurpleAccent,
    onPrimary = Color.White,
    secondary = CyanAccent,
    onSecondary = Color(0xFF002026),
    background = DarkBg,
    onBackground = Color(0xFFECE8F7),
    surface = DarkSurface,
    onSurface = Color(0xFFECE8F7),
    surfaceVariant = DarkSurface2,
    onSurfaceVariant = Color(0xFFC9C2E0),
    outline = Color(0xFF4A4463)
)

private val LightScheme = lightColorScheme(
    primary = PurpleAccent,
    onPrimary = Color.White,
    secondary = CyanAccent,
    onSecondary = Color(0xFF00363D),
    background = LightBg,
    onBackground = Color(0xFF1A1528),
    surface = LightSurface,
    onSurface = Color(0xFF1A1528),
    surfaceVariant = LightSurface2,
    onSurfaceVariant = Color(0xFF4A445E),
    outline = Color(0xFFB8B0CC)
)

@Composable
fun DaingAITheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content
    )
}
