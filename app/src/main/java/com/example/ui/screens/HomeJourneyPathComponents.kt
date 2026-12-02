package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.JourneyNodeType
import com.example.domain.model.JourneyPathNode
import com.example.domain.model.JourneyUnitSection
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.darkenColor
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppTheme
import kotlin.math.sin

@Composable
internal fun JourneyUnitHeaderBanner(
    unit: JourneyUnitSection,
    isThai: Boolean,
    onOpenGuidebook: (JourneyUnitSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = AppTheme.colors
    val rawAccent = Color(unit.accentColorHex)
    val bannerColor = if (unit.isUnlocked) rawAccent else c.surfaceSecondary
    val lipColor = if (unit.isUnlocked) darkenColor(rawAccent, 0.24f) else c.border
    val onBanner = if (unit.isUnlocked) Color.White else c.textSecondary
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (unit.isUnlocked) 5.dp else 1.dp, shape = shape)
            .clip(shape)
            .background(lipColor, shape)
            .padding(bottom = 4.dp)
            .testTag("journey_unit_header_${unit.cefrLevel}")
    ) {
        Surface(
            shape = shape,
            color = bannerColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = s.format(
                            "journey_section_unit",
                            "sec" to unit.sectionNumber,
                            "unit" to unit.unitNumber
                        ) + " • ${unit.cefrLevel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = onBanner.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isThai) unit.titleTh else unit.titleEn,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = onBanner,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${unit.learnedWords}/${unit.totalWords} • ★ ${unit.starsEarned}/${unit.starsTotal}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = onBanner.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }

                Surface(
                    onClick = { onOpenGuidebook(unit) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (unit.isUnlocked) Color.Black.copy(alpha = 0.16f) else c.surface,
                    border = BorderStroke(1.5.dp, onBanner.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("journey_guidebook_${unit.cefrLevel}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = s.get("journey_guidebook_title"),
                            tint = onBanner,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun JourneySPathSectionBody(
    unit: JourneyUnitSection,
    activeNodeId: String?,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem>,
    motionQuality: MotionQuality,
    isThai: Boolean,
    onNodeClick: (JourneyPathNode, JourneyUnitSection) -> Unit,
    onChestClick: (JourneyPathNode) -> Unit,
    onMascotTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    val unitAccent = Color(unit.accentColorHex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Side full-body Chicken mascot stage positioned alongside the S-curve middle nodes
        if (unit.nodes.size >= 3) {
            Column(
                modifier = Modifier
                    .align(if (unit.unitNumber % 2 == 1) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 6.dp)
                    .alpha(if (unit.isUnlocked) 1f else 0.50f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VocabloomAnimatedMascot(
                    animationState = when {
                        !unit.isUnlocked -> MascotAnimationState.SLEEP
                        unit.starsEarned >= unit.starsTotal && unit.starsTotal > 0 -> MascotAnimationState.CELEBRATE
                        else -> MascotAnimationState.IDLE
                    },
                    equippedCosmetics = equippedCosmetics,
                    motionQuality = motionQuality,
                    size = 108.dp,
                    showStateBadge = false,
                    stageMode = MascotStageMode.FULL_BODY_STAGE,
                    onTap = onMascotTap,
                    modifier = Modifier.testTag("journey_unit_mascot_${unit.cefrLevel}")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val unitStarRating = when {
                        unit.starsTotal <= 0 -> 0
                        unit.starsEarned >= unit.starsTotal -> 3
                        unit.starsEarned >= (unit.starsTotal * 2) / 3 -> 2
                        unit.starsEarned > 0 -> 1
                        else -> 0
                    }
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (idx < unitStarRating) c.warning else c.border,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            unit.nodes.forEachIndexed { idx, node ->
                val waveSign = if (unit.unitNumber % 2 == 1) -1f else 1f
                val waveOffsetDp = (sin(idx * 1.12) * 56.0 * waveSign).dp
                val isActive = node.nodeId == activeNodeId && node.status != JourneyNodeStatus.LOCKED

                Box(
                    modifier = Modifier.offset(x = waveOffsetDp),
                    contentAlignment = Alignment.Center
                ) {
                    if (node.type == JourneyNodeType.TREASURE_CHEST) {
                        JourneyTreasureChestNode(
                            node = node,
                            accentColor = unitAccent,
                            onClick = { onChestClick(node) }
                        )
                    } else {
                        JourneyLessonCircleNode(
                            node = node,
                            unitAccent = unitAccent,
                            isActive = isActive,
                            isThai = isThai,
                            onClick = { onNodeClick(node, unit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JourneyLessonCircleNode(
    node: JourneyPathNode,
    unitAccent: Color,
    isActive: Boolean,
    isThai: Boolean,
    onClick: () -> Unit
) {
    val s = appStrings()
    val c = AppTheme.colors
    val isLocked = node.status == JourneyNodeStatus.LOCKED
    val isCompleted = node.status == JourneyNodeStatus.COMPLETED || node.status == JourneyNodeStatus.MASTERED
    val isMastered = node.status == JourneyNodeStatus.MASTERED

    val circleColor = when {
        isLocked -> c.surfaceSecondary
        isMastered -> c.warning
        else -> unitAccent
    }
    val lipColor = when {
        isLocked -> c.border
        isMastered -> darkenColor(c.warning, 0.25f)
        else -> darkenColor(unitAccent, 0.25f)
    }
    val iconTint = if (isLocked) c.textSecondary else Color.White

    val nodeIcon = when (node.type) {
        JourneyNodeType.VOCAB_INTRO, JourneyNodeType.FLASHCARDS -> Icons.Rounded.Style
        JourneyNodeType.QUIZ -> Icons.Rounded.Quiz
        JourneyNodeType.PRONUNCIATION -> Icons.Rounded.GraphicEq
        JourneyNodeType.SRS_REVIEW -> Icons.Rounded.Replay
        JourneyNodeType.BOSS_CHALLENGE -> Icons.Rounded.EmojiEvents
        JourneyNodeType.TREASURE_CHEST -> Icons.Rounded.CardGiftcard
    }

    val pulseTransition = rememberInfiniteTransition(label = "activeNodePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isActive) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.surfaceElevated,
                border = BorderStroke(1.5.dp, unitAccent),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("journey_active_start_pill")
            ) {
                Text(
                    text = s.get("journey_start_pill"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = unitAccent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(88.dp)
        ) {
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(4.dp, unitAccent.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                ) {}
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(elevation = if (isLocked) 1.dp else 5.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(lipColor, CircleShape)
                    .padding(bottom = 5.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = circleColor,
                    border = if (isCompleted) BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)) else null,
                    modifier = Modifier
                        .size(72.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isLocked, onClick = onClick)
                        .testTag("journey_node_${node.nodeId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLocked) Icons.Rounded.Lock else nodeIcon,
                            contentDescription = if (isThai) node.titleTh else node.titleEn,
                            tint = iconTint,
                            modifier = Modifier.size(30.dp)
                        )
                        if (isCompleted) {
                            Surface(
                                shape = CircleShape,
                                color = c.success,
                                border = BorderStroke(1.5.dp, Color.White),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isCompleted && node.starsEarned > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(3) { starIdx ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (starIdx < node.starsEarned) c.warning else c.border,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun JourneyTreasureChestNode(
    node: JourneyPathNode,
    accentColor: Color,
    onClick: () -> Unit
) {
    val s = appStrings()
    val c = AppTheme.colors
    val isLocked = node.status == JourneyNodeStatus.LOCKED
    val isClaimed = node.chestClaimed
    val bgColor = when {
        isLocked -> c.surfaceSecondary
        isClaimed -> c.successContainer
        else -> c.warning
    }
    val lipColor = when {
        isLocked -> c.border
        isClaimed -> darkenColor(c.success, 0.2f)
        else -> darkenColor(c.warning, 0.25f)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = 78.dp, height = 64.dp)
                .shadow(elevation = if (isLocked || isClaimed) 1.dp else 5.dp, shape = RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(lipColor, RoundedCornerShape(18.dp))
                .padding(bottom = 5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, if (isClaimed) c.success else Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !isLocked && !isClaimed, onClick = onClick)
                    .testTag("journey_chest_${node.nodeId}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            isLocked -> Icons.Rounded.Lock
                            isClaimed -> Icons.Rounded.Check
                            else -> Icons.Rounded.CardGiftcard
                        },
                        contentDescription = node.titleEn,
                        tint = when {
                            isLocked -> c.textSecondary
                            isClaimed -> c.onSuccessContainer
                            else -> Color.White
                        },
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        if (isClaimed) {
            Text(
                text = s.get("journey_chest_claimed_label"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = c.success
            )
        }
    }
}

@Composable
internal fun JourneyNodeIntroDialog(
    node: JourneyPathNode,
    unit: JourneyUnitSection,
    isThai: Boolean,
    onStartNode: (JourneyPathNode) -> Unit,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = AppTheme.colors
    val accent = Color(unit.accentColorHex)
    val isDone = node.status == JourneyNodeStatus.COMPLETED || node.status == JourneyNodeStatus.MASTERED

    ClayDialog(
        onDismissRequest = onDismiss,
        title = if (isThai) node.titleTh else node.titleEn,
        icon = {
            Surface(
                shape = CircleShape,
                color = accent,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (node.type) {
                            JourneyNodeType.QUIZ -> Icons.Rounded.Quiz
                            JourneyNodeType.PRONUNCIATION -> Icons.Rounded.Headphones
                            JourneyNodeType.SRS_REVIEW -> Icons.Rounded.Replay
                            JourneyNodeType.BOSS_CHALLENGE -> Icons.Rounded.EmojiEvents
                            else -> Icons.Rounded.Style
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        confirmButton = {
            ClayButton(
                text = if (isDone) s.get("journey_node_practice_again_cta") else s.get("journey_node_start_cta"),
                onClick = { onStartNode(node) },
                style = ClayButtonStyle.PRIMARY,
                containerColorOverride = accent,
                contentColorOverride = Color.White,
                minHeight = 50.dp,
                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
                modifier = Modifier.testTag("journey_node_launch_button")
            )
        },
        dismissButton = {
            ClayButton(
                text = s.get("common_close"),
                onClick = onDismiss,
                style = ClayButtonStyle.OUTLINE,
                minHeight = 48.dp
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = c.primaryContainer
            ) {
                Text(
                    text = "${unit.cefrLevel} • ${if (isThai) unit.titleTh else unit.titleEn}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = if (isThai) node.subtitleTh else node.subtitleEn,
                style = MaterialTheme.typography.bodyLarge,
                color = c.textSecondary
            )
            if (isDone) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (idx < node.starsEarned) c.warning else c.border,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${node.bestScorePercent}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JourneyGuidebookDialog(
    unit: JourneyUnitSection,
    isThai: Boolean,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val c = AppTheme.colors
    val accent = Color(unit.accentColorHex)

    ClayDialog(
        onDismissRequest = onDismiss,
        title = "${s.get("journey_guidebook_title")} • ${unit.cefrLevel}",
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_close"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 48.dp,
                modifier = Modifier.testTag("journey_guidebook_close_button")
            )
        }
    ) {
        Column(
            modifier = Modifier.testTag("journey_guidebook_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isThai) unit.titleTh else unit.titleEn,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            Text(
                text = if (isThai) unit.guidebookSummaryTh else unit.guidebookSummaryEn,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
            ClayElevatedCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${unit.learnedWords}/${unit.totalWords}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = "★ ${unit.starsEarned}/${unit.starsTotal}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.warning
                        )
                    }
                    ClayProgressBar(
                        progress = if (unit.totalWords > 0) unit.learnedWords.toFloat() / unit.totalWords.toFloat() else 0f,
                        height = 8.dp,
                        fillColor = accent
                    )
                }
            }
            if (unit.keyWordHints.isNotEmpty()) {
                Text(
                    text = s.get("journey_guidebook_keywords"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    unit.keyWordHints.forEach { word ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.surfaceSecondary,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
