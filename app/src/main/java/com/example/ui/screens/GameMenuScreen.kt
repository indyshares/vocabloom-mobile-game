package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.JourneyPathNode
import com.example.domain.model.JourneyUnitSection
import com.example.ui.components.VocabloomMascotAvatar
import com.example.ui.components.XpProgressBar
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.HomeUiState
import kotlinx.coroutines.launch

@Composable
fun GameMenuScreen(
    state: HomeUiState,
    onLaunchJourneyNode: (route: String, cefr: String, nodeId: String) -> Unit,
    onClaimJourneyChest: (nodeId: String) -> Unit,
    onSelectCourseTrack: (String) -> Unit = {},
    onOpenCollection: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenProgress: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onDismissRewardPopup: () -> Unit,
    onDismissLevelUp: () -> Unit,
    onMascotTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val stats = state.personalStats
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    val journeyUnits = stats?.journeyUnits.orEmpty()
    val activeUnitIndex = remember(journeyUnits, state.activeJourneyNodeId) {
        val idx = journeyUnits.indexOfFirst { u -> u.nodes.any { it.nodeId == state.activeJourneyNodeId } }
        if (idx >= 0) idx else 0
    }

    var showXpHistoryDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    var showCourseSwitcherDialog by remember { mutableStateOf(false) }
    var selectedGuidebookUnit by remember { mutableStateOf<JourneyUnitSection?>(null) }
    var selectedNodePair by remember { mutableStateOf<Pair<JourneyPathNode, JourneyUnitSection>?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("home_learning_journey_row"),
            contentPadding = PaddingValues(top = 10.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. TOP RESOURCE HUD BAR + COMPACT PLAYER BADGE
            item(key = "hud_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.primaryContainer,
                                border = BorderStroke(1.2.dp, c.primary.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showCourseSwitcherDialog = true }
                                    .testTag("home_course_switcher_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${state.activeCourseTrack.shortLabel} • ${
                                            journeyUnits.getOrNull(activeUnitIndex)?.cefrLevel ?: "A1"
                                        }",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.onPrimaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = s.get("course_switch_cta"),
                                        tint = c.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayStatPill(
                                text = "${profile?.currentStreak ?: 0}",
                                accentColor = c.primary,
                                containerColor = c.warningContainer,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Streak Calendar",
                                        tint = c.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showStreakDialog = true }
                                    .testTag("home_streak_pill")
                            )
                            ClayStatPill(
                                text = "${profile?.coins ?: 0}",
                                accentColor = c.warning,
                                containerColor = c.warningContainer,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = "Coins",
                                        tint = c.onWarningContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onOpenProfile)
                                    .testTag("home_coins_pill")
                            )
                        }
                    }

                    ClayCard(
                        containerColor = c.surface,
                        borderColor = c.border,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_player_profile_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VocabloomMascotAvatar(
                                mood = state.mascotMood,
                                size = 56.dp,
                                equippedCosmetics = state.equippedCosmetics,
                                motionQuality = state.settings.motionQuality,
                                customPose = profile?.activeMascotPose,
                                onClick = {
                                    onMascotTap()
                                    onOpenProfile()
                                },
                                modifier = Modifier.testTag("home_mascot_avatar")
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val rankTitle = profile?.equippedTitleId
                                        ?: "${state.playerRank.symbol} ${if (isThai) state.playerRank.titleTh else state.playerRank.titleEn}"
                                    Text(
                                        text = "Lv.${state.levelInfo.level} • $rankTitle",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = { showXpHistoryDialog = true },
                                        shape = RoundedCornerShape(50),
                                        color = c.primaryContainer,
                                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.40f)),
                                        modifier = Modifier.testTag("home_xp_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "XP History",
                                                tint = c.onPrimaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${profile?.totalXp ?: 0} XP",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                XpProgressBar(
                                    level = state.levelInfo.level,
                                    title = state.levelInfo.title,
                                    currentLevelXp = state.levelInfo.currentLevelXp,
                                    nextLevelXp = state.levelInfo.nextLevelRequiredXp,
                                    progressFraction = state.levelInfo.progressFraction
                                )
                            }
                        }
                    }
                }
            }

            // 2. COMPACT DAILY REWARD STRIP (<= 140.dp height, claim button < 160.dp width)
            val dailyReward = state.dailyRewardStatus
            if (dailyReward != null) {
                item(key = "daily_reward") {
                    ClayCard(
                        containerColor = c.surface,
                        borderColor = c.warning.copy(alpha = if (dailyReward.isClaimedToday) 0.30f else 0.70f),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_daily_reward_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.warningContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = c.onWarningContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.get("home_daily_reward_title"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.format("home_daily_reward_day", "day" to dailyReward.currentDayCycle) +
                                        " • +${dailyReward.xpReward} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (dailyReward.isClaimedToday) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = s.get("home_daily_reward_claimed"),
                                    tint = c.success,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                ClayButton(
                                    text = s.get("home_daily_reward_claim_cta"),
                                    onClick = onClaimDailyReward,
                                    style = ClayButtonStyle.PRIMARY,
                                    minHeight = 44.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .widthIn(max = 140.dp)
                                        .testTag("home_claim_daily_reward")
                                )
                            }
                        }
                    }
                }
            }

            // 3. WINDING S-CURVE CEFR A1 -> C2 JOURNEY PATH UNITS (scoped per active course track)
            itemsIndexed(
                journeyUnits,
                key = { _, unit -> "unit_${unit.courseTrackId}_${unit.cefrLevel}" }
            ) { _, unit ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    JourneyUnitHeaderBanner(
                        unit = unit,
                        isThai = isThai,
                        onOpenGuidebook = { selectedGuidebookUnit = it }
                    )
                    JourneySPathSectionBody(
                        unit = unit,
                        activeNodeId = state.activeJourneyNodeId,
                        equippedCosmetics = state.equippedCosmetics,
                        motionQuality = state.settings.motionQuality,
                        isThai = isThai,
                        onNodeClick = { node, parentUnit ->
                            selectedNodePair = node to parentUnit
                        },
                        onChestClick = { chestNode ->
                            onClaimJourneyChest(chestNode.nodeId)
                        },
                        onMascotTap = onMascotTap
                    )
                }
            }
        }

        // Jump-to-current active unit FAB
        if (journeyUnits.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    val targetLazyIndex = (activeUnitIndex + 2).coerceAtLeast(0)
                    coroutineScope.launch {
                        listState.animateScrollToItem(targetLazyIndex)
                    }
                },
                containerColor = c.surfaceElevated,
                contentColor = c.primary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 16.dp)
                    .size(50.dp)
                    .testTag("journey_jump_current_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = s.get("journey_jump_current_desc")
                )
            }
        }
    }

    selectedNodePair?.let { (node, unit) ->
        JourneyNodeIntroDialog(
            node = node,
            unit = unit,
            isThai = isThai,
            onStartNode = { clicked ->
                selectedNodePair = null
                onLaunchJourneyNode(clicked.targetRoute, unit.cefrLevel, clicked.nodeId)
            },
            onDismiss = { selectedNodePair = null }
        )
    }

    selectedGuidebookUnit?.let { unit ->
        JourneyGuidebookDialog(
            unit = unit,
            isThai = isThai,
            onDismiss = { selectedGuidebookUnit = null }
        )
    }

    if (showXpHistoryDialog) {
        XpHistoryClayDialog(
            events = stats?.recentXpHistory.orEmpty(),
            onDismiss = { showXpHistoryDialog = false }
        )
    }

    if (showStreakDialog) {
        StreakCalendarClayDialog(
            activeDates = stats?.activeDates.orEmpty(),
            onDismiss = { showStreakDialog = false }
        )
    }

    state.recentRewardPopup?.let { (xp, coins) ->
        DailyRewardClaimedClayDialog(
            xp = xp,
            coins = coins,
            onDismiss = onDismissRewardPopup
        )
    }

    state.levelUpCelebrationLevel?.let { lvl ->
        LevelUpClayDialog(
            level = lvl,
            levelTitle = state.levelInfo.title,
            onDismiss = onDismissLevelUp
        )
    }

    if (showCourseSwitcherDialog) {
        CourseTrackSwitcherDialog(
            summaries = state.courseTrackSummaries,
            activeTrackId = state.activeCourseTrack.id,
            isThai = isThai,
            onSelectTrack = onSelectCourseTrack,
            onDismiss = { showCourseSwitcherDialog = false }
        )
    }
}
