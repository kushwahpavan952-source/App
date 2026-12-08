package com.creator.uploadtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val YouTubeRed = Color(0xFFE53935)
val FacebookBlue = Color(0xFF1877F2)
val SuccessGreen = Color(0xFF2E7D32)
val PendingAmber = Color(0xFFEF6C00)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A237E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EAF6),
    onPrimaryContainer = Color(0xFF1A237E),
    secondary = Color(0xFF00695C),
    background = Color(0xFFF6F7FB),
    surface = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FA8DA),
    onPrimary = Color(0xFF121858),
    primaryContainer = Color(0xFF283593),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF80CBC4),
    background = Color(0xFF10131C),
    surface = Color(0xFF191D2B)
)

@Composable
fun UploadTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
