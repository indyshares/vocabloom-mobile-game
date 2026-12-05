package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CourseTrackSummary
import com.example.domain.model.LearningJourneyRealm
import com.example.domain.model.MascotMood
import com.example.domain.model.ProgressEvent
import com.example.ui.components.VocabloomMascotAvatar
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import java.time.LocalDate

@Composable
internal fun GameModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color,
    iconTint: Color,
    badgeCount: Int = 0,
    badgeContentColor: Color = ClayTheme.colors.onPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    ClayCard(
        onClick = onClick,
        containerColor = c.surface,
        borderColor = accentColor.copy(alpha = 0.35f),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(15.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = containerTint,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (badgeCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = badgeContentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LearningJourneyCard(
    realm: LearningJourneyRealm,
    isThai: Boolean,
    onClick: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val statusColor = when {
        realm.isMastered -> c.warning
        realm.isUnlocked -> c.success
        else -> c.textSecondary
    }
    val statusBg = when {
        realm.isMastered -> c.warningContainer
        realm.isUnlocked -> c.successContainer
        else -> c.surfaceSecondary
    }
    val statusFg = when {
        realm.isMastered -> c.onWarningContainer
        realm.isUnlocked -> c.onSuccessContainer
        else -> c.textSecondary
    }

    ClayCard(
        onClick = onClick,
        enabled = realm.isUnlocked,
        containerColor = c.surface,
        borderColor = if (realm.isUnlocked) statusColor.copy(alpha = 0.45f) else c.border,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .width(174.dp)
            .alpha(if (realm.isUnlocked) 1f else 0.72f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg
                ) {
                    Text(
                        text = realm.cefrLevel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = when {
                        realm.isMastered -> Icons.Rounded.Star
                        realm.isUnlocked -> Icons.Rounded.Explore
                        else -> Icons.Rounded.Lock
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = if (isThai) realm.nameTh else realm.nameEn,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ClayProgressBar(
                progress = realm.progressFraction,
                height = 8.dp,
                fillColor = statusColor,
                trackColor = c.surfaceSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${realm.learnedWords}/${realm.totalWords}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
                Text(
                    text = when {
                        realm.isMastered -> s.get("home_journey_mastered")
                        realm.isUnlocked -> s.get("home_journey_unlocked")
                        else -> s.get("home_journey_locked")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = statusFg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun StreakDayTile(dayNumber: String, active: Boolean) {
    val c = ClayTheme.colors
    Surface(
        shape = CircleShape,
        color = if (active) c.primary else c.surfaceSecondary,
        border = BorderStroke(1.dp, if (active) c.primaryPressed else c.border),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = dayNumber,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) c.onPrimary else c.textSecondary
            )
        }
    }
}

@Composable
internal fun XpHistoryClayDialog(
    events: List<ProgressEvent>,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.get("home_xp_history_title"),
        icon = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = c.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_close"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 46.dp
            )
        }
    ) {
        if (events.isEmpty()) {
            Text(s.get("home_xp_history_empty"), color = c.textSecondary)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                events.take(10).forEach { ev ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ev.eventType.name.replace('_', ' '),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "+${ev.xpDelta} XP",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StreakCalendarClayDialog(
    activeDates: Set<String>,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val today = LocalDate.now()
    val last14Days = (13 downTo 0).map { today.minusDays(it.toLong()) }
    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.get("home_streak_calendar_title"),
        icon = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_close"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 46.dp
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                last14Days.take(7).forEach { date ->
                    StreakDayTile(dayNumber = date.dayOfMonth.toString(), active = date.toString() in activeDates)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                last14Days.drop(7).forEach { date ->
                    StreakDayTile(dayNumber = date.dayOfMonth.toString(), active = date.toString() in activeDates)
                }
            }
        }
    }
}

@Composable
internal fun DailyRewardClaimedClayDialog(
    xp: Int,
    coins: Int,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.get("home_reward_claimed_title"),
        icon = {
            Surface(
                shape = CircleShape,
                color = c.warningContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = c.onWarningContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_ok"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 48.dp
            )
        }
    ) {
        Text(
            text = s.format("home_reward_claimed_sub", "xp" to xp, "coins" to coins),
            style = MaterialTheme.typography.bodyLarge,
            color = c.textSecondary
        )
    }
}

@Composable
internal fun LevelUpClayDialog(
    level: Int,
    levelTitle: String,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.format("home_level_up_title", "level" to level),
        icon = {
            VocabloomMascotAvatar(mood = MascotMood.CELEBRATING, size = 58.dp)
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_ok"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 48.dp
            )
        }
    ) {
        Text(
            text = s.format("home_level_up_sub", "title" to levelTitle),
            style = MaterialTheme.typography.bodyLarge,
            color = c.textSecondary
        )
    }
}

@Composable
internal fun CourseTrackSwitcherDialog(
    summaries: List<CourseTrackSummary>,
    activeTrackId: String,
    isThai: Boolean,
    onSelectTrack: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.get("course_switcher_title"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_close"),
                onClick = onDismiss,
                style = ClayButtonStyle.OUTLINE,
                minHeight = 48.dp,
                modifier = Modifier.testTag("course_switcher_close_button")
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("course_switcher_dialog"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = s.get("course_switcher_sub"),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                summaries.forEach { summary ->
                    val isSelected = summary.track.id == activeTrackId
                    val title = if (isThai) summary.track.titleTh else summary.track.titleEn
                    val subtitle = if (isThai) summary.track.subtitleTh else summary.track.subtitleEn
                    val shape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = shape,
                        color = if (isSelected) c.primaryContainer else c.surfaceSecondary,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) c.primary else c.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(shape)
                            .clickable {
                                onSelectTrack(summary.track.id)
                                onDismiss()
                            }
                            .testTag("course_track_item_${summary.track.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) c.primary else c.secondaryContainer,
                                border = BorderStroke(1.dp, c.border)
                            ) {
                                Text(
                                    text = summary.track.badgeSymbol,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isSelected) c.onPrimary else c.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) c.onPrimaryContainer else c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.format("course_track_words_count", "count" to summary.totalWords),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.primary
                                    )
                                    Text(
                                        text = s.format(
                                            "course_track_progress",
                                            "done" to summary.completedNodes,
                                            "total" to summary.totalNodes,
                                            "stars" to summary.starsEarned
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = s.get("course_track_active_badge"),
                                    tint = c.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
