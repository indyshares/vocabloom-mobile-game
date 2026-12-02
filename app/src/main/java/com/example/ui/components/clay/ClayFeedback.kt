package com.example.ui.components.clay

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.ConfigureMenuIconButton
import com.example.ui.theme.ClayTheme

@Composable
fun ClayProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    fillColor: Color = ClayTheme.colors.primary,
    trackColor: Color = ClayTheme.colors.surfaceSecondary
) {
    val c = ClayTheme.colors
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "clayProgress"
    )
    val shape = RoundedCornerShape(50)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = shape,
        color = trackColor,
        border = BorderStroke(if (c.isDark) 1.dp else 1.2.dp, c.border)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            if (animated > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    fillColor.copy(alpha = 0.92f),
                                    fillColor,
                                    darkenColor(fillColor, 0.14f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun ClayStatPill(
    text: String,
    accentColor: Color,
    containerColor: Color = ClayTheme.colors.surface,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier.shadow(2.dp, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow),
        shape = shape,
        color = containerColor,
        border = BorderStroke(
            if (c.isDark) 1.dp else 1.25.dp,
            accentColor.copy(alpha = if (c.isDark) 0.35f else 0.55f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) icon()
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun ClayTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String? = null,
    backContentDescription: String = "Back",
    trailingContent: @Composable (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClayIconButton(
            onClick = onBack,
            size = 46.dp,
            modifier = if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = backContentDescription,
                tint = c.textPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
fun ClayGameHeader(
    centerLabel: String,
    xpEarned: Int,
    onClose: () -> Unit,
    hasActiveConfig: Boolean,
    onOpenConfig: () -> Unit,
    configTestTag: String,
    modifier: Modifier = Modifier,
    closeTestTag: String? = null,
    closeContentDescription: String = "Close",
    extraBadge: @Composable (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ClayIconButton(
            onClick = onClose,
            size = 44.dp,
            modifier = if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = closeContentDescription,
                tint = c.textPrimary
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        ) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (extraBadge != null) {
                extraBadge()
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = c.primaryContainer,
                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "+$xpEarned XP",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.onPrimaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
            ConfigureMenuIconButton(
                hasActiveConfig = hasActiveConfig,
                onClick = onOpenConfig,
                testTag = configTestTag
            )
        }
    }
}

@Composable
fun ClayEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
    illustrationContentDescription: String? = null,
    iconBadge: @Composable (() -> Unit)? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    ClayElevatedCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (illustrationRes != null) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = c.surfaceSecondary,
                    border = BorderStroke(1.5.dp, c.border),
                    modifier = Modifier.size(168.dp)
                ) {
                    Image(
                        painter = painterResource(id = illustrationRes),
                        contentDescription = illustrationContentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (iconBadge != null) {
                Surface(
                    shape = CircleShape,
                    color = c.secondaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        iconBadge()
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = c.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center
            )

            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                ClayButton(
                    text = primaryActionLabel,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                ClayButton(
                    text = secondaryActionLabel,
                    onClick = onSecondaryAction,
                    style = ClayButtonStyle.OUTLINE,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
