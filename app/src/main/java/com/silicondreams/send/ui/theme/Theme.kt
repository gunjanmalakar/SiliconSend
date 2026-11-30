package com.silicondreams.send.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightSecondary,
    onSecondary = Color.White,
    tertiary = SendAmber,
    background = LightBg,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF475569),
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Navy900,
    secondary = DarkSecondary,
    onSecondary = Navy900,
    tertiary = SendAmber,
    background = DarkBg,
    onBackground = Color(0xFFE6EDF7),
    surface = DarkSurface,
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Navy700,
    onSurfaceVariant = Color(0xFF9FB3CF),
)

@Composable
fun SiliconSendTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
