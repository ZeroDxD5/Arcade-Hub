package com.arcadehub.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.arcadehub.app.data.ThemeMode

private val DarkColors = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    background = Color(0xFF0B0D11),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF141820),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF1B202B),
    onSurfaceVariant = Color(0xFF929BAC),
    outline = Color(0xFF252C3B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF0F141E),
    surface = Color.White,
    onSurface = Color(0xFF0F141E),
    surfaceVariant = Color(0xFFEBEEF4),
    onSurfaceVariant = Color(0xFF5A6475),
    outline = Color(0xFFDCE1EB)
)

@Composable
fun ArcadeHubTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content
    )
}
