package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.model.AnchorTransform
import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotExpression
import com.example.domain.model.RenderLayerEntry
import com.example.domain.model.RigTransformState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun DrawScope.drawModularBodyAndHead(
    torsoHead: ImageBitmap?,
    feetPart: ImageBitmap?,
    blinkEyesPart: ImageBitmap?,
    baseCleanFallback: ImageBitmap?,
    rig: RigTransformState,
    alpha: Float = 1f
) {
    val w = size.width
    val h = size.height
    val fullW = w.roundToInt().coerceAtLeast(1)
    val fullH = h.roundToInt().coerceAtLeast(1)
    val bodyPivot = Offset(w * 0.515f, h * 0.640f)

    withTransform({
        translate(left = rig.bodyOffsetX, top = rig.bodyOffsetY)
        rotate(degrees = rig.bodyRotationDeg, pivot = bodyPivot)
        scale(scaleX = rig.bodyScaleX, scaleY = rig.bodyScaleY, pivot = bodyPivot)
    }) {
        val primaryBody = torsoHead ?: baseCleanFallback ?: return@withTransform
        if (primaryBody.width <= 0 || primaryBody.height <= 0) return@withTransform
        drawImage(
            image = primaryBody,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(fullW, fullH),
            alpha = alpha
        )

        if (torsoHead != null && feetPart != null && feetPart.width > 0 && feetPart.height > 0) {
            val avgFootOffset = ((rig.leftFootOffsetY + rig.rightFootOffsetY) * 0.5f).roundToInt()
            drawImage(
                image = feetPart,
                dstOffset = IntOffset(0, avgFootOffset),
                dstSize = IntSize(fullW, fullH),
                alpha = alpha
            )
        }

        drawExpressionOverlay(rig, w, h, blinkEyesPart, alpha)
    }
}

internal fun DrawScope.drawModularWings(
    leftWing: ImageBitmap?,
    rightWing: ImageBitmap?,
    rig: RigTransformState,
    alpha: Float = 1f
) {
    val w = size.width
    val h = size.height
    val fullW = w.roundToInt().coerceAtLeast(1)
    val fullH = h.roundToInt().coerceAtLeast(1)
    val bodyPivot = Offset(w * 0.515f, h * 0.640f)
    val leftShoulder = rig.anchor(CharacterAnchorId.LEFT_WING_ANCHOR)
    val rightShoulder = rig.anchor(CharacterAnchorId.RIGHT_WING_ANCHOR)

    withTransform({
        translate(left = rig.bodyOffsetX, top = rig.bodyOffsetY)
        rotate(degrees = rig.bodyRotationDeg, pivot = bodyPivot)
        scale(scaleX = rig.bodyScaleX, scaleY = rig.bodyScaleY, pivot = bodyPivot)
    }) {
        if (leftWing != null && leftWing.width > 0 && leftWing.height > 0) {
            rotate(
                degrees = rig.leftWingRotDeg,
                pivot = Offset(w * 0.340f, h * 0.620f)
            ) {
                drawImage(
                    image = leftWing,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(fullW, fullH),
                    alpha = alpha
                )
            }
        }
        if (rightWing != null && rightWing.width > 0 && rightWing.height > 0) {
            rotate(
                degrees = rig.rightWingRotDeg,
                pivot = Offset(w * 0.675f, h * 0.600f)
            ) {
                drawImage(
                    image = rightWing,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(fullW, fullH),
                    alpha = alpha
                )
            }
        }
    }
    if (leftShoulder.xPx < -10000f || rightShoulder.xPx < -10000f) return
}

internal fun DrawScope.drawExpressionOverlay(
    rig: RigTransformState,
    w: Float,
    h: Float,
    blinkEyesPart: ImageBitmap? = null,
    alpha: Float = 1f
) {
    val faceCream = Color(0xFFFCF0E3)
    val darkBrown = Color(0xFF4A2312)
    when (rig.expression) {
        MascotExpression.BLINK, MascotExpression.SLEEP -> {
            if (blinkEyesPart != null && rig.expression == MascotExpression.BLINK) {
                drawImage(
                    image = blinkEyesPart,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
                    alpha = alpha
                )
            } else {
                drawOval(
                    color = faceCream,
                    topLeft = Offset(w * 0.585f, h * 0.340f),
                    size = Size(w * 0.140f, h * 0.145f)
                )
                drawArc(
                    color = darkBrown,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.595f, h * 0.382f),
                    size = Size(w * 0.112f, h * 0.075f),
                    style = Stroke(width = w * 0.023f, cap = StrokeCap.Round)
                )
            }
            if (rig.expression == MascotExpression.SLEEP) {
                drawOval(
                    color = faceCream,
                    topLeft = Offset(w * 0.385f, h * 0.365f),
                    size = Size(w * 0.155f, h * 0.125f)
                )
                drawArc(
                    color = darkBrown,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.402f, h * 0.405f),
                    size = Size(w * 0.122f, h * 0.060f),
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
                )
            }
        }
        MascotExpression.SAD -> {
            drawOval(
                color = Color(0xFF60A5FA).copy(alpha = 0.78f),
                topLeft = Offset(w * 0.675f, h * 0.455f),
                size = Size(w * 0.044f, h * 0.062f)
            )
        }
        MascotExpression.SURPRISE -> {
            drawCircle(
                color = darkBrown.copy(alpha = 0.86f),
                radius = w * 0.042f,
                center = Offset(w * 0.640f, h * 0.415f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.015f,
                center = Offset(w * 0.652f, h * 0.402f)
            )
        }
        else -> Unit
    }
}

internal fun DrawScope.drawRigAnchoredCosmeticLayer(
    entry: RenderLayerEntry,
    anchor: AnchorTransform,
    rig: RigTransformState,
    assetBitmap: ImageBitmap?,
    reduceMotion: Boolean,
    fallbackPrimary: Color,
    fallbackSecondary: Color
) {
    val item = entry.item ?: return
    val slot = entry.slot ?: return
    val accent = parseHexColorOrDefault(item.accentHex, fallbackPrimary)
    val secondary = parseHexColorOrDefault(item.secondaryHex, fallbackSecondary)
    val w = size.width
    val h = size.height

    if (assetBitmap != null && assetBitmap.width > 0 && assetBitmap.height > 0) {
        val isLeaf = slot == EquipmentSlot.HEADWEAR &&
            (item.itemId == CharacterIdentity.DEFAULT_HEADWEAR_ID || "SPROUT_LEAF" in item.compatibilityTags)
        val isCompactNeck = slot == EquipmentSlot.NECK &&
            (item.itemId == "acc_neck_002" || "BOWTIE" in item.compatibilityTags || "MEDAL" in item.compatibilityTags)
        val isSleeved = slot == EquipmentSlot.OUTFIT && EquipmentCompatibilityService.isSleevedOutfit(item)

        val (boxW, boxH, yAdjust) = when (slot) {
            EquipmentSlot.OUTFIT -> if (isSleeved) {
                Triple(w * 0.64f, h * 0.44f, -h * 0.004f)
            } else {
                Triple(w * 0.59f, h * 0.42f, 0f)
            }
            EquipmentSlot.BOTTOM -> Triple(w * 0.48f, h * 0.28f, 0f)
            EquipmentSlot.FOOTWEAR -> Triple(w * 0.38f, h * 0.20f, 0f)
            EquipmentSlot.HEADWEAR -> if (isLeaf) {
                Triple(w * 0.215f, h * 0.215f, 0f)
            } else {
                Triple(w * 0.44f, h * 0.34f, 0f)
            }
            EquipmentSlot.FACE -> Triple(w * 0.36f, h * 0.22f, 0f)
            EquipmentSlot.NECK -> if (isCompactNeck) {
                Triple(w * 0.22f, h * 0.16f, h * 0.020f)
            } else {
                Triple(w * 0.41f, h * 0.34f, h * 0.095f)
            }
            EquipmentSlot.BACK -> Triple(w * 0.43f, h * 0.45f, 0f)
            EquipmentSlot.HANDHELD -> Triple(w * 0.34f, h * 0.34f, 0f)
            EquipmentSlot.BODY_ACCESSORY -> Triple(w * 0.42f, h * 0.30f, 0f)
            EquipmentSlot.AURA -> Triple(w * 1.04f, h * 1.04f, 0f)
            EquipmentSlot.TRAIL -> Triple(w * 0.90f, h * 0.34f, 0f)
            EquipmentSlot.EMOTE -> Triple(w * 0.28f, h * 0.28f, 0f)
            else -> Triple(w * 0.40f, h * 0.40f, 0f)
        }
        val extraRotDeg = if (slot == EquipmentSlot.FACE) -5f else 0f
        val cx = anchor.xPx
        val cy = anchor.yPx + yAdjust
        val left = (cx - boxW * 0.5f).roundToInt()
        val top = (cy - boxH * 0.5f).roundToInt()
        val alpha = if (slot == EquipmentSlot.AURA || slot == EquipmentSlot.TRAIL) 0.78f else 0.98f

        rotate(degrees = anchor.rotationDeg + extraRotDeg, pivot = Offset(cx, cy)) {
            drawImage(
                image = assetBitmap,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(boxW.roundToInt().coerceAtLeast(1), boxH.roundToInt().coerceAtLeast(1)),
                alpha = alpha
            )
        }
        return
    }

    // Rig-anchored stylized vector rendering for GENERATION_PENDING items so all 201 mascot wearables look distinct
    rotate(degrees = anchor.rotationDeg, pivot = Offset(anchor.xPx, anchor.yPx)) {
        drawStylizedPendingEquipment(
            slot = slot,
            item = item,
            anchor = anchor,
            rig = rig,
            accent = accent,
            secondary = secondary,
            reduceMotion = reduceMotion
        )
    }
}

private fun DrawScope.drawStylizedPendingEquipment(
    slot: EquipmentSlot,
    item: CosmeticItem,
    anchor: AnchorTransform,
    rig: RigTransformState,
    accent: Color,
    secondary: Color,
    reduceMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = anchor.xPx
    val cy = anchor.yPx
    val strokeColor = Color(0xFF3E2414)

    when (slot) {
        EquipmentSlot.BOTTOM -> {
            drawRoundRect(
                color = accent,
                topLeft = Offset(cx - w * 0.22f, cy - h * 0.12f),
                size = Size(w * 0.44f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(cx - w * 0.22f, cy - h * 0.12f),
                size = Size(w * 0.44f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                style = Stroke(width = w * 0.014f)
            )
        }
        EquipmentSlot.FOOTWEAR -> {
            drawCircle(color = accent, radius = w * 0.07f, center = Offset(cx - w * 0.12f, cy))
            drawCircle(color = accent, radius = w * 0.07f, center = Offset(cx + w * 0.12f, cy))
            drawCircle(color = strokeColor, radius = w * 0.07f, center = Offset(cx - w * 0.12f, cy), style = Stroke(width = w * 0.014f))
            drawCircle(color = strokeColor, radius = w * 0.07f, center = Offset(cx + w * 0.12f, cy), style = Stroke(width = w * 0.014f))
        }
        EquipmentSlot.OUTFIT -> {
            // Layered tunic/coat with collar & gold trim
            val coatW = w * 0.52f
            val coatH = h * 0.30f
            val topY = cy - coatH * 0.44f
            val path = Path().apply {
                moveTo(cx - coatW * 0.42f, topY)
                lineTo(cx + coatW * 0.42f, topY)
                lineTo(cx + coatW * 0.54f, topY + coatH)
                quadraticTo(cx, topY + coatH * 1.12f, cx - coatW * 0.54f, topY + coatH)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(accent, secondary.copy(alpha = 0.92f)))
            )
            drawPath(path = path, color = strokeColor, style = Stroke(width = w * 0.014f))
            // Lapel / belt trim
            drawLine(
                color = Color(0xFFFFD166),
                start = Offset(cx - coatW * 0.44f, topY + coatH * 0.62f),
                end = Offset(cx + coatW * 0.44f, topY + coatH * 0.62f),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = w * 0.028f,
                center = Offset(cx, topY + coatH * 0.62f)
            )
        }
        EquipmentSlot.HEADWEAR -> {
            if ("FULL_HELMET" in item.compatibilityTags || "COVERS_CROWN" in item.compatibilityTags) {
                val hoodRectSize = Size(w * 0.46f, h * 0.24f)
                drawArc(
                    color = accent,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - hoodRectSize.width * 0.5f, cy - hoodRectSize.height * 0.25f),
                    size = hoodRectSize
                )
                drawArc(
                    color = strokeColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - hoodRectSize.width * 0.5f, cy - hoodRectSize.height * 0.25f),
                    size = hoodRectSize,
                    style = Stroke(width = w * 0.015f)
                )
            } else {
                // Crown / Explorer Hat / Beret
                val hatPath = Path().apply {
                    moveTo(cx - w * 0.16f, cy + h * 0.05f)
                    lineTo(cx - w * 0.12f, cy - h * 0.08f)
                    lineTo(cx, cy - h * 0.02f)
                    lineTo(cx + w * 0.12f, cy - h * 0.09f)
                    lineTo(cx + w * 0.16f, cy + h * 0.05f)
                    close()
                }
                drawPath(hatPath, brush = Brush.linearGradient(listOf(accent, secondary)))
                drawPath(hatPath, color = strokeColor, style = Stroke(width = w * 0.013f))
                drawCircle(color = Color.White, radius = w * 0.018f, center = Offset(cx, cy - h * 0.02f))
            }
        }
        EquipmentSlot.FACE -> {
            val lensW = w * 0.13f
            val lensH = h * 0.085f
            val leftEyeX = cx - w * 0.105f
            val rightEyeX = cx + w * 0.105f
            drawRoundRect(
                color = secondary.copy(alpha = 0.35f),
                topLeft = Offset(leftEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = secondary.copy(alpha = 0.35f),
                topLeft = Offset(rightEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(leftEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.016f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(rightEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.016f)
            )
            drawLine(
                color = accent,
                start = Offset(leftEyeX + lensW * 0.5f, cy),
                end = Offset(rightEyeX - lensW * 0.5f, cy),
                strokeWidth = w * 0.014f
            )
        }
        EquipmentSlot.NECK -> {
            drawArc(
                color = accent,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.19f, cy - h * 0.08f),
                size = Size(w * 0.38f, h * 0.14f),
                style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = secondary,
                topLeft = Offset(cx - w * 0.05f, cy + h * 0.02f),
                size = Size(w * 0.09f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
        }
        EquipmentSlot.BACK -> {
            if ("CAPE" in item.compatibilityTags || "WINGS" in item.compatibilityTags) {
                val wingPath = Path().apply {
                    moveTo(cx + w * 0.08f, cy - h * 0.10f)
                    quadraticTo(cx - w * 0.24f, cy - h * 0.16f, cx - w * 0.20f, cy + h * 0.14f)
                    quadraticTo(cx - w * 0.04f, cy + h * 0.18f, cx + w * 0.10f, cy + h * 0.08f)
                    close()
                }
                drawPath(wingPath, brush = Brush.linearGradient(listOf(accent, secondary)))
                drawPath(wingPath, color = strokeColor, style = Stroke(width = w * 0.014f))
            } else {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - w * 0.13f, cy - h * 0.14f),
                    size = Size(w * 0.22f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(cx - w * 0.13f, cy - h * 0.14f),
                    size = Size(w * 0.22f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = Stroke(width = w * 0.014f)
                )
            }
        }
        EquipmentSlot.HANDHELD -> {
            drawLine(
                color = strokeColor,
                start = Offset(cx, cy + h * 0.10f),
                end = Offset(cx + w * 0.05f, cy - h * 0.08f),
                strokeWidth = w * 0.026f,
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, accent)),
                radius = w * 0.055f,
                center = Offset(cx + w * 0.055f, cy - h * 0.095f)
            )
            drawCircle(
                color = secondary,
                radius = w * 0.055f,
                center = Offset(cx + w * 0.055f, cy - h * 0.095f),
                style = Stroke(width = w * 0.012f)
            )
        }
        EquipmentSlot.BODY_ACCESSORY -> {
            drawArc(
                color = accent,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.24f, cy - h * 0.04f),
                size = Size(w * 0.48f, h * 0.12f),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
            )
            drawCircle(color = secondary, radius = w * 0.042f, center = Offset(cx, cy + h * 0.075f))
            drawCircle(color = strokeColor, radius = w * 0.042f, center = Offset(cx, cy + h * 0.075f), style = Stroke(width = w * 0.010f))
        }
        EquipmentSlot.AURA -> {
            val baseR = minOf(w, h) * 0.46f
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.30f), secondary.copy(alpha = 0.08f), Color.Transparent)),
                radius = baseR,
                center = Offset(cx, cy)
            )
            if (!reduceMotion) {
                for (i in 0 until 6) {
                    val angle = (rig.phase * 2.0 * PI) + (i * PI / 3.0)
                    val px = cx + (baseR * 0.92f * cos(angle)).toFloat()
                    val py = cy + (baseR * 0.92f * sin(angle)).toFloat()
                    drawCircle(color = accent.copy(alpha = 0.72f), radius = w * 0.025f, center = Offset(px, py))
                }
            }
        }
        EquipmentSlot.TRAIL -> {
            val trailR = w * 0.36f
            drawOval(
                brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), secondary.copy(alpha = 0.25f), Color.Transparent)),
                topLeft = Offset(cx - trailR * 0.7f, cy - h * 0.06f),
                size = Size(trailR * 1.4f, h * 0.09f)
            )
        }
        EquipmentSlot.EMOTE -> {
            drawCircle(color = Color.White.copy(alpha = 0.92f), radius = w * 0.095f, center = Offset(cx, cy))
            drawCircle(color = accent, radius = w * 0.095f, center = Offset(cx, cy), style = Stroke(width = w * 0.015f))
            drawCircle(color = accent, radius = w * 0.042f, center = Offset(cx, cy))
        }
        else -> Unit
    }
}
