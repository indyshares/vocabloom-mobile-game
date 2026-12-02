package com.example.domain.model

/**
 * Canonical Mascot Identity & Rig Architecture models for VOCABLOOM_MASCOT_001.
 */
object CharacterIdentity {
    const val CHARACTER_ID = "VOCABLOOM_MASCOT_001"
    const val LOGICAL_CANVAS_SIZE = 512f
    const val DEFAULT_OUTFIT_ID = "cos_outfit_001"
    const val DEFAULT_HEADWEAR_ID = "acc_head_leaf"
    const val DEFAULT_NECK_ID = "acc_neck_001"
    const val DEFAULT_BACK_ID = "acc_back_001"
}

enum class MascotStageMode {
    CIRCULAR_BADGE,
    FULL_BODY_STAGE
}

enum class CharacterAnchorId(val key: String, val parentBone: String) {
    GROUND_ANCHOR("ground_anchor", "root_bone"),
    AURA_ANCHOR("aura_anchor", "root_bone"),
    BACK_ANCHOR("back_anchor", "torso_bone"),
    BODY_ANCHOR("body_anchor", "torso_bone"),
    NECK_ANCHOR("neck_anchor", "neck_bone"),
    LEFT_WING_ANCHOR("left_wing_anchor", "left_arm_bone"),
    RIGHT_WING_ANCHOR("right_wing_anchor", "right_arm_bone"),
    LEFT_HAND_ANCHOR("left_hand_anchor", "left_arm_bone"),
    RIGHT_HAND_ANCHOR("right_hand_anchor", "right_arm_bone"),
    FACE_ANCHOR("face_anchor", "head_bone"),
    FOREHEAD_ANCHOR("forehead_anchor", "head_bone"),
    HEAD_ANCHOR("head_anchor", "head_bone"),
    LEAF_ANCHOR("leaf_anchor", "leaf_sprout_bone"),
    BOTTOM_ANCHOR("bottom_anchor", "torso_bone"),
    FOOTWEAR_ANCHOR("footwear_anchor", "root_bone"),
    EMOTE_ANCHOR("emote_anchor", "head_bone");

    companion object {
        fun fromKey(raw: String?): CharacterAnchorId =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: BODY_ANCHOR
    }
}

enum class CharacterLayerId(val zOrder: Int) {
    GROUND_SHADOW(0),
    AURA_BACK(10),
    TRAIL_BACK(20),
    BACK_ACCESSORY(30),
    WINGS_BASE(40),
    BODY_BASE(50),
    FOOTWEAR(52),
    BOTTOM_GARMENT(55),
    OUTFIT_BODY(60),
    BODY_ACCESSORY(70),
    ARMS_BASE(80),
    NECK_ACCESSORY(90),
    HEAD_BASE(100),
    EYES_EYEBROWS_MOUTH(110),
    FACE_ACCESSORY(120),
    HEADWEAR(130),
    HANDHELD_OBJECT(140),
    AURA_FRONT(150),
    PARTICLES_AND_EMOTES(160)
}

enum class MascotExpression {
    NEUTRAL,
    BLINK,
    HAPPY,
    THINKING,
    READING,
    SAD,
    SURPRISE,
    SLEEP,
    CELEBRATE
}

data class AnchorBindPose(
    val anchorId: CharacterAnchorId,
    val normX: Float,
    val normY: Float,
    val baseScale: Float
)

data class AnchorTransform(
    val anchorId: CharacterAnchorId,
    val xPx: Float,
    val yPx: Float,
    val rotationDeg: Float,
    val scale: Float
)

data class RigTransformState(
    val animationState: MascotAnimationState,
    val phase: Float,
    val canvasWidth: Float,
    val canvasHeight: Float,
    val bodyOffsetX: Float,
    val bodyOffsetY: Float,
    val bodyRotationDeg: Float,
    val bodyScaleX: Float,
    val bodyScaleY: Float,
    val headRotationDeg: Float,
    val leafRotationDeg: Float,
    val shadowScale: Float,
    val expression: MascotExpression,
    val anchors: Map<CharacterAnchorId, AnchorTransform>,
    val leftWingRotDeg: Float = 0f,
    val rightWingRotDeg: Float = 0f,
    val leftFootOffsetY: Float = 0f,
    val rightFootOffsetY: Float = 0f
) {
    fun anchor(id: CharacterAnchorId): AnchorTransform =
        anchors[id] ?: AnchorTransform(id, canvasWidth * 0.5f, canvasHeight * 0.5f, 0f, 1f)
}

data class SpriteSheetSpec(
    val sheetId: String,
    val path: String,
    val cols: Int,
    val rows: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val totalFrames: Int,
    val fps: Int,
    val productionStatus: AssetProductionStatus,
    val sizeBytes: Long,
    val sha256: String
)

data class MascotStateSpec(
    val state: MascotAnimationState,
    val loop: Boolean,
    val durationMs: Int,
    val priority: Int,
    val sheetId: String,
    val frameIndices: List<Int>,
    val rigBobAmp: Float,
    val rigTiltDeg: Float,
    val rigJumpY: Float,
    val expression: MascotExpression,
    val usesBaseRigFallback: Boolean = true
)

data class EquipConflictResolution(
    val item: CosmeticItem,
    val equippedSlotsAfter: Map<EquipmentSlot, CosmeticItem>,
    val autoUnequippedSlots: List<EquipmentSlot>,
    val hideLeafSprout: Boolean,
    val dualHandMode: Boolean,
    val messageTh: String?,
    val messageEn: String?
)

data class RenderLayerEntry(
    val slot: EquipmentSlot?,
    val layerId: CharacterLayerId,
    val zOrder: Int,
    val anchorId: CharacterAnchorId,
    val item: CosmeticItem?
)

data class CharacterLoadoutSnapshot(
    val equippedBySlot: Map<EquipmentSlot, CosmeticItem>,
    val activePose: MascotAnimationState
)

data class MascotReactionEvent(
    val state: MascotAnimationState,
    val priorityTier: Int,
    val source: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class MascotAssetAuditSummary(
    val baseAssetsReady: Int,
    val baseAssetsTotal: Int,
    val spriteSheetsReady: Int,
    val spriteSheetsTotal: Int,
    val outfitsReady: Int,
    val outfitsTotal: Int,
    val accessoriesReady: Int,
    val accessoriesTotal: Int,
    val missingOrPendingAssetIds: List<String>
)
