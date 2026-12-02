package com.example.domain.logic

import com.example.domain.model.AnchorBindPose
import com.example.domain.model.AnchorTransform
import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotExpression
import com.example.domain.model.MotionQuality
import com.example.domain.model.RigTransformState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hierarchical 2D Character Rig solver for VOCABLOOM_MASCOT_001.
 * Calculates all 14 attachment anchors in world canvas coordinates from bone transforms
 * so equipped headwear, glasses, scarves, backpacks, outfits, and handheld props
 * move seamlessly with breathing, walking, jumping, dancing, and celebrating.
 */
object CharacterRig {

    val defaultBindPoses: Map<CharacterAnchorId, AnchorBindPose> = mapOf(
        CharacterAnchorId.GROUND_ANCHOR to AnchorBindPose(CharacterAnchorId.GROUND_ANCHOR, 0.500f, 0.890f, 1.00f),
        CharacterAnchorId.AURA_ANCHOR to AnchorBindPose(CharacterAnchorId.AURA_ANCHOR, 0.500f, 0.540f, 1.06f),
        CharacterAnchorId.BACK_ANCHOR to AnchorBindPose(CharacterAnchorId.BACK_ANCHOR, 0.275f, 0.590f, 0.43f),
        CharacterAnchorId.BODY_ANCHOR to AnchorBindPose(CharacterAnchorId.BODY_ANCHOR, 0.515f, 0.690f, 0.59f),
        CharacterAnchorId.NECK_ANCHOR to AnchorBindPose(CharacterAnchorId.NECK_ANCHOR, 0.530f, 0.560f, 0.41f),
        CharacterAnchorId.LEFT_WING_ANCHOR to AnchorBindPose(CharacterAnchorId.LEFT_WING_ANCHOR, 0.340f, 0.620f, 1.00f),
        CharacterAnchorId.RIGHT_WING_ANCHOR to AnchorBindPose(CharacterAnchorId.RIGHT_WING_ANCHOR, 0.675f, 0.600f, 1.00f),
        CharacterAnchorId.LEFT_HAND_ANCHOR to AnchorBindPose(CharacterAnchorId.LEFT_HAND_ANCHOR, 0.210f, 0.680f, 0.32f),
        CharacterAnchorId.RIGHT_HAND_ANCHOR to AnchorBindPose(CharacterAnchorId.RIGHT_HAND_ANCHOR, 0.785f, 0.630f, 0.34f),
        CharacterAnchorId.FACE_ANCHOR to AnchorBindPose(CharacterAnchorId.FACE_ANCHOR, 0.555f, 0.422f, 0.36f),
        CharacterAnchorId.FOREHEAD_ANCHOR to AnchorBindPose(CharacterAnchorId.FOREHEAD_ANCHOR, 0.525f, 0.285f, 0.38f),
        CharacterAnchorId.HEAD_ANCHOR to AnchorBindPose(CharacterAnchorId.HEAD_ANCHOR, 0.515f, 0.205f, 0.44f),
        CharacterAnchorId.LEAF_ANCHOR to AnchorBindPose(CharacterAnchorId.LEAF_ANCHOR, 0.435f, 0.205f, 0.215f),
        CharacterAnchorId.BOTTOM_ANCHOR to AnchorBindPose(CharacterAnchorId.BOTTOM_ANCHOR, 0.515f, 0.760f, 0.50f),
        CharacterAnchorId.FOOTWEAR_ANCHOR to AnchorBindPose(CharacterAnchorId.FOOTWEAR_ANCHOR, 0.500f, 0.860f, 0.45f),
        CharacterAnchorId.EMOTE_ANCHOR to AnchorBindPose(CharacterAnchorId.EMOTE_ANCHOR, 0.800f, 0.180f, 0.28f)
    )

    fun solve(
        state: MascotAnimationState,
        phase: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        motionQuality: MotionQuality,
        bindPoses: Map<CharacterAnchorId, AnchorBindPose> = defaultBindPoses
    ): RigTransformState {
        val reduceMotion = motionQuality == MotionQuality.REDUCE_MOTION
        val lowMotion = motionQuality == MotionQuality.LOW
        val p = phase.coerceIn(0f, 1f)
        val tau = (p * 2.0 * PI)
        val wave = sin(tau).toFloat()
        val doubleWave = sin(tau * 2.0).toFloat()
        val absWave = kotlin.math.abs(wave)

        val motionGain = when {
            reduceMotion -> 0f
            lowMotion -> 0.50f
            else -> 1f
        }

        val normBobY = when (state) {
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                -0.055f * absWave * motionGain
            MascotAnimationState.JUMP ->
                -0.080f * absWave * motionGain
            MascotAnimationState.CORRECT, MascotAnimationState.HAPPY ->
                -0.036f * absWave * motionGain
            MascotAnimationState.WALKING ->
                -0.025f * absWave * motionGain
            MascotAnimationState.DANCE ->
                -0.030f * kotlin.math.abs(doubleWave) * motionGain
            MascotAnimationState.SLEEP ->
                0.008f * wave * motionGain
            else ->
                -0.014f * wave * motionGain
        }

        val normOffsetX = when (state) {
            MascotAnimationState.DANCE -> 0.028f * wave * motionGain
            MascotAnimationState.WALKING -> 0.014f * cos(tau).toFloat() * motionGain
            MascotAnimationState.WRONG, MascotAnimationState.SAD -> 0.012f * doubleWave * motionGain
            else -> 0f
        }

        val bodyRot = when (state) {
            MascotAnimationState.WALKING -> 5.0f * wave * motionGain
            MascotAnimationState.DANCE -> 7.5f * wave * motionGain
            MascotAnimationState.THINKING -> (-5.5f + 2.0f * wave) * motionGain
            MascotAnimationState.WRONG, MascotAnimationState.SAD -> (-4.5f + 3.0f * doubleWave) * motionGain
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                4.5f * wave * motionGain
            MascotAnimationState.WAVE -> 3.0f * wave * motionGain
            else -> 1.2f * wave * motionGain
        }

        val squash = when (state) {
            MascotAnimationState.JUMP, MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP ->
                0.045f * wave * motionGain
            MascotAnimationState.SLEEP -> 0.018f * wave * motionGain
            else -> 0.015f * wave * motionGain
        }
        val baseScale = when {
            state == MascotAnimationState.LEVEL_UP || state == MascotAnimationState.RANK_UP -> 1.05f
            state == MascotAnimationState.CORRECT -> 1.03f
            state == MascotAnimationState.SAD -> 0.96f
            else -> 1f
        }
        val scaleX = baseScale * (1f - squash * 0.55f)
        val scaleY = baseScale * (1f + squash * 0.65f)

        val headRot = when (state) {
            MascotAnimationState.LOOK_AROUND -> 7.0f * wave * motionGain
            MascotAnimationState.THINKING -> -7.0f * motionGain
            MascotAnimationState.READING -> 4.0f * motionGain
            else -> bodyRot * 0.65f
        }
        val leafRot = (bodyRot * 1.25f) + (4.0f * cos(tau).toFloat() * motionGain)

        val leftWingRot = when (state) {
            MascotAnimationState.WAVE -> 4.5f * wave * motionGain
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP,
            MascotAnimationState.RANK_UP, MascotAnimationState.CORRECT,
            MascotAnimationState.HAPPY -> 16f * wave * motionGain
            MascotAnimationState.DANCE -> 18f * wave * motionGain
            MascotAnimationState.WALKING -> -10f * wave * motionGain
            MascotAnimationState.JUMP -> 20f * absWave * motionGain
            MascotAnimationState.SLEEP -> (-4f + 2f * wave) * motionGain
            MascotAnimationState.SAD, MascotAnimationState.WRONG -> -6f * motionGain
            else -> 3.8f * wave * motionGain
        }
        val rightWingRot = when (state) {
            MascotAnimationState.WAVE -> (-22f * absWave + 5f * doubleWave) * motionGain
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP,
            MascotAnimationState.RANK_UP, MascotAnimationState.CORRECT,
            MascotAnimationState.HAPPY -> -18f * wave * motionGain
            MascotAnimationState.DANCE -> 18f * wave * motionGain
            MascotAnimationState.WALKING -> 10f * wave * motionGain
            MascotAnimationState.JUMP -> -20f * absWave * motionGain
            MascotAnimationState.SLEEP -> (4f - 2f * wave) * motionGain
            MascotAnimationState.SAD, MascotAnimationState.WRONG -> 6f * motionGain
            else -> -4.5f * wave * motionGain
        }
        val leftFootOffsetY = when (state) {
            MascotAnimationState.WALKING -> -0.022f * canvasHeight * wave.coerceAtLeast(0f) * motionGain
            MascotAnimationState.DANCE -> -0.018f * canvasHeight * doubleWave.coerceAtLeast(0f) * motionGain
            MascotAnimationState.JUMP, MascotAnimationState.CELEBRATE,
            MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                -0.022f * canvasHeight * absWave * motionGain
            else -> 0f
        }
        val rightFootOffsetY = when (state) {
            MascotAnimationState.WALKING -> -0.022f * canvasHeight * (-wave).coerceAtLeast(0f) * motionGain
            MascotAnimationState.DANCE -> -0.018f * canvasHeight * (-doubleWave).coerceAtLeast(0f) * motionGain
            MascotAnimationState.JUMP, MascotAnimationState.CELEBRATE,
            MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                -0.022f * canvasHeight * absWave * motionGain
            else -> 0f
        }

        val expression = when (state) {
            MascotAnimationState.BLINK -> MascotExpression.BLINK
            MascotAnimationState.IDLE -> if (!reduceMotion && p > 0.88f) MascotExpression.BLINK else MascotExpression.NEUTRAL
            MascotAnimationState.HAPPY, MascotAnimationState.WAVE, MascotAnimationState.DANCE,
            MascotAnimationState.CORRECT, MascotAnimationState.JUMP -> MascotExpression.HAPPY
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                MascotExpression.CELEBRATE
            MascotAnimationState.THINKING -> MascotExpression.THINKING
            MascotAnimationState.READING -> MascotExpression.READING
            MascotAnimationState.SAD, MascotAnimationState.WRONG -> MascotExpression.SAD
            MascotAnimationState.SLEEP -> MascotExpression.SLEEP
            MascotAnimationState.SURPRISE -> MascotExpression.SURPRISE
            else -> MascotExpression.NEUTRAL
        }

        val torsoPivotX = canvasWidth * 0.515f
        val torsoPivotY = canvasHeight * 0.640f
        val headPivotX = canvasWidth * 0.520f
        val headPivotY = canvasHeight * 0.420f

        val anchors = LinkedHashMap<CharacterAnchorId, AnchorTransform>(CharacterAnchorId.entries.size)
        for (anchorId in CharacterAnchorId.entries) {
            val bp = bindPoses[anchorId] ?: defaultBindPoses.getValue(anchorId)
            val baseX = bp.normX * canvasWidth
            val baseY = bp.normY * canvasHeight

            if (anchorId == CharacterAnchorId.GROUND_ANCHOR || anchorId == CharacterAnchorId.AURA_ANCHOR) {
                anchors[anchorId] = AnchorTransform(
                    anchorId = anchorId,
                    xPx = baseX + (if (anchorId == CharacterAnchorId.AURA_ANCHOR) normOffsetX * canvasWidth * 0.5f else 0f),
                    yPx = baseY + (if (anchorId == CharacterAnchorId.AURA_ANCHOR) normBobY * canvasHeight * 0.5f else 0f),
                    rotationDeg = if (anchorId == CharacterAnchorId.AURA_ANCHOR) bodyRot * 0.25f else 0f,
                    scale = bp.baseScale
                )
                continue
            }

            val isHeadChild = anchorId.parentBone == "head_bone" || anchorId.parentBone == "leaf_sprout_bone"
            val pivotX = if (isHeadChild) headPivotX else torsoPivotX
            val pivotY = if (isHeadChild) headPivotY else torsoPivotY
            val rotDeg = when (anchorId.parentBone) {
                "leaf_sprout_bone" -> leafRot
                "head_bone" -> headRot
                else -> bodyRot
            }
            val rad = rotDeg * (PI / 180.0)
            val dx = (baseX - pivotX) * scaleX
            val dy = (baseY - pivotY) * scaleY
            val rx = (dx * cos(rad) - dy * sin(rad)).toFloat()
            val ry = (dx * sin(rad) + dy * cos(rad)).toFloat()

            val extraHandY = if (
                (anchorId == CharacterAnchorId.RIGHT_HAND_ANCHOR || anchorId == CharacterAnchorId.LEFT_HAND_ANCHOR) &&
                (state == MascotAnimationState.WAVE || state == MascotAnimationState.CELEBRATE || state == MascotAnimationState.LEVEL_UP)
            ) {
                -0.065f * canvasHeight * absWave * motionGain
            } else 0f

            anchors[anchorId] = AnchorTransform(
                anchorId = anchorId,
                xPx = pivotX + rx + (normOffsetX * canvasWidth),
                yPx = pivotY + ry + (normBobY * canvasHeight) + extraHandY,
                rotationDeg = rotDeg,
                scale = bp.baseScale * ((scaleX + scaleY) * 0.5f)
            )
        }

        val shadowScale = (1f + normBobY * 1.6f).coerceIn(0.68f, 1.05f)
        return RigTransformState(
            animationState = state,
            phase = p,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            bodyOffsetX = normOffsetX * canvasWidth,
            bodyOffsetY = normBobY * canvasHeight,
            bodyRotationDeg = bodyRot,
            bodyScaleX = scaleX,
            bodyScaleY = scaleY,
            headRotationDeg = headRot,
            leafRotationDeg = leafRot,
            shadowScale = shadowScale,
            expression = expression,
            anchors = anchors,
            leftWingRotDeg = leftWingRot,
            rightWingRotDeg = rightWingRot,
            leftFootOffsetY = leftFootOffsetY,
            rightFootOffsetY = rightFootOffsetY
        )
    }
}
