package com.example.ui.components.clay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClayElevation
import com.example.ui.theme.ClayRadius
import com.example.ui.theme.ClayTheme

enum class ClayButtonStyle {
    PRIMARY,
    SECONDARY,
    SUCCESS,
    ERROR,
    NEUTRAL,
    OUTLINE
}

@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ClayButtonStyle = ClayButtonStyle.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null,
    cornerRadius: Dp = ClayRadius.button,
    minHeight: Dp = 54.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val baseBg = containerColorOverride ?: when (style) {
        ClayButtonStyle.PRIMARY -> c.primary
        ClayButtonStyle.SECONDARY -> c.secondary
        ClayButtonStyle.SUCCESS -> c.success
        ClayButtonStyle.ERROR -> c.error
        ClayButtonStyle.NEUTRAL -> c.surfaceSecondary
        ClayButtonStyle.OUTLINE -> c.surface
    }
    val pressedBg = when {
        containerColorOverride != null -> darkenColor(containerColorOverride, 0.14f)
        style == ClayButtonStyle.PRIMARY -> c.primaryPressed
        style == ClayButtonStyle.SECONDARY -> c.secondaryPressed
        style == ClayButtonStyle.SUCCESS -> c.successPressed
        style == ClayButtonStyle.ERROR -> c.errorPressed
        else -> c.surfaceLip
    }
    val fg = contentColorOverride ?: when (style) {
        ClayButtonStyle.PRIMARY -> c.onPrimary
        ClayButtonStyle.SECONDARY -> c.onSecondary
        ClayButtonStyle.SUCCESS -> c.onSuccess
        ClayButtonStyle.ERROR -> c.onError
        ClayButtonStyle.NEUTRAL, ClayButtonStyle.OUTLINE -> c.textPrimary
    }
    val lipBase = when {
        containerColorOverride != null -> darkenColor(containerColorOverride, 0.24f)
        style == ClayButtonStyle.PRIMARY -> c.primaryPressed
        style == ClayButtonStyle.SECONDARY -> c.secondaryPressed
        style == ClayButtonStyle.SUCCESS -> c.successPressed
        style == ClayButtonStyle.ERROR -> c.errorPressed
        else -> c.surfaceLip
    }

    val active = enabled && !isLoading
    val scale by animateFloatAsState(
        targetValue = if (active && isPressed) 0.975f else 1f,
        label = "clayBtnScale"
    )
    val lipDepth by animateDpAsState(
        targetValue = if (!active) 1.dp else if (isPressed) 0.dp else ClayElevation.lipMd,
        label = "clayBtnLip"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active && isPressed) pressedBg else baseBg,
        label = "clayBtnBg"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val gfx = ClayTheme.graphics
    val effectiveAlpha = if (enabled) 1f else 0.52f
    val shadowMod = if (gfx.enableHardwareShadows) {
        Modifier.shadow(
            elevation = if (active && !isPressed) ClayElevation.shadowSm else 1.dp,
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
                    colors = listOf(Color.White.copy(alpha = if (c.isDark) 0.14f else 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = 10.dp.toPx()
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
        propagateMinConstraints = true,
        modifier = modifier
            .alpha(effectiveAlpha)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(shadowMod)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick
            )
            .background(lipBase, shape)
            .padding(bottom = lipDepth)
    ) {
        Surface(
            modifier = Modifier.defaultMinSize(minHeight = minHeight),
            shape = shape,
            color = bgColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (style == ClayButtonStyle.OUTLINE) c.border else c.highlightBevel.copy(alpha = 0.28f)
            )
        ) {
            Row(
                modifier = Modifier
                    .then(bevelMod)
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.2.dp,
                        color = fg
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ClayIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = ClayTheme.colors.surfaceElevated,
    borderColor: Color = ClayTheme.colors.border,
    cornerRadius: Dp = 16.dp,
    size: Dp = 48.dp,
    content: @Composable () -> Unit
) {
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lip by animateDpAsState(if (enabled && isPressed) 0.dp else 3.dp, label = "iconBtnLip")
    val shape = RoundedCornerShape(cornerRadius)
    val shadowMod = if (gfx.enableHardwareShadows) {
        Modifier.shadow(
            elevation = if (enabled && !isPressed) 3.dp else 1.dp,
            shape = shape,
            ambientColor = c.ambientShadow,
            spotColor = c.ambientShadow
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(shadowMod)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .background(c.surfaceLip, shape)
            .padding(bottom = lip)
    ) {
        Surface(
            modifier = Modifier.size(size),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                content()
            }
        }
    }
}

@Composable
fun ClayActionTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = ClayTheme.colors.surfaceElevated,
    lipColor: Color = ClayTheme.colors.surfaceLip,
    borderColor: Color = ClayTheme.colors.border,
    cornerRadius: Dp = 18.dp,
    minHeight: Dp = 58.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lip by animateDpAsState(
        targetValue = if (enabled && isPressed) 0.dp else ClayElevation.lipMd,
        label = "actionTileLip"
    )
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.985f else 1f,
        label = "actionTileScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val shadowMod = if (gfx.enableHardwareShadows) {
        Modifier.shadow(
            elevation = if (enabled && !isPressed) 4.dp else 1.dp,
            shape = shape,
            ambientColor = c.ambientShadow,
            spotColor = c.ambientShadow
        )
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
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .background(lipColor, shape)
            .padding(bottom = lip)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.2.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun ClaySrsRatingButton(
    label: String,
    intervalHint: String,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lip by animateDpAsState(if (isPressed) 0.dp else 3.dp, label = "srsLip")
    val shape = RoundedCornerShape(16.dp)
    val lipColor = darkenColor(accentColor, if (c.isDark) 0.35f else 0.12f).copy(alpha = 0.55f)
    val shadowMod = if (gfx.enableHardwareShadows) {
        Modifier.shadow(3.dp, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .background(lipColor, shape)
            .padding(bottom = lip)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = intervalHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun darkenColor(color: Color, factor: Float): Color {
    val k = (1f - factor).coerceIn(0f, 1f)
    return Color(
        red = (color.red * k).coerceIn(0f, 1f),
        green = (color.green * k).coerceIn(0f, 1f),
        blue = (color.blue * k).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}
