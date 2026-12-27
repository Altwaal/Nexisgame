package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NexiColorScheme = darkColorScheme(
    primary = NexiCyan,
    onPrimary = InkDark,
    primaryContainer = NexiCyanDark,
    onPrimaryContainer = CreamParchment,
    secondary = AmberGold,
    onSecondary = InkDark,
    secondaryContainer = AmberGoldDark,
    onSecondaryContainer = CreamParchment,
    tertiary = EpicViolet,
    onTertiary = InkDark,
    background = NightPlum,
    onBackground = CreamParchment,
    surface = SurfacePlum,
    onSurface = CreamParchment,
    surfaceVariant = SurfacePlumElevated,
    onSurfaceVariant = CreamMuted,
    error = ChiliRed,
    onError = CreamParchment,
    outline = InkDark,
)

private val NexiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NexiColorScheme,
        typography = Typography,
        shapes = NexiShapes,
        content = content,
    )
}
