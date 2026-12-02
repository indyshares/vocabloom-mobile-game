package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.RewardConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.PlayerRank
import com.example.ui.components.XpProgressBar
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.GamificationAndContentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LevelProgressionScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    val rank = state.playerRank
    val currentLevel = state.levelInfo.level
    val rankColor = parseHexColorOrDefault(rank.accentHex, c.primary)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("levels_title"),
                onBack = onBack,
                backTestTag = "levels_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("levels_milestone_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ClayElevatedCard(borderColor = rankColor.copy(alpha = 0.55f), contentPadding = PaddingValues(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = RoundedCornerShape(14.dp), color = rankColor.copy(alpha = 0.18f), modifier = Modifier.size(48.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(rank.symbol, style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lv.$currentLevel / 100 • ${if (isThai) rank.titleTh else rank.titleEn}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = s.format("levels_rank_tier", "tier" to rank.rankIndex, "min" to rank.minLevel, "max" to rank.maxLevel),
                                        style = MaterialTheme.typography.bodySmall,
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
                        }
                    }
                }

                // 7 Rank Tiers Overview
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerRank.entries.forEach { tier ->
                            val unlocked = currentLevel >= tier.minLevel
                            val tierClr = parseHexColorOrDefault(tier.accentHex, c.primary)
                            ClayCard(
                                containerColor = if (tier == rank) tierClr.copy(alpha = 0.18f) else c.surface,
                                borderColor = if (unlocked) tierClr.copy(alpha = 0.55f) else c.border,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${tier.symbol} ${if (isThai) tier.titleTh else tier.titleEn}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                                    Text("Lv.${tier.minLevel}–${tier.maxLevel}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                }
                            }
                        }
                    }
                }

                items(state.levelMilestones, key = { it.level }) { milestone ->
                    val unlocked = currentLevel >= milestone.level
                    val canClaim = unlocked && !milestone.isClaimed
                    ClayCard(
                        containerColor = c.surface,
                        borderColor = if (canClaim) c.primary else c.border,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (unlocked) c.primaryContainer else c.surfaceSecondary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Lv.${milestone.level}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (unlocked) c.onPrimaryContainer else c.textSecondary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isThai) milestone.rank.titleTh else milestone.rank.titleEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary
                                )
                                Text(
                                    text = if (isThai) milestone.descriptionTh else milestone.descriptionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            when {
                                milestone.isClaimed -> Icon(Icons.Rounded.CheckCircle, null, tint = c.success)
                                canClaim -> ClayButton(
                                    text = s.get("home_daily_reward_claim_cta"),
                                    onClick = { viewModel.claimLevelMilestone(milestone.level) },
                                    style = ClayButtonStyle.PRIMARY,
                                    minHeight = 42.dp,
                                    modifier = Modifier.testTag("claim_milestone_${milestone.level}")
                                )
                                else -> Icon(Icons.Rounded.Lock, null, tint = c.textSecondary)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun MissionsAndLedgerScreen(
    viewModel: GamificationAndContentViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    var activeTab by remember { mutableStateOf(initialTab) } // 0 = Missions, 1 = Ledger
    var ledgerFilter by remember { mutableStateOf("ALL") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    val filteredLedger = remember(state.rewardLedger, ledgerFilter) {
        when (ledgerFilter) {
            "EARN" -> state.rewardLedger.filter { it.coinDelta > 0 || it.xpDelta > 0 }
            "SPEND" -> state.rewardLedger.filter { it.coinDelta < 0 }
            "CAPPED" -> state.rewardLedger.filter { it.validationStatus == "CAPPED" || it.validationStatus.startsWith("REJECTED") }
            else -> state.rewardLedger
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = if (activeTab == 0) s.get("missions_hub_title") else s.get("ledger_hub_title"),
                onBack = onBack,
                backTestTag = "missions_ledger_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("missions_ledger_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayFilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            label = s.get("missions_tab_daily"),
                            leadingIcon = { Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("tab_missions")
                        )
                        ClayFilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            label = s.get("missions_tab_ledger"),
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("tab_ledger")
                        )
                    }
                }

                // Daily 250 Coin Cap Meter
                item {
                    ClayElevatedCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.get("economy_daily_cap_title"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                                ClayStatPill(
                                    text = "${state.dailyCoinsEarnedToday}/${RewardConfig.REGULAR_DAILY_COIN_CAP}",
                                    accentColor = c.warning,
                                    containerColor = c.warningContainer,
                                    icon = { Icon(Icons.Rounded.MonetizationOn, null, tint = c.onWarningContainer, modifier = Modifier.size(14.dp)) }
                                )
                            }
                            ClayProgressBar(
                                progress = (state.dailyCoinsEarnedToday.toFloat() / RewardConfig.REGULAR_DAILY_COIN_CAP.toFloat()).coerceIn(0f, 1f),
                                height = 10.dp,
                                fillColor = c.warning
                            )
                            Text(s.get("economy_daily_cap_note"), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                }

                if (activeTab == 0) {
                    items(state.quests, key = { it.questId }) { q ->
                        ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(q.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                                    Text(q.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                    ClayProgressBar(
                                        progress = (q.currentCount.toFloat() / q.targetCount.toFloat()).coerceIn(0f, 1f),
                                        height = 8.dp,
                                        fillColor = c.primary
                                    )
                                    Text("${q.currentCount}/${q.targetCount} • +${q.xpReward} XP • +${q.coinReward} Coins", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                }
                                when {
                                    q.isClaimed -> Icon(Icons.Rounded.CheckCircle, null, tint = c.success)
                                    q.canClaim -> ClayButton(
                                        text = s.get("home_daily_reward_claim_cta"),
                                        onClick = { viewModel.claimQuest(q.questId) },
                                        style = ClayButtonStyle.PRIMARY,
                                        minHeight = 42.dp
                                    )
                                    else -> Icon(Icons.Rounded.AutoAwesome, null, tint = c.textSecondary)
                                }
                            }
                        }
                    }
                    if (state.missionHistory.isNotEmpty()) {
                        item {
                            Text(
                                text = s.get("missions_history_header"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(state.missionHistory.take(20), key = { it.missionRecordId }) { hist ->
                            ClayCard(containerColor = c.surfaceSecondary, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isThai) hist.titleTh else hist.titleEn, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                                        Text("${hist.cycleDate} • ${hist.category}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    }
                                    Text(
                                        text = if (hist.claimedAtMs != null) "✓ Claimed" else "${hist.completedCount}/${hist.targetCount}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (hist.claimedAtMs != null) c.success else c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to s.get("progress_filter_all"), "EARN" to s.get("ledger_filter_earn"), "SPEND" to s.get("ledger_filter_spend"), "CAPPED" to s.get("ledger_filter_capped")).forEach { (k, lbl) ->
                                ClayFilterChip(selected = ledgerFilter == k, onClick = { ledgerFilter = k }, label = lbl)
                            }
                        }
                    }
                    items(filteredLedger, key = { it.eventId }) { rec ->
                        ClayCard(containerColor = c.surface, contentPadding = PaddingValues(13.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(rec.reason.ifBlank { rec.activityType }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${rec.bangkokDate} • ${dateFormatter.format(Date(rec.timestampMs))} • ${rec.validationStatus}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (rec.xpDelta != 0) Text("+${rec.xpDelta} XP", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c.primary)
                                    if (rec.coinDelta != 0) {
                                        val sign = if (rec.coinDelta > 0) "+" else ""
                                        Text("$sign${rec.coinDelta} Coins", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (rec.coinDelta > 0) c.warning else c.error)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
