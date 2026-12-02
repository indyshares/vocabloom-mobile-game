package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.GraphicsProfile
import com.example.domain.model.GraphicsRuntimeConfig

@Immutable
data class ClayColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundSecondary: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val primaryPressed: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryPressed: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val accent: Color,
    val success: Color,
    val successPressed: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val error: Color,
    val errorPressed: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val surfaceLip: Color,
    val highlightBevel: Color,
    val ambientShadow: Color,
    val emblemGold: Color,
    val emblemBronze: Color,
    val emblemSilver: Color,
    val emblemSapphire: Color,
    val emblemMythic: Color
)

typealias AppColors = ClayColors

val LightClayColors = ClayColors(
    isDark = false,
    background = ClayLightBackground,
    backgroundSecondary = ClayLightBackgroundSecondary,
    surface = ClayLightSurface,
    surfaceSecondary = ClayLightSurfaceSecondary,
    surfaceElevated = ClayLightSurfaceElevated,
    primary = ClayLightPrimary,
    primaryPressed = ClayLightPrimaryPressed,
    onPrimary = Color.White,
    primaryContainer = ClayLightPrimaryContainer,
    onPrimaryContainer = ClayLightOnPrimaryContainer,
    secondary = ClayLightSecondary,
    secondaryPressed = ClayLightSecondaryPressed,
    onSecondary = Color.White,
    secondaryContainer = ClayLightSecondaryContainer,
    onSecondaryContainer = ClayLightOnSecondaryContainer,
    accent = ClayLightAccent,
    success = ClayLightSuccess,
    successPressed = ClayLightSuccessPressed,
    onSuccess = Color.White,
    successContainer = ClayLightSuccessContainer,
    onSuccessContainer = ClayLightOnSuccessContainer,
    warning = ClayLightWarning,
    onWarning = ClayLightTextPrimary,
    warningContainer = ClayLightWarningContainer,
    onWarningContainer = ClayLightOnWarningContainer,
    error = ClayLightError,
    errorPressed = ClayLightErrorPressed,
    onError = Color.White,
    errorContainer = ClayLightErrorContainer,
    onErrorContainer = ClayLightOnErrorContainer,
    textPrimary = ClayLightTextPrimary,
    textSecondary = ClayLightTextSecondary,
    border = ClayLightBorder,
    surfaceLip = ClayLightSurfaceLip,
    highlightBevel = ClayLightHighlightBevel,
    ambientShadow = ClayLightAmbientShadow,
    emblemGold = ClayLightAccent,
    emblemBronze = Color(0xFFC27438),
    emblemSilver = Color(0xFF94A3B8),
    emblemSapphire = Color(0xFF4A90E2),
    emblemMythic = Color(0xFFD96BF0)
)

val DarkClayColors = ClayColors(
    isDark = true,
    background = ClayDarkBackground,
    backgroundSecondary = ClayDarkBackgroundSecondary,
    surface = ClayDarkSurface,
    surfaceSecondary = ClayDarkSurfaceSecondary,
    surfaceElevated = ClayDarkSurfaceElevated,
    primary = ClayDarkPrimary,
    primaryPressed = ClayDarkPrimaryPressed,
    onPrimary = Color.White,
    primaryContainer = ClayDarkPrimaryContainer,
    onPrimaryContainer = ClayDarkOnPrimaryContainer,
    secondary = ClayDarkSecondary,
    secondaryPressed = ClayDarkSecondaryPressed,
    onSecondary = Color(0xFF291913),
    secondaryContainer = ClayDarkSecondaryContainer,
    onSecondaryContainer = ClayDarkOnSecondaryContainer,
    accent = ClayDarkAccent,
    success = ClayDarkSuccess,
    successPressed = ClayDarkSuccessPressed,
    onSuccess = Color(0xFF0E2C1E),
    successContainer = ClayDarkSuccessContainer,
    onSuccessContainer = ClayDarkOnSuccessContainer,
    warning = ClayDarkWarning,
    onWarning = Color(0xFF2B1F09),
    warningContainer = ClayDarkWarningContainer,
    onWarningContainer = ClayDarkOnWarningContainer,
    error = ClayDarkError,
    errorPressed = ClayDarkErrorPressed,
    onError = Color.White,
    errorContainer = ClayDarkErrorContainer,
    onErrorContainer = ClayDarkOnErrorContainer,
    textPrimary = ClayDarkTextPrimary,
    textSecondary = ClayDarkTextSecondary,
    border = ClayDarkBorder,
    surfaceLip = ClayDarkSurfaceLip,
    highlightBevel = ClayDarkHighlightBevel,
    ambientShadow = ClayDarkAmbientShadow,
    emblemGold = ClayDarkAccent,
    emblemBronze = Color(0xFFD4873E),
    emblemSilver = Color(0xFFE2E8F0),
    emblemSapphire = Color(0xFF60A5FA),
    emblemMythic = Color(0xFFE879F9)
)

val LocalClayColors = staticCompositionLocalOf { LightClayColors }
val LocalGraphicsRuntimeConfig = staticCompositionLocalOf {
    GraphicsRuntimeConfig.forProfile(GraphicsProfile.HIGH)
}

object ClayTheme {
    val colors: ClayColors
        @Composable
        get() = LocalClayColors.current

    val graphics: GraphicsRuntimeConfig
        @Composable
        get() = LocalGraphicsRuntimeConfig.current
}

object AppTheme {
    val colors: AppColors
        @Composable
        get() = LocalClayColors.current

    val graphics: GraphicsRuntimeConfig
        @Composable
        get() = LocalGraphicsRuntimeConfig.current
}

object ClaySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

typealias AppSpacing = ClaySpacing

object ClayRadius {
    val chip = 14.dp
    val button = 18.dp
    val card = 22.dp
    val heroCard = 26.dp
    val dialog = 28.dp
}

typealias AppRadius = ClayRadius

object ClayElevation {
    val lipSm = 3.dp
    val lipMd = 4.dp
    val lipLg = 6.dp
    val shadowSm = 4.dp
    val shadowMd = 8.dp
    val shadowLg = 14.dp
}

object ClayMotion {
    fun pressSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
