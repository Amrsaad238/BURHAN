package com.burhan.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.burhan.app.util.findActivity

enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** Colors that Material's scheme does not cover. */
@Immutable
data class BurhanColors(
    val success: Color,
    val cardBorder: Color,
    val gradientTop: Color,
    val gradientBottom: Color,
)

private val LocalBurhanColors = staticCompositionLocalOf<BurhanColors> {
    error("BurhanTheme is missing")
}

private val DarkScheme = darkColorScheme(
    primary = BurhanPalette.Gold,
    onPrimary = Color(0xFF1A1405),
    primaryContainer = BurhanPalette.NavySurfaceHigh,
    onPrimaryContainer = BurhanPalette.GoldLight,
    secondary = BurhanPalette.NightBlue,
    onSecondary = Color.White,
    background = BurhanPalette.NavyDeep,
    onBackground = BurhanPalette.IvoryText,
    surface = BurhanPalette.NavySurface,
    onSurface = BurhanPalette.IvoryText,
    surfaceVariant = BurhanPalette.NavySurfaceHigh,
    onSurfaceVariant = BurhanPalette.IvoryMuted,
    outline = Color(0x99E3B04B),
    error = BurhanPalette.ErrorOnDark,
    onError = Color(0xFF3B0A06),
)

private val LightScheme = lightColorScheme(
    primary = BurhanPalette.CalmGreen,
    onPrimary = Color.White,
    primaryContainer = BurhanPalette.CalmGreenSoft,
    onPrimaryContainer = Color(0xFF123626),
    secondary = BurhanPalette.GoldDeep,
    onSecondary = Color.White,
    background = BurhanPalette.Ivory,
    onBackground = BurhanPalette.InkText,
    surface = BurhanPalette.White,
    onSurface = BurhanPalette.InkText,
    surfaceVariant = Color(0xFFF1ECDB),
    onSurfaceVariant = BurhanPalette.InkMuted,
    outline = BurhanPalette.GoldDeep,
    error = BurhanPalette.ErrorOnLight,
    onError = Color.White,
)

private val DarkExtras = BurhanColors(
    success = BurhanPalette.SuccessOnDark,
    cardBorder = Color(0x55E3B04B),
    gradientTop = Color(0xFF0E1A47),
    gradientBottom = BurhanPalette.NavyDeep,
)

private val LightExtras = BurhanColors(
    success = BurhanPalette.SuccessOnLight,
    cardBorder = Color(0x66B8892E),
    gradientTop = Color(0xFFFFFDF6),
    gradientBottom = BurhanPalette.Ivory,
)

@Composable
fun BurhanTheme(themeMode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity: Activity? = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    // The app is Arabic-only in v1: always right-to-left, whatever the phone language is.
    CompositionLocalProvider(
        LocalBurhanColors provides (if (dark) DarkExtras else LightExtras),
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = BurhanTypography,
            shapes = BurhanShapes,
            content = content,
        )
    }
}

object BurhanTheme {
    val colors: BurhanColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBurhanColors.current
}
