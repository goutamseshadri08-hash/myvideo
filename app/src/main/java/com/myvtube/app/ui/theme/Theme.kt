package com.myvtube.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.myvtube.app.ui.AppLayout

val YtBackground = Color(0xFF0F0F0F)
val YtSurface = Color(0xFF181818)
val YtSurfaceElevated = Color(0xFF272727)
val YtSurfaceHighlight = Color(0xFF3F3F3F)
val YtRed = Color(0xFFFF0000)
val YtRedAccent = Color(0xFFFF4E45)
val YtTextPrimary = Color(0xFFF1F1F1)
val YtTextSecondary = Color(0xFFAAAAAA)
val YtDivider = Color(0xFF2A2A2A)

val NfBackground = Color(0xFF000000)
val NfSurface = Color(0xFF141414)
val NfSurfaceElevated = Color(0xFF1F1F1F)
val NfSurfaceHighlight = Color(0xFF333333)
val NfRed = Color(0xFFE50914)
val NfRedAccent = Color(0xFFF40612)
val NfTextPrimary = Color(0xFFFFFFFF)
val NfTextSecondary = Color(0xFFB3B3B3)
val NfDivider = Color(0xFF262626)

@Immutable
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val accent: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color
)

val YouTubeAppColors = AppColors(
    background = YtBackground,
    surface = YtSurface,
    surfaceElevated = YtSurfaceElevated,
    surfaceHighlight = YtSurfaceHighlight,
    accent = YtRed,
    accentSecondary = YtRedAccent,
    textPrimary = YtTextPrimary,
    textSecondary = YtTextSecondary,
    divider = YtDivider
)

val NetflixAppColors = AppColors(
    background = NfBackground,
    surface = NfSurface,
    surfaceElevated = NfSurfaceElevated,
    surfaceHighlight = NfSurfaceHighlight,
    accent = NfRed,
    accentSecondary = NfRedAccent,
    textPrimary = NfTextPrimary,
    textSecondary = NfTextSecondary,
    divider = NfDivider
)

val LocalAppLayout = staticCompositionLocalOf { AppLayout.YOUTUBE }
val LocalAppColors = staticCompositionLocalOf { YouTubeAppColors }

private val YouTubeColorScheme = darkColorScheme(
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

private val NetflixColorScheme = darkColorScheme(
    primary = NfRed,
    onPrimary = Color.White,
    secondary = NfTextPrimary,
    onSecondary = NfBackground,
    background = NfBackground,
    onBackground = NfTextPrimary,
    surface = NfSurface,
    onSurface = NfTextPrimary,
    surfaceVariant = NfSurfaceElevated,
    onSurfaceVariant = NfTextSecondary,
    outline = NfDivider
)

@Composable
fun MyVTubeTheme(
    appLayout: AppLayout = AppLayout.YOUTUBE,
    content: @Composable () -> Unit
) {
    val colors = if (appLayout == AppLayout.NETFLIX) NetflixAppColors else YouTubeAppColors
    val colorScheme = if (appLayout == AppLayout.NETFLIX) NetflixColorScheme else YouTubeColorScheme

    CompositionLocalProvider(
        LocalAppLayout provides appLayout,
        LocalAppColors provides colors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

