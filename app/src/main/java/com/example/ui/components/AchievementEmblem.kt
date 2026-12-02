package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.Achievement
import com.example.domain.model.AchievementCategory
import com.example.domain.model.AchievementTier
import com.example.domain.model.EmblemShape
import com.example.domain.model.MascotMood
import com.example.ui.theme.ClayColors
import com.example.ui.theme.ClayTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VocabloomMascotAvatar(
    mood: MascotMood,
    size: Dp = 74.dp,
    onClick: (() -> Unit)? = null,
    equippedCosmetics: Map<com.example.domain.model.EquipmentSlot, com.example.domain.model.CosmeticItem> = emptyMap(),
    motionQuality: com.example.domain.model.MotionQuality = com.example.domain.model.MotionQuality.NORMAL,
    customPose: String? = null,
    overrideAnimationState: com.example.domain.model.MascotAnimationState? = null,
    modifier: Modifier = Modifier
) {
    val resolvedState = overrideAnimationState ?: mascotMoodToAnimationState(mood, customPose)
    VocabloomAnimatedMascot(
        animationState = resolvedState,
        equippedCosmetics = equippedCosmetics,
        motionQuality = motionQuality,
        size = size,
        onTap = onClick,
        modifier = modifier
    )
}

@Composable
fun AchievementEmblem(
    achievement: Achievement,
    size: Dp = 58.dp,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val palette = emblemPaletteFor(c, achievement.category, achievement.tier, achievement.emblemSeed)
    val unlocked = achievement.isUnlocked
    val iconVector = achievementIconFor(achievement.badgeIcon)

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (unlocked) 1f else 0.52f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.45f

            val fillBrush = Brush.linearGradient(
                colors = listOf(palette.first, palette.second),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            val rimColor = palette.third
            val highlightStroke = Color.White.copy(alpha = if (c.isDark) 0.25f else 0.40f)

            when (achievement.emblemShape) {
                EmblemShape.CIRCLE -> {
                    drawCircle(brush = fillBrush, radius = r, center = Offset(cx, cy))
                    drawCircle(color = rimColor, radius = r, center = Offset(cx, cy), style = Stroke(width = w * 0.06f))
                    drawCircle(color = highlightStroke, radius = r * 0.78f, center = Offset(cx, cy), style = Stroke(width = w * 0.025f))
                }
                EmblemShape.HEXAGON -> {
                    val path = polygonPath(cx, cy, r, 6, rotationOffsetDeg = -30f)
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.06f))
                }
                EmblemShape.DIAMOND -> {
                    val path = polygonPath(cx, cy, r * 1.04f, 4, rotationOffsetDeg = 0f)
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.06f))
                }
                EmblemShape.SHIELD -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r * 0.98f)
                        lineTo(cx + r * 0.88f, cy - r * 0.65f)
                        lineTo(cx + r * 0.78f, cy + r * 0.22f)
                        quadraticTo(cx + r * 0.42f, cy + r * 0.85f, cx, cy + r.times(1.02f))
                        quadraticTo(cx - r * 0.42f, cy + r * 0.85f, cx - r * 0.78f, cy + r * 0.22f)
                        lineTo(cx - r * 0.88f, cy - r * 0.65f)
                        close()
                    }
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.06f))
                }
                EmblemShape.STAR_BURST -> {
                    val points = 10 + (achievement.emblemSeed % 3) * 2
                    val path = starPath(cx, cy, r * 1.02f, r * 0.72f, points)
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.045f))
                }
                EmblemShape.CROWN_CREST -> {
                    val path = polygonPath(cx, cy, r, 8, rotationOffsetDeg = 22.5f)
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.06f))
                    drawLine(
                        color = highlightStroke,
                        start = Offset(cx - r * 0.45f, cy - r * 0.52f),
                        end = Offset(cx + r * 0.45f, cy - r * 0.52f),
                        strokeWidth = w * 0.045f,
                        cap = StrokeCap.Round
                    )
                }
                EmblemShape.ROSETTE -> {
                    val path = starPath(cx, cy, r, r * 0.82f, 12)
                    drawPath(path, brush = fillBrush)
                    drawCircle(color = rimColor, radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))
                }
                EmblemShape.BANNER -> {
                    val path = Path().apply {
                        moveTo(cx - r * 0.82f, cy - r * 0.86f)
                        lineTo(cx + r * 0.82f, cy - r * 0.86f)
                        lineTo(cx + r * 0.82f, cy + r * 0.92f)
                        lineTo(cx, cy + r * 0.56f)
                        lineTo(cx - r * 0.82f, cy + r * 0.92f)
                        close()
                    }
                    drawPath(path, brush = fillBrush)
                    drawPath(path, color = rimColor, style = Stroke(width = w * 0.055f))
                }
            }

            val motifCount = 3 + (achievement.emblemSeed % 4)
            val baseAngle = (achievement.emblemSeed * 37) % 360
            for (i in 0 until motifCount) {
                val rad = ((baseAngle + (360f / motifCount) * i) * PI / 180.0)
                val px = cx + (r * 0.64f * cos(rad)).toFloat()
                val py = cy + (r * 0.64f * sin(rad)).toFloat()
                drawCircle(
                    color = highlightStroke,
                    radius = w * 0.032f,
                    center = Offset(px, py)
                )
            }
        }

        Icon(
            imageVector = if (unlocked) iconVector else Icons.Rounded.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

private fun polygonPath(cx: Float, cy: Float, radius: Float, sides: Int, rotationOffsetDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val angleRad = ((rotationOffsetDeg + i * (360f / sides)) * PI / 180.0)
        val x = cx + (radius * cos(angleRad)).toFloat()
        val y = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun starPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val step = PI / points
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + i * step
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun emblemPaletteFor(
    c: ClayColors,
    category: AchievementCategory,
    tier: AchievementTier,
    seed: Int
): Triple<Color, Color, Color> {
    val categoryHueShift = (seed % 3) * 0.08f
    val base = when (category) {
        AchievementCategory.VOCABULARY -> c.primary
        AchievementCategory.QUIZ -> c.secondary
        AchievementCategory.STREAK -> c.primaryPressed
        AchievementCategory.PRONUNCIATION -> c.success
        AchievementCategory.SRS -> c.emblemSapphire
        AchievementCategory.WORDBOOKS -> Color(0xFFEC4899)
        AchievementCategory.CEFR -> c.successPressed
        AchievementCategory.GRAMMAR -> Color(0xFF6366F1)
        AchievementCategory.COLLECTION -> c.error
        AchievementCategory.LEVEL_COINS -> c.emblemGold
        AchievementCategory.SOUND_ACADEMY -> c.success
    }
    val tierRim = when (tier) {
        AchievementTier.BRONZE -> c.emblemBronze
        AchievementTier.SILVER -> c.emblemSilver
        AchievementTier.GOLD -> c.emblemGold
        AchievementTier.EMERALD -> c.success
        AchievementTier.SAPPHIRE -> c.emblemSapphire
        AchievementTier.MYTHIC -> c.emblemMythic
    }
    val secondary = Color(
        red = (base.red * (0.72f - categoryHueShift) + tierRim.red * (0.28f + categoryHueShift)).coerceIn(0f, 1f),
        green = (base.green * (0.72f - categoryHueShift) + tierRim.green * (0.28f + categoryHueShift)).coerceIn(0f, 1f),
        blue = (base.blue * (0.72f - categoryHueShift) + tierRim.blue * (0.28f + categoryHueShift)).coerceIn(0f, 1f)
    )
    return Triple(base, secondary, tierRim)
}

private fun achievementIconFor(key: String): ImageVector = when (key) {
    "auto_awesome" -> Icons.Rounded.AutoAwesome
    "menu_book" -> Icons.AutoMirrored.Rounded.MenuBook
    "local_fire_department" -> Icons.Rounded.LocalFireDepartment
    "bolt" -> Icons.Rounded.Bolt
    "workspace_premium" -> Icons.Rounded.WorkspacePremium
    "favorite" -> Icons.Rounded.Favorite
    "style" -> Icons.Rounded.Style
    "star" -> Icons.Rounded.Star
    "quiz" -> Icons.Rounded.Quiz
    "emoji_events" -> Icons.Rounded.EmojiEvents
    "graphic_eq" -> Icons.Rounded.GraphicEq
    "psychology" -> Icons.Rounded.Psychology
    "verified" -> Icons.Rounded.Verified
    "auto_stories" -> Icons.Rounded.AutoStories
    "explore" -> Icons.Rounded.Explore
    "category" -> Icons.Rounded.Category
    "collections_bookmark" -> Icons.Rounded.CollectionsBookmark
    "monetization_on" -> Icons.Rounded.MonetizationOn
    "flag" -> Icons.Rounded.Flag
    else -> Icons.Rounded.EmojiEvents
}
