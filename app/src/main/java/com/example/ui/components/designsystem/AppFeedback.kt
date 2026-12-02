package com.example.ui.components.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotMood
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.VocabloomMascotAvatar
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.theme.AppTheme

@Composable
fun AppTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String? = null,
    backContentDescription: String = "Back",
    trailingContent: @Composable (() -> Unit)? = null
) {
    ClayTopBar(
        title = title,
        onBack = onBack,
        modifier = modifier,
        backTestTag = backTestTag,
        backContentDescription = backContentDescription,
        trailingContent = trailingContent
    )
}

@Composable
fun AppProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    fillColor: Color = AppTheme.colors.primary,
    trackColor: Color = AppTheme.colors.surfaceSecondary
) {
    ClayProgressBar(
        progress = progress,
        modifier = modifier,
        height = height,
        fillColor = fillColor,
        trackColor = trackColor
    )
}

@Composable
fun AppCircularProgress(
    progress: Float,
    size: Dp = 44.dp,
    color: Color = AppTheme.colors.primary,
    trackColor: Color = AppTheme.colors.surfaceSecondary,
    modifier: Modifier = Modifier
) {
    CircularProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.size(size),
        color = color,
        trackColor = trackColor,
        strokeWidth = 4.dp
    )
}

@Composable
fun AppLoadingIndicator(
    label: String,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(color = c.primary)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AppEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
    illustrationContentDescription: String? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null
) {
    ClayEmptyState(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        illustrationRes = illustrationRes,
        illustrationContentDescription = illustrationContentDescription,
        primaryActionLabel = primaryActionLabel,
        onPrimaryAction = onPrimaryAction
    )
}

@Composable
fun AppErrorState(
    title: String,
    subtitle: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    AppElevatedCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = c.error.copy(alpha = 0.45f),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = c.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = c.error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center
            )
            AppButton(
                text = retryLabel,
                onClick = onRetry,
                variant = AppButtonVariant.PRIMARY,
                leadingIcon = {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = c.onPrimary)
                }
            )
        }
    }
}

@Composable
fun AppMascot(
    modifier: Modifier = Modifier,
    animationState: MascotAnimationState = MascotAnimationState.IDLE,
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    size: Dp = 140.dp,
    showStateBadge: Boolean = false
) {
    VocabloomAnimatedMascot(
        animationState = animationState,
        motionQuality = motionQuality,
        size = size,
        showStateBadge = showStateBadge,
        modifier = modifier
    )
}

@Composable
fun AppAvatarPreview(
    mood: MascotMood = MascotMood.HAPPY,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    VocabloomMascotAvatar(
        mood = mood,
        size = size,
        modifier = modifier
    )
}

@Composable
fun LessonResultCard(
    title: String,
    subtitle: String,
    xpEarned: Int,
    coinsEarned: Int,
    accuracyPercent: Int?,
    streakDays: Int,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    AppElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lesson_result_card"),
        borderColor = c.success.copy(alpha = 0.5f),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppMascot(
                animationState = MascotAnimationState.CELEBRATE,
                size = 112.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResultMetricTile(
                    label = "XP",
                    value = "+$xpEarned",
                    tint = c.primary,
                    bg = c.primaryContainer,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1f)
                )
                ResultMetricTile(
                    label = "Coins",
                    value = "+$coinsEarned",
                    tint = c.warning,
                    bg = c.warningContainer,
                    icon = Icons.Rounded.MonetizationOn,
                    modifier = Modifier.weight(1f)
                )
                if (accuracyPercent != null) {
                    ResultMetricTile(
                        label = "%",
                        value = "$accuracyPercent%",
                        tint = c.success,
                        bg = c.successContainer,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    ResultMetricTile(
                        label = "Streak",
                        value = "${streakDays}d",
                        tint = c.secondary,
                        bg = c.secondaryContainer,
                        icon = Icons.Rounded.LocalFireDepartment,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AppButton(
                text = primaryLabel,
                onClick = onPrimary,
                variant = AppButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("lesson_result_primary")
            )
            if (secondaryLabel != null && onSecondary != null) {
                AppButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    variant = AppButtonVariant.OUTLINE,
                    modifier = Modifier.fillMaxWidth().testTag("lesson_result_secondary")
                )
            }
        }
    }
}

@Composable
private fun ResultMetricTile(
    label: String,
    value: String,
    tint: Color,
    bg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
        }
    }
}
