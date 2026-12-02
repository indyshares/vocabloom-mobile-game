package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ClayTheme

@Composable
internal fun DressingRoomStageCard(
    s: AppStrings,
    isDark: Boolean,
    isThai: Boolean,
    rankTitle: String,
    draftPose: MascotAnimationState,
    draftEquipped: Map<EquipmentSlot, CosmeticItem>,
    motionQuality: MotionQuality,
    selectedSlot: EquipmentSlot?,
    isZoomedPreview: Boolean,
    unownedPreviewItem: CosmeticItem?,
    onSelectSlotHotspot: (EquipmentSlot?) -> Unit,
    onToggleMirrorZoom: () -> Unit,
    onTapMascot: () -> Unit,
    onSaveLook: () -> Unit,
    onRestoreLook: () -> Unit,
    onResetLook: () -> Unit,
    onRandomizeLook: () -> Unit,
    onBuyPreviewItem: (CosmeticItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val stageScale by animateFloatAsState(
        targetValue = if (isZoomedPreview) 1.28f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "mirrorZoomScale"
    )
    val stageTranslationY by animateFloatAsState(
        targetValue = if (isZoomedPreview) 30f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "mirrorZoomShift"
    )

    ClayElevatedCard(
        modifier = modifier,
        borderColor = c.primary.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(312.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("wardrobe_mascot_stage")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = stageScale
                            scaleY = stageScale
                            translationY = stageTranslationY
                        }
                ) {
                    Image(
                        painter = painterResource(
                            id = if (isDark) R.drawable.img_dressing_room_dark else R.drawable.img_dressing_room_light
                        ),
                        contentDescription = s.get("wardrobe_title"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.16f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.22f)
                                    )
                                )
                            )
                    )
                }

                // Interactive furniture hotspots (Wardrobe Left, Shelves Right)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(width = 88.dp, height = 180.dp)
                        .clickable { onSelectSlotHotspot(EquipmentSlot.OUTFIT) }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(width = 88.dp, height = 180.dp)
                        .clickable { onSelectSlotHotspot(EquipmentSlot.HEADWEAR) }
                )

                VocabloomAnimatedMascot(
                    animationState = draftPose,
                    equippedCosmetics = draftEquipped,
                    motionQuality = motionQuality,
                    size = 212.dp,
                    showStateBadge = false,
                    stageMode = MascotStageMode.FULL_BODY_STAGE,
                    onTap = onTapMascot,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp)
                        .graphicsLayer {
                            scaleX = stageScale
                            scaleY = stageScale
                            translationY = stageTranslationY * 0.45f
                        }
                )

                RoomHotspotChip(
                    label = s.get("wardrobe_hotspot_outfits"),
                    icon = Icons.Rounded.Checkroom,
                    selected = selectedSlot == EquipmentSlot.OUTFIT,
                    onClick = { onSelectSlotHotspot(if (selectedSlot == EquipmentSlot.OUTFIT) null else EquipmentSlot.OUTFIT) },
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                )
                RoomHotspotChip(
                    label = s.get("wardrobe_hotspot_accessories"),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = selectedSlot == EquipmentSlot.HEADWEAR,
                    onClick = { onSelectSlotHotspot(if (selectedSlot == EquipmentSlot.HEADWEAR) null else EquipmentSlot.HEADWEAR) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                )
                RoomHotspotChip(
                    label = if (isZoomedPreview) s.get("wardrobe_hotspot_mirror_full") else s.get("wardrobe_hotspot_mirror_zoom"),
                    icon = if (isZoomedPreview) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                    selected = isZoomedPreview,
                    onClick = onToggleMirrorZoom,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).testTag("wardrobe_hotspot_mirror")
                )
                RoomHotspotChip(
                    label = s.get("wardrobe_hotspot_starter"),
                    icon = Icons.Rounded.RestartAlt,
                    selected = false,
                    onClick = onResetLook,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).testTag("wardrobe_hotspot_starter")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rankTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = s.get("wardrobe_room_hint"),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (unownedPreviewItem != null) {
                ClayCard(
                    containerColor = c.warningContainer.copy(alpha = 0.72f),
                    borderColor = c.warning,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.get("wardrobe_preview_badge"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c.onWarningContainer)
                            Text(if (isThai) unownedPreviewItem.nameTh else unownedPreviewItem.nameEn, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        ClayButton(
                            text = "${s.get("wardrobe_preview_buy")} (${unownedPreviewItem.priceCoins})",
                            onClick = { onBuyPreviewItem(unownedPreviewItem) },
                            style = ClayButtonStyle.PRIMARY,
                            minHeight = 40.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayButton(
                    text = s.get("wardrobe_save"),
                    onClick = onSaveLook,
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 44.dp,
                    leadingIcon = { Icon(Icons.Rounded.Save, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f).testTag("wardrobe_save_button")
                )
                ClayButton(
                    text = s.get("wardrobe_restore_previous"),
                    onClick = onRestoreLook,
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 44.dp,
                    leadingIcon = { Icon(Icons.Rounded.History, null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f).testTag("wardrobe_restore_button")
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayButton(
                    text = s.get("wardrobe_reset"),
                    onClick = onResetLook,
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 44.dp,
                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f)
                )
                ClayButton(
                    text = s.get("wardrobe_randomize"),
                    onClick = onRandomizeLook,
                    style = ClayButtonStyle.SECONDARY,
                    minHeight = 44.dp,
                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null, tint = c.onSecondary, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun DressingRoomCosmeticRow(
    item: CosmeticItem,
    isThai: Boolean,
    isOwned: Boolean,
    isEquippedPersisted: Boolean,
    isDraftSelected: Boolean,
    coins: Int,
    level: Int,
    s: AppStrings,
    onUnequip: () -> Unit,
    onEquip: () -> Unit,
    onPreview: () -> Unit
) {
    val c = ClayTheme.colors
    val accent = parseHexColorOrDefault(item.accentHex, c.primary)

    ClayCard(
        containerColor = c.surface,
        borderColor = when {
            isDraftSelected && !isOwned -> c.warning
            isEquippedPersisted -> c.success
            else -> c.border
        },
        contentPadding = PaddingValues(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CosmeticThumbnailBox(item = item, accent = accent)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isThai) item.nameTh else item.nameEn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isThai) item.slot.labelTh else item.slot.labelEn} • ${if (isThai) item.rarity.labelTh else item.rarity.labelEn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
                if (!isOwned) {
                    Text(
                        text = "${item.priceCoins} • Lv.${item.unlockLevel}+",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (level >= item.unlockLevel && coins >= item.priceCoins) c.primary else c.error
                    )
                }
            }

            when {
                isOwned && isEquippedPersisted -> ClayButton(
                    text = s.get("wardrobe_unequip"),
                    onClick = onUnequip,
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 42.dp
                )
                isOwned -> ClayButton(
                    text = s.get("shop_equip_cta"),
                    onClick = onEquip,
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 42.dp
                )
                else -> ClayButton(
                    text = s.get("wardrobe_preview_cta"),
                    onClick = onPreview,
                    style = if (isDraftSelected) ClayButtonStyle.SECONDARY else ClayButtonStyle.OUTLINE,
                    minHeight = 42.dp,
                    leadingIcon = { Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp)) }
                )
            }
        }
    }
}

@Composable
private fun RoomHotspotChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) c.primary else c.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, if (selected) c.primary else c.border.copy(alpha = 0.85f)),
        shadowElevation = 3.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) c.onPrimary else c.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) c.onPrimary else c.textPrimary,
                maxLines = 1
            )
        }
    }
}
