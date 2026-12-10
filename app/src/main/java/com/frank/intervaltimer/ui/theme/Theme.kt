package com.frank.intervaltimer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Flat palette used across the app, chosen for the current light/dark mode. */
data class AppColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val work: Color,
    val rest: Color,
    val prep: Color,
    val done: Color,
    val onPhase: Color,
    val dark: Boolean,
)

val LocalAppColors = staticCompositionLocalOf<AppColors> {
    error("AppColors not provided")
}

@Composable
fun IntervalTimerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) {
        AppColors(
            BgDark, SurfaceDark, Surface2Dark, InkDark, MutedDark, LineDark,
            WorkDark, RestDark, PrepDark, DoneDark, OnPhase, true
        )
    } else {
        AppColors(
            BgLight, SurfaceLight, Surface2Light, InkLight, MutedLight, LineLight,
            WorkLight, RestLight, PrepLight, DoneLight, OnPhase, false
        )
    }
    val scheme = if (dark) {
        darkColorScheme(primary = colors.ink, background = colors.bg, surface = colors.surface)
    } else {
        lightColorScheme(primary = colors.ink, background = colors.bg, surface = colors.surface)
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
}
