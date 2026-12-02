package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.model.AppLanguage
import com.example.domain.model.CharacterLoadoutSnapshot
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CosmeticRarity
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.PlayerRank
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.GamificationAndContentViewModel

@Composable
fun MascotDressingRoomScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isThai = state.settings.language == AppLanguage.THAI
    val profile = state.profile
    val coins = profile?.coins ?: 0
    val level = state.levelInfo.level

    var selectedSlot by remember { mutableStateOf<EquipmentSlot?>(null) }
    var selectedRarity by remember { mutableStateOf<CosmeticRarity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAllPreview by remember { mutableStateOf(false) }
    var isZoomedPreview by remember { mutableStateOf(false) }
    var previewUnownedTarget by remember { mutableStateOf<CosmeticItem?>(null) }
    var confirmBuyItem by remember { mutableStateOf<CosmeticItem?>(null) }

    val persistedPose = remember(profile?.activeMascotPose) {
        MascotAnimationState.entries.firstOrNull { it.name == profile?.activeMascotPose } ?: MascotAnimationState.IDLE
    }

    var savedSnapshot by remember { mutableStateOf<CharacterLoadoutSnapshot?>(null) }
    var draftEquipped by remember { mutableStateOf<Map<EquipmentSlot, CosmeticItem>>(emptyMap()) }
    var draftPose by remember { mutableStateOf(persistedPose) }
    var conflictNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile != null, state.equippedBySlot, persistedPose) {
        if (profile != null && savedSnapshot == null) {
            savedSnapshot = CharacterLoadoutSnapshot(state.equippedBySlot, persistedPose)
        }
        val unowned = previewUnownedTarget
        draftEquipped = if (unowned != null && unowned.itemId !in state.ownedItemIds) {
            EquipmentCompatibilityService.equipWithCompatibility(state.equippedBySlot, unowned).equippedSlotsAfter
        } else {
            previewUnownedTarget = null
            state.equippedBySlot
        }
        draftPose = persistedPose
    }

    val unownedItemsInDraft = remember(draftEquipped, state.ownedItemIds) {
        draftEquipped.values.filter { it.itemId !in state.ownedItemIds }
    }

    val displayItems = remember(state.catalog, state.ownedItemIds, selectedSlot, selectedRarity, searchQuery, showAllPreview) {
        val base = if (showAllPreview) {
            state.catalog.filter { it.isMascotEquipment }
        } else {
            state.catalog.filter { it.itemId in state.ownedItemIds && it.isMascotEquipment }
        }
        val q = searchQuery.trim()
        base.filter { item ->
            (selectedSlot == null || item.slot == selectedSlot) &&
                (selectedRarity == null || item.rarity == selectedRarity) &&
                (q.isEmpty() || item.nameEn.contains(q, true) || item.nameTh.contains(q, true) || item.theme.contains(q, true))
        }.sortedWith(
            compareByDescending<CosmeticItem> { it.itemId in state.ownedItemIds }
                .thenByDescending { it.productionStatus.hasVerifiedRasterAsset() }
                .thenBy { it.unlockLevel }
                .thenBy { it.priceCoins }
        )
    }

    val unlockedRanks = remember(state.levelInfo.level) {
        PlayerRank.entries.filter { state.levelInfo.level >= it.minLevel }
    }
    val rankTitle = profile?.equippedTitleId
        ?: "${state.playerRank.symbol} ${if (isThai) state.playerRank.titleTh else state.playerRank.titleEn}"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("wardrobe_title"),
                onBack = onBack,
                backTestTag = "wardrobe_back_button",
                backContentDescription = s.get("common_back"),
                trailingContent = {
                    ClayStatPill(
                        text = "$coins",
                        accentColor = c.warning,
                        containerColor = c.warningContainer,
                        icon = { Icon(Icons.Rounded.MonetizationOn, null, tint = c.onWarningContainer, modifier = Modifier.size(15.dp)) }
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("wardrobe_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                (conflictNote ?: state.feedbackMessage)?.let { msg ->
                    item {
                        ClayCard(containerColor = c.primaryContainer, borderColor = c.primary.copy(alpha = 0.45f)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg, color = c.onPrimaryContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { conflictNote = null; viewModel.dismissFeedback() }) {
                                    Text(s.get("common_ok"), color = c.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                item {
                    DressingRoomStageCard(
                        s = s,
                        isDark = isDark,
                        isThai = isThai,
                        rankTitle = rankTitle,
                        draftPose = draftPose,
                        draftEquipped = draftEquipped,
                        motionQuality = state.settings.motionQuality,
                        selectedSlot = selectedSlot,
                        isZoomedPreview = isZoomedPreview,
                        unownedPreviewItem = unownedItemsInDraft.firstOrNull(),
                        onSelectSlotHotspot = { selectedSlot = it },
                        onToggleMirrorZoom = { isZoomedPreview = !isZoomedPreview },
                        onTapMascot = { viewModel.playMascotGreeting() },
                        onSaveLook = {
                            previewUnownedTarget = null
                            val cleanOwned = draftEquipped.filterValues { it.itemId in state.ownedItemIds || it.priceCoins == 0 }
                            draftEquipped = cleanOwned
                            savedSnapshot = CharacterLoadoutSnapshot(cleanOwned, draftPose)
                            viewModel.saveMascotLoadout(cleanOwned, draftPose)
                        },
                        onRestoreLook = {
                            savedSnapshot?.let { snap ->
                                previewUnownedTarget = null
                                draftEquipped = snap.equippedBySlot
                                draftPose = snap.activePose
                                viewModel.restoreMascotSnapshot(snap)
                            }
                        },
                        onResetLook = {
                            previewUnownedTarget = null
                            viewModel.resetLoadout()
                        },
                        onRandomizeLook = {
                            previewUnownedTarget = null
                            viewModel.randomizeLoadout()
                        },
                        onBuyPreviewItem = { confirmBuyItem = it }
                    )
                }

                item {
                    ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.get("wardrobe_poses_title"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MascotAnimationState.entries.forEach { pose ->
                                    ClayFilterChip(
                                        selected = draftPose == pose,
                                        onClick = {
                                            draftPose = pose
                                            viewModel.setMascotPose(pose.name)
                                        },
                                        label = pose.name,
                                        modifier = Modifier.testTag("mascot_pose_${pose.name}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.get("wardrobe_titles_section"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                unlockedRanks.forEach { rank ->
                                    val tLabel = "${rank.symbol} ${if (isThai) rank.titleTh else rank.titleEn}"
                                    ClayFilterChip(
                                        selected = profile?.equippedTitleId == tLabel,
                                        onClick = { viewModel.equipTitle(tLabel) },
                                        label = tLabel
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClaySearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = s.get("wardrobe_search_hint"),
                            inputTestTag = "wardrobe_search_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayFilterChip(
                                    selected = !showAllPreview,
                                    onClick = { showAllPreview = false },
                                    label = s.get("wardrobe_filter_owned_only"),
                                    modifier = Modifier.testTag("wardrobe_filter_owned_only")
                                )
                                ClayFilterChip(
                                    selected = showAllPreview,
                                    onClick = { showAllPreview = true },
                                    label = s.get("wardrobe_filter_preview_all"),
                                    modifier = Modifier.testTag("wardrobe_filter_preview_all")
                                )
                            }
                            Text(
                                text = s.format("wardrobe_items_count", "count" to displayItems.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary
                            )
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayFilterChip(selected = selectedSlot == null, onClick = { selectedSlot = null }, label = s.get("progress_filter_all"))
                            EquipmentSlot.entries.forEach { slot ->
                                ClayFilterChip(
                                    selected = selectedSlot == slot,
                                    onClick = { selectedSlot = if (selectedSlot == slot) null else slot },
                                    label = if (isThai) slot.labelTh else slot.labelEn,
                                    modifier = Modifier.testTag("wardrobe_slot_${slot.name}")
                                )
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayFilterChip(selected = selectedRarity == null, onClick = { selectedRarity = null }, label = s.get("wardrobe_rarity_all"))
                            CosmeticRarity.entries.forEach { rarity ->
                                ClayFilterChip(
                                    selected = selectedRarity == rarity,
                                    onClick = { selectedRarity = if (selectedRarity == rarity) null else rarity },
                                    label = if (isThai) rarity.labelTh else rarity.labelEn
                                )
                            }
                        }
                    }
                }

                if (displayItems.isEmpty()) {
                    item {
                        ClayCard(containerColor = c.surfaceSecondary, contentPadding = PaddingValues(20.dp)) {
                            Text(s.get("wardrobe_empty_state"), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                }

                items(displayItems, key = { it.itemId }) { item ->
                    val isOwned = item.itemId in state.ownedItemIds
                    val isEquippedPersisted = state.equippedBySlot[item.slot]?.itemId == item.itemId
                    val isDraftSelected = draftEquipped[item.slot]?.itemId == item.itemId

                    DressingRoomCosmeticRow(
                        item = item,
                        isThai = isThai,
                        isOwned = isOwned,
                        isEquippedPersisted = isEquippedPersisted,
                        isDraftSelected = isDraftSelected,
                        coins = coins,
                        level = level,
                        s = s,
                        onUnequip = {
                            previewUnownedTarget = null
                            draftEquipped = draftEquipped - item.slot
                            viewModel.unequipSlot(item.slot)
                        },
                        onEquip = {
                            previewUnownedTarget = null
                            val res = EquipmentCompatibilityService.equipWithCompatibility(draftEquipped, item)
                            draftEquipped = res.equippedSlotsAfter
                            conflictNote = if (isThai) res.messageTh else res.messageEn
                            viewModel.equipCosmetic(item)
                        },
                        onPreview = {
                            previewUnownedTarget = item
                            val res = EquipmentCompatibilityService.equipWithCompatibility(draftEquipped, item)
                            draftEquipped = res.equippedSlotsAfter
                            conflictNote = if (isThai) res.messageTh else res.messageEn
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    confirmBuyItem?.let { target ->
        ClayDialog(
            onDismissRequest = { confirmBuyItem = null },
            title = s.get("shop_confirm_title"),
            dismissButton = {
                ClayButton(text = s.get("common_cancel"), onClick = { confirmBuyItem = null }, style = ClayButtonStyle.OUTLINE, minHeight = 46.dp)
            },
            confirmButton = {
                ClayButton(
                    text = s.format("shop_confirm_buy", "coins" to target.priceCoins),
                    onClick = {
                        previewUnownedTarget = null
                        viewModel.purchaseCosmetic(target, autoEquip = true)
                        confirmBuyItem = null
                    },
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 46.dp
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isThai) target.nameTh else target.nameEn, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                Text(if (isThai) target.descriptionTh else target.descriptionEn, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Text(s.format("shop_balance_after", "balance" to (coins - target.priceCoins)), style = MaterialTheme.typography.labelLarge, color = if (coins >= target.priceCoins) c.success else c.error)
            }
        }
    }
}
