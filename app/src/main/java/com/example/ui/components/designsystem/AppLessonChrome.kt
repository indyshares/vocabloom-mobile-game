package com.example.ui.components.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.MonthlyBadge
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppTheme

/**
 * Shared Duolingo-inspired lesson header:
 * [X Close]  [==== Progress Bar ====]  [Combo Pill?]  [XP Pill]  [Filter/Config Gear]
 */
@Composable
fun AppLessonTopBar(
    progress: Float,
    xpEarned: Int,
    onClose: () -> Unit,
    onOpenConfig: () -> Unit,
    closeContentDescription: String,
    configTestTag: String,
    modifier: Modifier = Modifier,
    progressColor: Color = AppTheme.colors.success,
    hasActiveConfig: Boolean = false,
    comboCount: Int = 0,
    trailingLabel: String? = null,
    configContentDescription: String = "Configure"
) {
    val c = AppTheme.colors
    val comboScale by animateFloatAsState(
        targetValue = if (comboCount >= 2) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "lessonComboScale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppIconButton(
                onClick = onClose,
                containerColor = c.surface,
                borderColor = c.border,
                size = 48.dp,
                cornerRadius = 50.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = closeContentDescription,
                    tint = c.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AppProgressBar(
                progress = progress.coerceIn(0f, 1f),
                height = 14.dp,
                fillColor = progressColor,
                trackColor = c.surfaceSecondary,
                modifier = Modifier.weight(1f)
            )

            if (comboCount >= 2) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.warningContainer,
                    border = BorderStroke(1.dp, c.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.graphicsLayer {
                        scaleX = comboScale
                        scaleY = comboScale
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${comboCount}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = c.onWarningContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = c.primaryContainer,
                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = c.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "+$xpEarned XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box {
                AppIconButton(
                    onClick = onOpenConfig,
                    containerColor = if (hasActiveConfig) c.secondaryContainer else c.surface,
                    borderColor = if (hasActiveConfig) c.secondary else c.border,
                    size = 48.dp,
                    cornerRadius = 50.dp,
                    modifier = Modifier.testTag(configTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = configContentDescription,
                        tint = if (hasActiveConfig) c.onSecondaryContainer else c.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (hasActiveConfig) {
                    Surface(
                        shape = CircleShape,
                        color = c.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(9.dp)
                    ) {}
                }
            }
        }

        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 56.dp)
            )
        }
    }
}

/**
 * Slide-up Green / Coral bottom feedback banner inspired by modern playful language quizzes.
 */
@Composable
fun AppLessonFeedbackBanner(
    visible: Boolean,
    isCorrect: Boolean,
    title: String,
    explanation: String,
    continueLabel: String,
    onContinue: () -> Unit,
    continueTestTag: String,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    val containerColor = if (isCorrect) c.successContainer else c.errorContainer
    val accentColor = if (isCorrect) c.success else c.error
    val titleColor = if (isCorrect) c.onSuccessContainer else c.onErrorContainer
    val buttonVariant = if (isCorrect) AppButtonVariant.SUCCESS else AppButtonVariant.ERROR

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = containerColor,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lesson_feedback_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (explanation.isNotBlank()) {
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary
                    )
                }
                AppButton(
                    text = continueLabel,
                    onClick = onContinue,
                    variant = buttonVariant,
                    minHeight = 52.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(continueTestTag)
                )
            }
        }
    }
}

@Composable
fun MonthlyBadgeCard(
    badge: MonthlyBadge,
    isThai: Boolean,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    val s = appStrings()
    val themeColor = Color(badge.themeColorHex)
    val shortMonth = if (isThai) {
        listOf("ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค.")
            .getOrElse(badge.month - 1) { "${badge.month}" }
    } else {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            .getOrElse(badge.month - 1) { "${badge.month}" }
    }

    AppCard(
        containerColor = if (badge.isUnlocked) c.surfaceElevated else c.surfaceSecondary.copy(alpha = 0.72f),
        borderColor = if (badge.isUnlocked) themeColor.copy(alpha = 0.65f) else c.border,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
            .alpha(if (badge.isUnlocked) 1f else 0.78f)
            .testTag("monthly_badge_${badge.badgeId}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(52.dp)) {
                    val w = size.width
                    val h = size.height
                    val shield = Path().apply {
                        moveTo(w * 0.5f, h * 0.06f)
                        lineTo(w * 0.90f, h * 0.22f)
                        lineTo(w * 0.84f, h * 0.68f)
                        quadraticTo(w * 0.5f, h * 0.96f, w * 0.5f, h * 0.96f)
                        quadraticTo(w * 0.5f, h * 0.96f, w * 0.16f, h * 0.68f)
                        lineTo(w * 0.10f, h * 0.22f)
                        close()
                    }
                    val fill = if (badge.isUnlocked) themeColor else c.surfaceSecondary
                    val rim = if (badge.isUnlocked) themeColor.copy(alpha = 0.45f) else c.border
                    drawPath(path = shield, color = fill, style = Fill)
                    drawPath(path = shield, color = rim, style = Stroke(width = 3.dp.toPx()))
                    drawCircle(
                        color = Color.White.copy(alpha = if (badge.isUnlocked) 0.24f else 0.08f),
                        radius = w * 0.18f,
                        center = Offset(w * 0.5f, h * 0.44f)
                    )
                }
                Icon(
                    imageVector = if (badge.isUnlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                    contentDescription = if (badge.isUnlocked) badge.titleEn else "Locked",
                    tint = if (badge.isUnlocked) Color.White else c.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = shortMonth,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (badge.isUnlocked) themeColor else c.textPrimary,
                maxLines = 1
            )
            Text(
                text = if (isThai) badge.titleTh else badge.titleEn,
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            val xpFrac = if (badge.xpTarget > 0) {
                (badge.xpProgress.toFloat() / badge.xpTarget.toFloat()).coerceIn(0f, 1f)
            } else 0f
            AppProgressBar(
                progress = if (badge.isUnlocked) 1f else xpFrac,
                height = 6.dp,
                fillColor = if (badge.isUnlocked) themeColor else c.primary,
                trackColor = c.surface,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (badge.isUnlocked) {
                    s.get("progress_monthly_badge_unlocked")
                } else {
                    s.format("progress_monthly_badge_target", "xp" to badge.xpProgress, "target" to badge.xpTarget)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (badge.isUnlocked) themeColor else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
