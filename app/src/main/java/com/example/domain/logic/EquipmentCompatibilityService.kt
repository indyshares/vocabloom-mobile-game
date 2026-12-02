package com.example.domain.logic

import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CharacterLayerId
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipConflictResolution
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.RenderLayerEntry

/**
 * Resolves equipment compatibility rules, automatic conflict unequipping (without losing ownership),
 * occlusion flags (e.g., helmet/hood hiding crown leaf), dual-hand modes, and deterministic Z-order render stack.
 */
object EquipmentCompatibilityService {

    fun equipWithCompatibility(
        currentEquipped: Map<EquipmentSlot, CosmeticItem>,
        newItem: CosmeticItem
    ): EquipConflictResolution {
        val next = currentEquipped.toMutableMap()
        val unequipped = mutableListOf<EquipmentSlot>()

        next[newItem.slot] = newItem

        val newTags = newItem.compatibilityTags.toSet()

        // Rule 1: FULL_HELMET conflicts with FACE accessories marked BULKY_MASK or VISOR
        if (newItem.slot == EquipmentSlot.HEADWEAR && "FULL_HELMET" in newTags) {
            val face = next[EquipmentSlot.FACE]
            if (face != null && face.compatibilityTags.any { it == "BULKY_MASK" || it == "VISOR" }) {
                next.remove(EquipmentSlot.FACE)
                unequipped += EquipmentSlot.FACE
            }
        }
        if (newItem.slot == EquipmentSlot.FACE && newTags.any { it == "BULKY_MASK" || it == "VISOR" }) {
            val head = next[EquipmentSlot.HEADWEAR]
            if (head != null && "FULL_HELMET" in head.compatibilityTags) {
                next.remove(EquipmentSlot.HEADWEAR)
                unequipped += EquipmentSlot.HEADWEAR
            }
        }

        // Rule 2: INTEGRATED_CAPE outfit conflicts with BACK items tagged CAPE
        if (newItem.slot == EquipmentSlot.OUTFIT && "INTEGRATED_CAPE" in newTags) {
            val back = next[EquipmentSlot.BACK]
            if (back != null && "CAPE" in back.compatibilityTags) {
                next.remove(EquipmentSlot.BACK)
                unequipped += EquipmentSlot.BACK
            }
        }
        if (newItem.slot == EquipmentSlot.BACK && "CAPE" in newTags) {
            val outfit = next[EquipmentSlot.OUTFIT]
            if (outfit != null && "INTEGRATED_CAPE" in outfit.compatibilityTags) {
                next.remove(EquipmentSlot.OUTFIT)
                unequipped += EquipmentSlot.OUTFIT
            }
        }

        val hideLeaf = shouldHideLeafSprout(next)
        val dualHand = isDualHandMode(next)

        val msgTh = if (unequipped.isNotEmpty()) {
            "ถอดอุปกรณ์ที่ทับซ้อนอัตโนมัติ: ${unequipped.joinToString { it.labelTh }}"
        } else null
        val msgEn = if (unequipped.isNotEmpty()) {
            "Automatically unequipped conflicting slot: ${unequipped.joinToString { it.labelEn }}"
        } else null

        return EquipConflictResolution(
            item = newItem,
            equippedSlotsAfter = next,
            autoUnequippedSlots = unequipped,
            hideLeafSprout = hideLeaf,
            dualHandMode = dualHand,
            messageTh = msgTh,
            messageEn = msgEn
        )
    }

    fun shouldHideLeafSprout(equipped: Map<EquipmentSlot, CosmeticItem>): Boolean {
        val headwear = equipped[EquipmentSlot.HEADWEAR] ?: return false
        return headwear.compatibilityTags.any { it == "FULL_HELMET" || it == "COVERS_CROWN" }
    }

    fun isDualHandMode(equipped: Map<EquipmentSlot, CosmeticItem>): Boolean {
        val handheld = equipped[EquipmentSlot.HANDHELD] ?: return false
        return "BOTH_HANDS" in handheld.compatibilityTags
    }

    fun isSleevedOutfit(outfit: CosmeticItem?): Boolean {
        if (outfit == null) return false
        if (!outfit.productionStatus.hasVerifiedRasterAsset()) return false
        if (outfit.itemId == CharacterIdentity.DEFAULT_OUTFIT_ID) return false
        if ("INTEGRATED_CAPE" in outfit.compatibilityTags || "SLEEVELESS" in outfit.compatibilityTags) return false
        return true
    }

    fun buildSortedRenderStack(equipped: Map<EquipmentSlot, CosmeticItem>): List<RenderLayerEntry> {
        val list = mutableListOf<RenderLayerEntry>()
        val outfit = equipped[EquipmentSlot.OUTFIT]
        val sleeved = isSleevedOutfit(outfit)

        list += RenderLayerEntry(null, CharacterLayerId.GROUND_SHADOW, CharacterLayerId.GROUND_SHADOW.zOrder, CharacterAnchorId.GROUND_ANCHOR, null)
        equipped[EquipmentSlot.AURA]?.let {
            list += RenderLayerEntry(EquipmentSlot.AURA, CharacterLayerId.AURA_BACK, CharacterLayerId.AURA_BACK.zOrder, CharacterAnchorId.AURA_ANCHOR, it)
        }
        equipped[EquipmentSlot.TRAIL]?.let {
            list += RenderLayerEntry(EquipmentSlot.TRAIL, CharacterLayerId.TRAIL_BACK, CharacterLayerId.TRAIL_BACK.zOrder, CharacterAnchorId.GROUND_ANCHOR, it)
        }
        equipped[EquipmentSlot.BACK]?.let {
            list += RenderLayerEntry(EquipmentSlot.BACK, CharacterLayerId.BACK_ACCESSORY, CharacterLayerId.BACK_ACCESSORY.zOrder, CharacterAnchorId.BACK_ANCHOR, it)
        }
        if (sleeved) {
            list += RenderLayerEntry(null, CharacterLayerId.WINGS_BASE, CharacterLayerId.WINGS_BASE.zOrder, CharacterAnchorId.BODY_ANCHOR, null)
        }
        list += RenderLayerEntry(null, CharacterLayerId.BODY_BASE, CharacterLayerId.BODY_BASE.zOrder, CharacterAnchorId.BODY_ANCHOR, null)
        equipped[EquipmentSlot.FOOTWEAR]?.let {
            list += RenderLayerEntry(EquipmentSlot.FOOTWEAR, CharacterLayerId.FOOTWEAR, CharacterLayerId.FOOTWEAR.zOrder, CharacterAnchorId.FOOTWEAR_ANCHOR, it)
        }
        equipped[EquipmentSlot.BOTTOM]?.let {
            list += RenderLayerEntry(EquipmentSlot.BOTTOM, CharacterLayerId.BOTTOM_GARMENT, CharacterLayerId.BOTTOM_GARMENT.zOrder, CharacterAnchorId.BOTTOM_ANCHOR, it)
        }
        outfit?.let {
            list += RenderLayerEntry(EquipmentSlot.OUTFIT, CharacterLayerId.OUTFIT_BODY, CharacterLayerId.OUTFIT_BODY.zOrder, CharacterAnchorId.BODY_ANCHOR, it)
        }
        equipped[EquipmentSlot.BODY_ACCESSORY]?.let {
            list += RenderLayerEntry(EquipmentSlot.BODY_ACCESSORY, CharacterLayerId.BODY_ACCESSORY, CharacterLayerId.BODY_ACCESSORY.zOrder, CharacterAnchorId.BODY_ANCHOR, it)
        }
        if (!sleeved) {
            list += RenderLayerEntry(null, CharacterLayerId.ARMS_BASE, CharacterLayerId.ARMS_BASE.zOrder, CharacterAnchorId.BODY_ANCHOR, null)
        }
        equipped[EquipmentSlot.NECK]?.let {
            list += RenderLayerEntry(EquipmentSlot.NECK, CharacterLayerId.NECK_ACCESSORY, CharacterLayerId.NECK_ACCESSORY.zOrder, CharacterAnchorId.NECK_ANCHOR, it)
        }
        list += RenderLayerEntry(null, CharacterLayerId.HEAD_BASE, CharacterLayerId.HEAD_BASE.zOrder, CharacterAnchorId.HEAD_ANCHOR, null)
        list += RenderLayerEntry(null, CharacterLayerId.EYES_EYEBROWS_MOUTH, CharacterLayerId.EYES_EYEBROWS_MOUTH.zOrder, CharacterAnchorId.FACE_ANCHOR, null)
        equipped[EquipmentSlot.FACE]?.let {
            list += RenderLayerEntry(EquipmentSlot.FACE, CharacterLayerId.FACE_ACCESSORY, CharacterLayerId.FACE_ACCESSORY.zOrder, CharacterAnchorId.FACE_ANCHOR, it)
        }
        equipped[EquipmentSlot.HEADWEAR]?.let {
            val headAnchor = if (it.itemId == CharacterIdentity.DEFAULT_HEADWEAR_ID || "SPROUT_LEAF" in it.compatibilityTags) {
                CharacterAnchorId.LEAF_ANCHOR
            } else {
                CharacterAnchorId.HEAD_ANCHOR
            }
            list += RenderLayerEntry(EquipmentSlot.HEADWEAR, CharacterLayerId.HEADWEAR, CharacterLayerId.HEADWEAR.zOrder, headAnchor, it)
        }
        equipped[EquipmentSlot.HANDHELD]?.let {
            val anchor = if (isDualHandMode(equipped)) CharacterAnchorId.BODY_ANCHOR else CharacterAnchorId.RIGHT_HAND_ANCHOR
            list += RenderLayerEntry(EquipmentSlot.HANDHELD, CharacterLayerId.HANDHELD_OBJECT, CharacterLayerId.HANDHELD_OBJECT.zOrder, anchor, it)
        }
        equipped[EquipmentSlot.EMOTE]?.let {
            list += RenderLayerEntry(EquipmentSlot.EMOTE, CharacterLayerId.PARTICLES_AND_EMOTES, CharacterLayerId.PARTICLES_AND_EMOTES.zOrder, CharacterAnchorId.EMOTE_ANCHOR, it)
        }

        return list.sortedBy { it.zOrder }
    }
}
