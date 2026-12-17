package com.nopvi.mymusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = accentDark,
    onPrimary = backgroundDark,
    secondary = accentSoftDark,
    onSecondary = backgroundDark,
    background = backgroundDark,
    onBackground = onSurfaceDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceRaisedDark,
    onSurfaceVariant = mutedDark,
)

private val LightColorScheme = lightColorScheme(
    primary = accentLight,
    onPrimary = surfaceLight,
    secondary = accentSoftLight,
    onSecondary = surfaceLight,
    background = backgroundLight,
    onBackground = onSurfaceLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceRaisedLight,
    onSurfaceVariant = mutedLight,
)

@Composable
fun MyMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
