package com.mirror.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MirrorColorScheme = darkColorScheme(
    primary = ThroneGold,
    onPrimary = MirrorCanvas,
    secondary = ChampagneRose,
    onSecondary = MirrorCanvas,
    background = MirrorCanvas,
    onBackground = WarmIvory,
    surface = ElevatedSurface,
    onSurface = WarmIvory,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = MutedSilver,
    outline = MutedSilver,
    error = Color(0xFFEF4444),
)

@Composable
fun MirrorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MirrorColorScheme,
        typography = MirrorTypography,
        content = content,
    )
}
