package com.myvtube.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val YtBackground = Color(0xFF0F0F0F)
val YtSurface = Color(0xFF181818)
val YtSurfaceElevated = Color(0xFF272727)
val YtSurfaceHighlight = Color(0xFF3F3F3F)
val YtRed = Color(0xFFFF0000)
val YtRedAccent = Color(0xFFFF4E45)
val YtTextPrimary = Color(0xFFF1F1F1)
val YtTextSecondary = Color(0xFFAAAAAA)
val YtDivider = Color(0xFF2A2A2A)

private val MyVTubeColorScheme = darkColorScheme(
    primary = YtRed,
    onPrimary = Color.White,
    secondary = YtTextPrimary,
    onSecondary = YtBackground,
    background = YtBackground,
    onBackground = YtTextPrimary,
    surface = YtSurface,
    onSurface = YtTextPrimary,
    surfaceVariant = YtSurfaceElevated,
    onSurfaceVariant = YtTextSecondary,
    outline = YtDivider
)

@Composable
fun MyVTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MyVTubeColorScheme,
        content = content
    )
}
