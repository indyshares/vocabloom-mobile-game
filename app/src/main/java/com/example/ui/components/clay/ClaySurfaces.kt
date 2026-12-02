package com.example.ui.components.clay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClayElevation
import com.example.ui.theme.ClayRadius
import com.example.ui.theme.ClayTheme

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = ClayTheme.colors.surface,
    lipColor: Color = ClayTheme.colors.surfaceLip,
    borderColor: Color = ClayTheme.colors.border,
    cornerRadius: Dp = ClayRadius.card,
    lipHeight: Dp = ClayElevation.lipSm,
    shadowElevation: Dp = ClayElevation.shadowSm,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && enabled && isPressed) 0.985f else 1f,
        label = "clayCardScale"
    )
    val currentLip by animateDpAsState(
        targetValue = if (onClick != null && enabled && isPressed) 1.dp else lipHeight,
        label = "clayCardLip"
    )
    val animatedBg by animateColorAsState(targetValue = containerColor, label = "clayCardBg")
    val animatedBorder by animateColorAsState(targetValue = borderColor, label = "clayCardBorder")

    val shadowMod = if (gfx.enableHardwareShadows && shadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = c.ambientShadow,
            spotColor = c.ambientShadow
        )
    } else {
        Modifier
    }
    val bevelMod = if (gfx.enableHighlightBevelGradient) {
        Modifier.drawWithContent {
            drawContent()
            val px = cornerRadius.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(c.highlightBevel, Color.Transparent),
                    startY = 0f,
                    endY = 8.dp.toPx()
                ),
                cornerRadius = CornerRadius(px, px),
                topLeft = Offset.Zero,
                size = size
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(shadowMod)
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .background(lipColor, shape)
            .padding(bottom = currentLip)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = animatedBg,
            border = BorderStroke(if (c.isDark) 1.dp else 1.25.dp, animatedBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(bevelMod)
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun ClayElevatedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = ClayTheme.colors.surfaceElevated,
    lipColor: Color = ClayTheme.colors.surfaceLip,
    borderColor: Color = ClayTheme.colors.border,
    cornerRadius: Dp = ClayRadius.heroCard,
    lipHeight: Dp = ClayElevation.lipMd,
    shadowElevation: Dp = ClayElevation.shadowMd,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    ClayCard(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        containerColor = containerColor,
        lipColor = lipColor,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        lipHeight = lipHeight,
        shadowElevation = shadowElevation,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun ClayStageCard(
    modifier: Modifier = Modifier,
    accentColor: Color = ClayTheme.colors.primary,
    containerColor: Color = ClayTheme.colors.surfaceElevated,
    borderColor: Color = ClayTheme.colors.border,
    cornerRadius: Dp = ClayRadius.dialog,
    lipHeight: Dp = ClayElevation.lipLg,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ClayTheme.colors
    val lip = Color(
        red = (containerColor.red * 0.80f + accentColor.red * 0.20f).coerceIn(0f, 1f),
        green = (containerColor.green * 0.80f + accentColor.green * 0.20f).coerceIn(0f, 1f),
        blue = (containerColor.blue * 0.80f + accentColor.blue * 0.20f).coerceIn(0f, 1f),
        alpha = 1f
    )
    ClayCard(
        modifier = modifier,
        containerColor = containerColor,
        lipColor = if (c.isDark) c.surfaceLip else lip,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        lipHeight = lipHeight,
        shadowElevation = ClayElevation.shadowLg,
        contentPadding = contentPadding,
        content = content
    )
}
