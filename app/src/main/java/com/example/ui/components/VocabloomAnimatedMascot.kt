package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.graphics.GraphicsShaderCompat
import com.example.data.mascot.rememberMascotAssetImage
import com.example.domain.logic.CharacterAnimationEngine
import com.example.domain.logic.CharacterRig
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.PooledParticleRingBuffer
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CharacterLayerId
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotMood
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.theme.ClayTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColorOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun mascotMoodToAnimationState(
    mood: MascotMood,
    customPoseName: String? = null
): MascotAnimationState {
    val poseMatch = customPoseName?.let { raw ->
        MascotAnimationState.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
    if (poseMatch != null && mood == MascotMood.HAPPY) return poseMatch
    return when (mood) {
        MascotMood.CELEBRATING -> MascotAnimationState.CELEBRATE
        MascotMood.SLEEPY -> MascotAnimationState.SLEEP
        MascotMood.HAPPY -> MascotAnimationState.HAPPY
    }
}

@Composable
fun VocabloomAnimatedMascot(
    animationState: MascotAnimationState = MascotAnimationState.HAPPY,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    size: Dp = 84.dp,
    onTap: (() -> Unit)? = null,
    listenToReactionBus: Boolean = false,
    showStateBadge: Boolean = true,
    stageMode: MascotStageMode = MascotStageMode.CIRCULAR_BADGE,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    var tapBounce by remember { mutableStateOf(false) }

    val animEngine = remember { CharacterAnimationEngine(animationState) }
    var activeState by remember(animationState) { mutableStateOf(animationState) }

    LaunchedEffect(animationState) {
        animEngine.setBaseState(animationState)
        activeState = animEngine.tick()
    }

    LaunchedEffect(listenToReactionBus) {
        if (listenToReactionBus) {
            MascotReactionBus.events.collect { event ->
                activeState = animEngine.triggerReaction(event.state, event.timestampMs)
            }
        }
    }

    LaunchedEffect(activeState, animationState) {
        if (activeState != animationState) {
            delay(260L)
            activeState = animEngine.tick()
        }
    }

    LaunchedEffect(tapBounce) {
        if (tapBounce) {
            activeState = animEngine.triggerReaction(MascotAnimationState.WAVE)
            delay(320L)
            tapBounce = false
        }
    }

    val reduceMotion = motionQuality == MotionQuality.REDUCE_MOTION
    val particleBuffer = remember { PooledParticleRingBuffer(maxCapacity = 24) }

    val cycleDurationMs = when (activeState) {
        MascotAnimationState.CELEBRATE,
        MascotAnimationState.LEVEL_UP,
        MascotAnimationState.RANK_UP -> 1150
        MascotAnimationState.WALKING,
        MascotAnimationState.DANCE -> 950
        MascotAnimationState.JUMP -> 900
        MascotAnimationState.SLEEP -> 3200
        else -> 2200
    }

    // Hold State<Float> without `by` delegation so reading `.value` stays strictly inside DrawScope
    // (eliminates 60fps Composable recomposition & RenderNode invalidation churn on Adreno/Mali/PowerVR).
    val infinite = rememberInfiniteTransition(label = "mascotAnim")
    val phaseState: State<Float> = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val targetScale = when {
        tapBounce && !reduceMotion -> 1.09f
        activeState == MascotAnimationState.LEVEL_UP || activeState == MascotAnimationState.RANK_UP -> 1.06f
        activeState == MascotAnimationState.CORRECT -> 1.04f
        activeState == MascotAnimationState.SAD -> 0.96f
        else -> 1f
    }
    val scaleState: State<Float> = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tapScale"
    )

    val frameItem = equippedCosmetics[EquipmentSlot.PROFILE_FRAME]
    val auraItem = equippedCosmetics[EquipmentSlot.AURA] ?: equippedCosmetics[EquipmentSlot.TRAIL]
    val outfitItem = equippedCosmetics[EquipmentSlot.OUTFIT]

    // Request target-sized textures matching stage mode & active GPU profile
    val targetLayerDimPx = if (stageMode == MascotStageMode.FULL_BODY_STAGE) {
        gfx.maxMascotLayerDimPx
    } else {
        gfx.maxThumbnailDimPx.coerceAtLeast(192).coerceAtMost(gfx.maxMascotLayerDimPx)
    }

    val torsoHeadBitmap = rememberMascotAssetImage("character/base/part_torso_head.png", targetLayerDimPx)
    val leftWingBitmap = rememberMascotAssetImage("character/base/part_left_wing.png", targetLayerDimPx)
    val rightWingBitmap = rememberMascotAssetImage("character/base/part_right_wing.png", targetLayerDimPx)
    val feetBitmap = rememberMascotAssetImage("character/base/part_feet.png", targetLayerDimPx)
    val blinkEyesBitmap = rememberMascotAssetImage("character/base/part_eyes_blink.png", targetLayerDimPx)
    val baseCleanBitmap = rememberMascotAssetImage("character/base/base_clean.png", targetLayerDimPx)

    val renderStack = remember(equippedCosmetics) {
        EquipmentCompatibilityService.buildSortedRenderStack(equippedCosmetics)
    }
    val hideLeaf = remember(equippedCosmetics) {
        EquipmentCompatibilityService.shouldHideLeafSprout(equippedCosmetics)
    }

    val equippedBitmaps = remember(renderStack) {
        HashMap<EquipmentSlot, ImageBitmap?>(renderStack.size)
    }
    for (entry in renderStack) {
        val slot = entry.slot ?: continue
        val item = entry.item ?: continue
        val resolvedPath = if (item.productionStatus.hasVerifiedRasterAsset()) {
            item.assetReference
        } else null
        equippedBitmaps[slot] = if (resolvedPath != null) {
            rememberMascotAssetImage(resolvedPath, targetLayerDimPx)
        } else null
    }

    val ringColor = when {
        frameItem != null -> parseHexColorOrDefault(frameItem.accentHex, c.primary)
        activeState == MascotAnimationState.CELEBRATE ||
            activeState == MascotAnimationState.LEVEL_UP ||
            activeState == MascotAnimationState.RANK_UP -> c.warning
        activeState == MascotAnimationState.CORRECT -> c.success
        activeState == MascotAnimationState.WRONG -> c.error
        activeState == MascotAnimationState.SLEEP -> c.secondary
        else -> c.primary
    }
    val auraColor = parseHexColorOrDefault(auraItem?.accentHex, ringColor)
    val bgTint = outfitItem?.let { parseHexColorOrDefault(it.secondaryHex, c.surfaceElevated).copy(alpha = 0.25f) }
        ?: c.surfaceElevated

    val hasResolvedBase = torsoHeadBitmap != null || baseCleanBitmap != null
    val tapModifier = remember(onTap) {
        if (onTap != null) {
            Modifier.clickable {
                tapBounce = true
                onTap()
            }
        } else {
            Modifier
        }
    }

    val stageContent: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!hasResolvedBase) {
                Image(
                    painter = painterResource(id = R.drawable.img_game_mascot),
                    contentDescription = stringResource(id = R.string.cd_mascot),
                    contentScale = if (stageMode == MascotStageMode.FULL_BODY_STAGE) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(
                        when (activeState) {
                            MascotAnimationState.SLEEP -> 0.88f
                            MascotAnimationState.SAD -> 0.92f
                            else -> 1f
                        }
                    )
            ) {
                val effectivePhase = if (reduceMotion) {
                    0.15f
                } else {
                    GraphicsShaderCompat.quantizeAnimationPhase(
                        rawPhase = phaseState.value,
                        stepFps = gfx.stepAnimationFps,
                        cycleDurationMs = cycleDurationMs
                    )
                }

                val w = this.size.width
                val h = this.size.height
                val rig = CharacterRig.solve(
                    state = activeState,
                    phase = effectivePhase,
                    canvasWidth = w,
                    canvasHeight = h,
                    motionQuality = motionQuality
                )

                val shadowW = w * (if (stageMode == MascotStageMode.FULL_BODY_STAGE) 0.50f else 0.44f) * rig.shadowScale
                val shadowH = h * (if (stageMode == MascotStageMode.FULL_BODY_STAGE) 0.095f else 0.085f) * rig.shadowScale
                val shadowAlpha = if (stageMode == MascotStageMode.FULL_BODY_STAGE) 0.22f else 0.14f
                drawOval(
                    color = Color.Black.copy(alpha = shadowAlpha),
                    topLeft = Offset(w * 0.5f - shadowW * 0.5f, h * 0.89f - shadowH * 0.5f),
                    size = Size(shadowW, shadowH)
                )

                if (hasResolvedBase) {
                    for (entry in renderStack) {
                        when {
                            entry.layerId == CharacterLayerId.WINGS_BASE || entry.layerId == CharacterLayerId.ARMS_BASE -> {
                                drawModularWings(
                                    leftWing = leftWingBitmap,
                                    rightWing = rightWingBitmap,
                                    rig = rig,
                                    alpha = 1f
                                )
                            }
                            entry.layerId == CharacterLayerId.BODY_BASE -> {
                                drawModularBodyAndHead(
                                    torsoHead = torsoHeadBitmap,
                                    feetPart = feetBitmap,
                                    blinkEyesPart = blinkEyesBitmap,
                                    baseCleanFallback = baseCleanBitmap,
                                    rig = rig,
                                    alpha = 1f
                                )
                            }
                            entry.slot != null -> {
                                if (hideLeaf && entry.slot == EquipmentSlot.HEADWEAR && entry.item?.itemId == CharacterIdentity.DEFAULT_HEADWEAR_ID) {
                                    continue
                                }
                                drawRigAnchoredCosmeticLayer(
                                    entry = entry,
                                    anchor = rig.anchor(entry.anchorId),
                                    rig = rig,
                                    assetBitmap = equippedBitmaps[entry.slot],
                                    reduceMotion = reduceMotion,
                                    fallbackPrimary = c.primary,
                                    fallbackSecondary = c.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val outerBoxSize = if (stageMode == MascotStageMode.FULL_BODY_STAGE) size else size + 14.dp
    Box(
        modifier = modifier.size(outerBoxSize),
        contentAlignment = Alignment.Center
    ) {
        // 1. Outer Aura Glow & Pooled Particle Ring (draw-phase only)
        val hasAuraOrBurst = auraItem != null ||
            activeState == MascotAnimationState.LEVEL_UP ||
            activeState == MascotAnimationState.RANK_UP ||
            activeState == MascotAnimationState.CELEBRATE
        if (hasAuraOrBurst && (gfx.enableOuterAuraGlow || gfx.maxParticles > 0)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val effectivePhase = if (reduceMotion) {
                    0.15f
                } else {
                    GraphicsShaderCompat.quantizeAnimationPhase(
                        rawPhase = phaseState.value,
                        stepFps = gfx.stepAnimationFps,
                        cycleDurationMs = cycleDurationMs
                    )
                }
                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val baseR = minOf(this.size.width, this.size.height) * 0.44f

                if (gfx.enableOuterAuraGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(auraColor.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = baseR * 1.18f
                        ),
                        radius = baseR * 1.18f,
                        center = Offset(cx, cy)
                    )
                }

                val requestedParticles = when {
                    activeState == MascotAnimationState.RANK_UP -> 12
                    activeState == MascotAnimationState.LEVEL_UP -> 10
                    activeState == MascotAnimationState.CELEBRATE -> 8
                    auraItem != null -> 6
                    else -> 0
                }.coerceAtMost(gfx.maxParticles)

                if (requestedParticles > 0) {
                    val particles = particleBuffer.activeParticlesFor(motionQuality, requestedParticles)
                    val rotOffset = effectivePhase * 2.0 * PI
                    for (p in particles) {
                        val angle = p.angleRad + rotOffset
                        val px = cx + (baseR * p.radiusScale * cos(angle)).toFloat()
                        val py = cy + (baseR * p.radiusScale * sin(angle)).toFloat()
                        drawCircle(
                            color = auraColor.copy(alpha = p.alpha),
                            radius = this.size.minDimension * p.sizeRatio,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // 2. Main Layered Character Stage
        if (stageMode == MascotStageMode.FULL_BODY_STAGE) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        val s = scaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .then(tapModifier)
            ) {
                stageContent()
            }
        } else {
            val badgeShadowModifier = if (gfx.enableHardwareShadows) {
                Modifier.shadow(
                    elevation = 7.dp,
                    shape = CircleShape,
                    ambientColor = c.ambientShadow,
                    spotColor = c.ambientShadow
                )
            } else {
                Modifier
            }
            Surface(
                shape = CircleShape,
                color = bgTint,
                border = BorderStroke(if (frameItem != null) 3.5.dp else 2.5.dp, ringColor.copy(alpha = 0.88f)),
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        val s = scaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .then(badgeShadowModifier)
                    .clip(CircleShape)
                    .then(tapModifier)
            ) {
                stageContent()
            }
        }

        // 3. State / Mood Indicator Badge
        if (showStateBadge) {
            val stateBadgeIcon = when (activeState) {
                MascotAnimationState.CELEBRATE,
                MascotAnimationState.LEVEL_UP,
                MascotAnimationState.RANK_UP -> Icons.Rounded.EmojiEvents
                MascotAnimationState.SLEEP -> Icons.Rounded.Bedtime
                MascotAnimationState.THINKING -> Icons.Rounded.Psychology
                MascotAnimationState.READING -> Icons.AutoMirrored.Rounded.MenuBook
                MascotAnimationState.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
                MascotAnimationState.WAVE -> Icons.Rounded.WavingHand
                MascotAnimationState.DANCE -> Icons.Rounded.MusicNote
                MascotAnimationState.CORRECT -> Icons.Rounded.Check
                MascotAnimationState.WRONG, MascotAnimationState.SAD -> Icons.Rounded.Close
                MascotAnimationState.SURPRISE, MascotAnimationState.JUMP -> Icons.Rounded.AutoAwesome
                else -> Icons.Rounded.Star
            }
            val badgeBg = when (activeState) {
                MascotAnimationState.CORRECT -> c.success
                MascotAnimationState.WRONG, MascotAnimationState.SAD -> c.error
                else -> ringColor
            }
            val miniShadow = if (gfx.enableHardwareShadows) {
                Modifier.shadow(3.dp, CircleShape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
            } else {
                Modifier
            }
            Surface(
                shape = CircleShape,
                color = badgeBg,
                border = BorderStroke(1.5.dp, c.surfaceElevated),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size((size * 0.28f).coerceIn(20.dp, 28.dp))
                    .then(miniShadow)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = stateBadgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((size * 0.15f).coerceIn(11.dp, 15.dp))
                    )
                }
            }
        }
    }
}
