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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.GraphicsProfile
import com.example.domain.model.GraphicsRuntimeConfig
import com.example.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = ClayLightPrimary,
    onPrimary = LightClayColors.onPrimary,
    primaryContainer = ClayLightPrimaryContainer,
    onPrimaryContainer = ClayLightOnPrimaryContainer,
    secondary = ClayLightSuccess,
    onSecondary = LightClayColors.onSuccess,
    secondaryContainer = ClayLightSuccessContainer,
    onSecondaryContainer = ClayLightOnSuccessContainer,
    tertiary = ClayLightSecondary,
    onTertiary = LightClayColors.onSecondary,
    tertiaryContainer = ClayLightSecondaryContainer,
    onTertiaryContainer = ClayLightOnSecondaryContainer,
    background = ClayLightBackground,
    onBackground = ClayLightTextPrimary,
    surface = ClayLightSurface,
    onSurface = ClayLightTextPrimary,
    surfaceVariant = ClayLightSurfaceSecondary,
    onSurfaceVariant = ClayLightTextSecondary,
    surfaceContainerLowest = ClayLightSurface,
    surfaceContainerLow = ClayLightBackgroundSecondary,
    surfaceContainer = ClayLightSurfaceSecondary,
    surfaceContainerHigh = ClayLightSurfaceElevated,
    surfaceContainerHighest = ClayLightSurfaceElevated,
    outline = ClayLightBorder,
    outlineVariant = ClayLightSurfaceLip,
    error = ClayLightError,
    onError = LightClayColors.onError,
    errorContainer = ClayLightErrorContainer,
    onErrorContainer = ClayLightOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = ClayDarkPrimary,
    onPrimary = DarkClayColors.onPrimary,
    primaryContainer = ClayDarkPrimaryContainer,
    onPrimaryContainer = ClayDarkOnPrimaryContainer,
    secondary = ClayDarkSuccess,
    onSecondary = DarkClayColors.onSuccess,
    secondaryContainer = ClayDarkSuccessContainer,
    onSecondaryContainer = ClayDarkOnSuccessContainer,
    tertiary = ClayDarkSecondary,
    onTertiary = DarkClayColors.onSecondary,
    tertiaryContainer = ClayDarkSecondaryContainer,
    onTertiaryContainer = ClayDarkOnSecondaryContainer,
    background = ClayDarkBackground,
    onBackground = ClayDarkTextPrimary,
    surface = ClayDarkSurface,
    onSurface = ClayDarkTextPrimary,
    surfaceVariant = ClayDarkSurfaceSecondary,
    onSurfaceVariant = ClayDarkTextSecondary,
    surfaceContainerLowest = ClayDarkBackground,
    surfaceContainerLow = ClayDarkBackgroundSecondary,
    surfaceContainer = ClayDarkSurfaceSecondary,
    surfaceContainerHigh = ClayDarkSurfaceElevated,
    surfaceContainerHighest = ClayDarkSurfaceElevated,
    outline = ClayDarkBorder,
    outlineVariant = ClayDarkSurfaceLip,
    error = ClayDarkError,
    onError = DarkClayColors.onError,
    errorContainer = ClayDarkErrorContainer,
    onErrorContainer = ClayDarkOnErrorContainer
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EnglishFlashcardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    graphicsConfig: GraphicsRuntimeConfig = GraphicsRuntimeConfig.forProfile(GraphicsProfile.HIGH),
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val clayColors = if (darkTheme) DarkClayColors else LightClayColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalClayColors provides clayColors,
        LocalGraphicsRuntimeConfig provides graphicsConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
