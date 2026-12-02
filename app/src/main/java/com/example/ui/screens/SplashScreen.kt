package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.designsystem.AppProgressBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isAppLoaded: Boolean,
    hasCompletedOnboarding: Boolean,
    onNavigateNext: (destinationIsHome: Boolean) -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    val s = appStrings()

    LaunchedEffect(isAppLoaded, hasCompletedOnboarding) {
        if (isAppLoaded) {
            delay(250L)
            onNavigateNext(hasCompletedOnboarding)
        }
    }

    val topBrush = if (c.isDark) c.backgroundSecondary else c.primary
    val bottomBrush = if (c.isDark) c.background else c.primaryPressed
    val titleColor = if (c.isDark) c.primary else Color.White
    val subtitleColor = if (c.isDark) c.textSecondary else Color.White.copy(alpha = 0.90f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topBrush, bottomBrush)
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VocabloomAnimatedMascot(
                animationState = if (isAppLoaded) MascotAnimationState.WAVE else MascotAnimationState.IDLE,
                equippedCosmetics = equippedCosmetics,
                motionQuality = motionQuality,
                size = 188.dp,
                showStateBadge = false,
                stageMode = MascotStageMode.FULL_BODY_STAGE,
                modifier = Modifier.testTag("splash_chicken_mascot")
            )
            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                ),
                color = titleColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("splash_brand_title")
            )
            Text(
                text = s.get("splash_tagline"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = subtitleColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isAppLoaded) s.get("splash_status_ready") else s.get("splash_status_loading"),
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            AppProgressBar(
                progress = if (isAppLoaded) 1f else 0.65f,
                height = 10.dp,
                fillColor = if (c.isDark) c.primary else Color.White,
                trackColor = if (c.isDark) c.surface else Color.White.copy(alpha = 0.28f),
                modifier = Modifier.width(196.dp)
            )
        }
    }
}
