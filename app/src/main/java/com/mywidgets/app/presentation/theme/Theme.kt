package com.mywidgets.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mywidgets.app.domain.model.AppThemeMode

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6C8CFF),
    onPrimary = Color(0xFF0A0D14),
    background = Color(0xFF0D0F14),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF161922),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF202432),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF2D3346)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF3B5BDB),
    onPrimary = Color.White,
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9EDF7),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFD5DCEB)
)

@Composable
fun MyWidgetsTheme(
    mode: AppThemeMode = AppThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val isDark = when (mode) {
        AppThemeMode.AUTO -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (isDark) DarkScheme else LightScheme,
        content = content
    )
}
