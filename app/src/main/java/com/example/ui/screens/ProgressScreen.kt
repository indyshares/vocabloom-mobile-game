package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AchievementCategory
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyActivity
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.ui.components.AchievementEmblem
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.XpProgressBar
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.components.designsystem.MonthlyBadgeCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.ProgressViewModel
import java.time.LocalDate

private enum class AchievementStatusFilter {
    ALL,
    UNLOCKED,
    LOCKED
}

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    language: AppLanguage = AppLanguage.THAI,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile
    val stats = state.stats
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = language == AppLanguage.THAI

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var statusFilter by remember { mutableStateOf(AchievementStatusFilter.ALL) }

    val unlockedCount = remember(state.achievements) { state.achievements.count { it.isUnlocked } }
    val monthlyBadgeRows = remember(stats?.monthlyBadges) {
        stats?.monthlyBadges.orEmpty().chunked(3)
    }
    val filteredAchievements = remember(state.achievements, searchQuery, selectedCategory, statusFilter, isThai) {
        val query = searchQuery.trim()
        state.achievements.filter { ach ->
            val catOk = selectedCategory == null || ach.category == selectedCategory
            val statusOk = when (statusFilter) {
                AchievementStatusFilter.ALL -> true
                AchievementStatusFilter.UNLOCKED -> ach.isUnlocked
                AchievementStatusFilter.LOCKED -> !ach.isUnlocked
            }
            val queryOk = query.isEmpty() ||
                ach.title.contains(query, ignoreCase = true) ||
                ach.titleTh.contains(query, ignoreCase = true) ||
                ach.description.contains(query, ignoreCase = true) ||
                ach.descriptionTh.contains(query, ignoreCase = true)
            catOk && statusOk && queryOk
        }.sortedByDescending { it.isUnlocked }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .testTag("progress_lazy_list"),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.get("progress_title"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.textPrimary
                    )
                    Text(
                        text = s.get("progress_private_note"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }

            // 1. Streak Hero Showcase Card with Chicken Mascot
            item(key = "streak_hero_card") {
                ClayElevatedCard(
                    borderColor = c.primary.copy(alpha = 0.50f),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            c.primaryContainer.copy(alpha = 0.55f),
                                            c.warningContainer.copy(alpha = 0.45f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            VocabloomAnimatedMascot(
                                animationState = if ((profile?.currentStreak ?: 0) > 0) {
                                    MascotAnimationState.CELEBRATE
                                } else {
                                    MascotAnimationState.IDLE
                                },
                                size = 92.dp,
                                showStateBadge = false,
                                stageMode = MascotStageMode.FULL_BODY_STAGE
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "${profile?.currentStreak ?: 0}",
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.primary
                                    )
                                }
                                Text(
                                    text = s.get("progress_streak_hero_title"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary
                                )
                                Text(
                                    text = "${s.get("profile_stat_best_streak")}: ${profile?.longestStreak ?: 0}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textSecondary
                                )
                            }
                        }

                        XpProgressBar(
                            level = state.levelInfo.level,
                            title = state.levelInfo.title,
                            currentLevelXp = state.levelInfo.currentLevelXp,
                            nextLevelXp = state.levelInfo.nextLevelRequiredXp,
                            progressFraction = state.levelInfo.progressFraction
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatMiniTile(
                                label = s.get("progress_streak"),
                                value = "${profile?.currentStreak ?: 0}d",
                                accentColor = c.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniTile(
                                label = s.get("progress_learned"),
                                value = "${stats?.learnedWordsCount ?: 0}/${stats?.totalWordsInstalled ?: 0}",
                                accentColor = c.success,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniTile(
                                label = s.get("progress_quiz_acc"),
                                value = "${stats?.quizAccuracyPercent ?: 0}%",
                                accentColor = c.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. 12 Monthly Challenge Badges Grid (Jan–Dec)
            if (monthlyBadgeRows.isNotEmpty()) {
                item(key = "monthly_badges_header") {
                    Column(
                        modifier = Modifier.testTag("progress_monthly_badges_section"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = s.get("progress_monthly_badges_title"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = s.get("progress_monthly_badges_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
                items(monthlyBadgeRows, key = { row -> "m_row_${row.first().badgeId}" }) { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            MonthlyBadgeCard(
                                badge = badge,
                                isThai = isThai,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((3 - rowBadges.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3. 7-Day XP Activity Chart + 14-Day Streak Calendar
            if (stats != null && stats.recentSevenDays.isNotEmpty()) {
                item(key = "weekly_chart") {
                    ClayCard(
                        containerColor = c.surface,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = s.get("progress_last_7_days"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary
                            )
                            WeeklyXpBarChart(
                                days = stats.recentSevenDays,
                                barColor = c.primary,
                                trackColor = c.surfaceSecondary,
                                labelColor = c.textSecondary
                            )

                            val today = LocalDate.now()
                            val last14Days = (13 downTo 0).map { today.minusDays(it.toLong()) }
                            Text(
                                text = s.get("home_streak_calendar_title"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                last14Days.forEach { d ->
                                    val active = d.toString() in stats.activeDates
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) c.primary else c.surfaceSecondary,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) c.primaryPressed else c.border
                                        ),
                                        modifier = Modifier.size(18.dp)
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }

            // 4. CEFR Progress Breakdown
            if (stats != null) {
                item(key = "cefr_breakdown") {
                    ClayCard(
                        containerColor = c.surface,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = s.get("progress_cefr_mastery"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary
                            )
                            stats.cefrBreakdown.forEach { (lvl, pair) ->
                                val (learned, total) = pair
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = lvl,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    ClayProgressBar(
                                        progress = if (total > 0) learned.toFloat() / total.toFloat() else 0f,
                                        height = 10.dp,
                                        fillColor = c.success,
                                        trackColor = c.surfaceSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$learned/$total",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Daily Quests
            item(key = "quests_header") {
                Text(
                    text = s.get("progress_todays_quests"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
            }
            items(state.quests, key = { "quest_${it.questId}" }) { quest ->
                ClayCard(
                    containerColor = c.surface,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = quest.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary
                            )
                            Text(
                                text = quest.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            ClayProgressBar(
                                progress = (quest.currentCount.toFloat() / quest.targetCount.toFloat()).coerceIn(0f, 1f),
                                height = 8.dp,
                                fillColor = c.secondary
                            )
                        }
                        when {
                            quest.isClaimed -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Claimed",
                                tint = c.success
                            )
                            quest.canClaim -> ClayButton(
                                text = s.format("progress_claim", "xp" to quest.xpReward),
                                style = ClayButtonStyle.PRIMARY,
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                onClick = { viewModel.claimQuest(quest.questId) }
                            )
                            else -> Text(
                                text = "${quest.currentCount}/${quest.targetCount}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            // 6. 1,162+ Achievements Explorer Header & Filters
            item(key = "achievements_explorer_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.format(
                            "progress_all_achievements",
                            "unlocked" to unlockedCount,
                            "total" to state.achievements.size
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                        modifier = Modifier.testTag("progress_achievements_header")
                    )

                    ClaySearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = s.get("progress_search_achievements"),
                        inputTestTag = "progress_achievements_search",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = statusFilter == AchievementStatusFilter.ALL,
                            onClick = { statusFilter = AchievementStatusFilter.ALL },
                            label = s.get("progress_filter_all")
                        )
                        ClayFilterChip(
                            selected = statusFilter == AchievementStatusFilter.UNLOCKED,
                            onClick = { statusFilter = AchievementStatusFilter.UNLOCKED },
                            label = s.get("progress_filter_unlocked"),
                            selectedColor = c.success,
                            selectedContainerColor = c.successContainer,
                            selectedContentColor = c.onSuccessContainer
                        )
                        ClayFilterChip(
                            selected = statusFilter == AchievementStatusFilter.LOCKED,
                            onClick = { statusFilter = AchievementStatusFilter.LOCKED },
                            label = s.get("progress_filter_locked"),
                            selectedColor = c.primary,
                            selectedContainerColor = c.primaryContainer,
                            selectedContentColor = c.onPrimaryContainer
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = s.get("progress_filter_all")
                        )
                        AchievementCategory.entries.forEach { cat ->
                            ClayFilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = if (isThai) cat.labelTh else cat.labelEn
                            )
                        }
                    }
                }
            }

            // Virtualized 1,162+ Achievements List
            items(filteredAchievements, key = { it.id }) { ach ->
                val tierColor = when (ach.tier.level) {
                    1 -> c.emblemBronze
                    2 -> c.emblemSilver
                    3 -> c.emblemGold
                    4 -> c.emblemSapphire
                    5 -> c.emblemMythic
                    else -> c.primary
                }
                ClayCard(
                    containerColor = if (ach.isUnlocked) c.surface else c.surfaceSecondary.copy(alpha = 0.72f),
                    borderColor = if (ach.isUnlocked) tierColor.copy(alpha = 0.65f) else c.border,
                    lipHeight = if (ach.isUnlocked) 3.dp else 2.dp,
                    shadowElevation = if (ach.isUnlocked) 4.dp else 1.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AchievementEmblem(achievement = ach, size = 54.dp)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isThai) ach.titleTh else ach.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = tierColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, tierColor.copy(alpha = 0.40f))
                                ) {
                                    Text(
                                        text = if (isThai) ach.tier.labelTh else ach.tier.labelEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tierColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isThai) ach.descriptionTh else ach.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClayProgressBar(
                                    progress = ach.progressFraction,
                                    height = 8.dp,
                                    fillColor = if (ach.isUnlocked) c.success else tierColor,
                                    trackColor = c.surfaceSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${ach.progressCurrent}/${ach.progressTarget}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (ach.isUnlocked) c.success else c.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    ClayCard(
        containerColor = c.surfaceSecondary,
        lipHeight = 2.dp,
        shadowElevation = 2.dp,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeeklyXpBarChart(
    days: List<DailyActivity>,
    barColor: Color,
    trackColor: Color,
    labelColor: Color
) {
    val maxXp = (days.maxOfOrNull { it.xpEarned } ?: 0).coerceAtLeast(30)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = days.size.coerceAtLeast(1)
            val gap = 12.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
            days.forEachIndexed { idx, day ->
                val x = idx * (barWidth + gap)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val ratio = (day.xpEarned.toFloat() / maxXp.toFloat()).coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (day.xpEarned > 0) 8f else 0f)
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { d ->
                Text(
                    text = d.activityDate.takeLast(2),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}
