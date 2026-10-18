package com.dantweet.loungeflightcontrol.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class AppColors(
    val surface1: Color,
    val surface3: Color,
    val success: Color,
    val warning: Color
)

private val DarkAppColors = AppColors(
    surface1 = Surface1Dark,
    surface3 = Surface3Dark,
    success = SuccessColor,
    warning = WarningColor
)

private val LightAppColors = AppColors(
    surface1 = Surface1Light,
    surface3 = Surface3Light,
    success = SuccessColor,
    warning = WarningColor
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = White,
    primaryContainer = accent.copy(alpha = 0.15f),
    onPrimaryContainer = accent,
    background = Background,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = Surface2Dark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorColor,
    onError = White,
    scrim = Color.Black
)

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = White,
    primaryContainer = accent.copy(alpha = 0.12f),
    onPrimaryContainer = accent,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = Surface2Light,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorColor,
    onError = White,
    scrim = Color.Black
)

@Composable
fun SalasVipTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = AccentPetroleumBlue,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkScheme(accentColor) else lightScheme(accentColor)
    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
