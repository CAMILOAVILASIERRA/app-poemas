package com.poemas.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF123F3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE9DE),
    onPrimaryContainer = Color(0xFF0F2B28),
    secondary = Color(0xFF6E263D),
    tertiary = Color(0xFFA67C2E),
    background = Color(0xFFFCF8F0),
    onBackground = Color(0xFF1A1510),
    surface = Color(0xFFFFFFFA),
    onSurface = Color(0xFF1A1510),
    surfaceVariant = Color(0xFFF5EDDC),
    onSurfaceVariant = Color(0xFF2C2418),
    outline = Color(0xFFA67C2E)
)

@Composable
fun PoemasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        content = content
    )
}
