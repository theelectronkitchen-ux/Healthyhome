package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorMixLightHigh = androidx.compose.ui.graphics.Color(0xFFDCE7F4)

private val LightColorScheme = lightColorScheme(
    primary = BrandRoyalBlue,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandPrimaryContainerLight,
    onPrimaryContainer = BrandOnPrimaryContainerLight,
    secondary = BrandMagentaPink,
    onSecondary = BrandOnSecondary,
    secondaryContainer = BrandSecondaryContainerLight,
    onSecondaryContainer = BrandOnSecondaryContainerLight,
    tertiary = BrandTertiaryLight,
    onTertiary = BrandOnTertiary,
    tertiaryContainer = BrandTertiaryContainerLight,
    onTertiaryContainer = BrandOnTertiaryContainerLight,
    background = BrandLightBackground,
    onBackground = BrandLightTextPrimary,
    surface = BrandLightSurface,
    onSurface = BrandLightTextPrimary,
    surfaceVariant = BrandLightSurfaceVariant,
    onSurfaceVariant = BrandLightTextSecondary,
    surfaceContainerLowest = BrandLightSurface,
    surfaceContainerLow = BrandLightSurface,
    surfaceContainer = BrandLightSurfaceContainer,
    surfaceContainerHigh = BrandLightSurfaceVariant,
    surfaceContainerHighest = ColorMixLightHigh,
    outline = BrandLightOutline,
    outlineVariant = BrandLightOutlineVariant,
    error = BrandLogoRed,
    onError = BrandOnError,
    errorContainer = BrandErrorContainerLight,
    onErrorContainer = BrandOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandRoyalBlueDark,
    onPrimary = BrandOnPrimaryDark,
    primaryContainer = BrandPrimaryContainerDark,
    onPrimaryContainer = BrandOnPrimaryContainerDark,
    secondary = BrandMagentaPinkDark,
    onSecondary = BrandOnSecondaryDark,
    secondaryContainer = BrandSecondaryContainerDark,
    onSecondaryContainer = BrandOnSecondaryContainerDark,
    tertiary = BrandTertiaryDark,
    onTertiary = BrandOnTertiaryDark,
    tertiaryContainer = BrandTertiaryContainerDark,
    onTertiaryContainer = BrandOnTertiaryContainerDark,
    background = BrandDarkBackground,
    onBackground = BrandDarkTextPrimary,
    surface = BrandDarkSurface,
    onSurface = BrandDarkTextPrimary,
    surfaceVariant = BrandDarkSurfaceVariant,
    onSurfaceVariant = BrandDarkTextSecondary,
    surfaceContainerLowest = BrandDarkBackground,
    surfaceContainerLow = BrandDarkSurface,
    surfaceContainer = BrandDarkSurfaceContainer,
    surfaceContainerHigh = BrandDarkSurfaceVariant,
    surfaceContainerHighest = BrandDarkBorder,
    outline = BrandDarkOutline,
    outlineVariant = BrandDarkBorder,
    error = BrandLogoRedDark,
    onError = BrandOnErrorDark,
    errorContainer = BrandErrorContainerDark,
    onErrorContainer = BrandOnErrorContainerDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class ThemeController(
    val currentMode: ThemeMode,
    val onSelectMode: (ThemeMode) -> Unit
)

val LocalBrandColors = staticCompositionLocalOf { LightExtendedColors }
val LocalThemeController = staticCompositionLocalOf { ThemeController(ThemeMode.SYSTEM) {} }

object HealthyHomeThemeTokens {
    val colors: HealthyHomeExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBrandColors.current
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun HealthyHomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean = ThemeMode.resolveDarkTheme(themeMode, isSystemInDarkTheme()),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalBrandColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
