package com.gramayatri.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = SurfaceWhite,
    primaryContainer = AccentGreen,
    onPrimaryContainer = SurfaceWhite,
    secondary = AmberStale,
    onSecondary = SurfaceWhite,
    tertiary = AccentGreen,
    error = RedError,
    background = BackgroundGrey,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SuccessLightGreen,
    onSurfaceVariant = TextSecondary,
    outline = Divider
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryGreenDarkTheme,
    onPrimary = PrimaryGreenDark,
    primaryContainer = AccentGreen,
    onPrimaryContainer = SurfaceWhite,
    background = BackgroundDark,
    surface = SurfaceDark,
    onBackground = SurfaceWhite,
    onSurface = SurfaceWhite
)

/**
 * Grama-Yatri Material3 Theme
 * Applied to entire app via MainActivity.
 */
@Composable
fun GramaYatriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = PrimaryGreen.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GramaYatriTypography,
        content = content
    )
}
