package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.Accent
import com.example.domain.model.AppLanguage
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    selectedLanguage: AppLanguage = AppLanguage.THAI,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onStartPlaying: (Accent, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    var selectedAccent by remember { mutableStateOf(Accent.US) }
    var dailyGoal by remember { mutableIntStateOf(10) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        c.primaryContainer.copy(alpha = if (c.isDark) 0.35f else 0.58f),
                        c.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Full-body animated Chicken Mascot stage + speech pill
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.surfaceElevated,
                border = BorderStroke(1.5.dp, c.primary.copy(alpha = 0.40f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.get("splash_tagline"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                }
            }

            VocabloomAnimatedMascot(
                animationState = MascotAnimationState.WAVE,
                motionQuality = MotionQuality.NORMAL,
                size = 156.dp,
                showStateBadge = false,
                stageMode = MascotStageMode.FULL_BODY_STAGE
            )

            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp
                ),
                color = c.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("welcome_app_title")
            )

            Text(
                text = s.get("welcome_title"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
                textAlign = TextAlign.Center
            )

            // Course Overview Metrics Row (Duolingo onboarding style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCard(
                    containerColor = c.surface,
                    borderColor = c.success.copy(alpha = 0.40f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.successContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = c.onSuccessContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = s.get("welcome_overview_words"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                    }
                }
                ClayCard(
                    containerColor = c.surface,
                    borderColor = c.secondary.copy(alpha = 0.40f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.secondaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = c.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = s.get("welcome_overview_sentences"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                    }
                }
            }

            Text(
                text = s.get("welcome_course_overview"),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center
            )

            // Quick Preferences Selector Card
            ClayElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = s.get("welcome_language_label"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            ClayFilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = lang.nativeLabel,
                                selectedColor = c.primary,
                                selectedContainerColor = c.primaryContainer,
                                selectedContentColor = c.onPrimaryContainer,
                                modifier = Modifier.testTag("welcome_lang_${lang.code}")
                            )
                        }
                    }

                    Text(
                        text = s.get("welcome_accent_label"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Accent.entries.forEach { accent ->
                            ClayFilterChip(
                                selected = selectedAccent == accent,
                                onClick = { selectedAccent = accent },
                                label = if (accent == Accent.UK) s.get("accent_uk_full") else s.get("accent_us_full"),
                                selectedColor = c.success,
                                selectedContainerColor = c.successContainer,
                                selectedContentColor = c.onSuccessContainer,
                                modifier = Modifier.testTag("welcome_accent_${accent.code}")
                            )
                        }
                    }

                    Text(
                        text = s.get("welcome_goal_label"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 20).forEach { goal ->
                            ClayFilterChip(
                                selected = dailyGoal == goal,
                                onClick = { dailyGoal = goal },
                                label = s.format("welcome_cards_unit", "count" to goal),
                                modifier = Modifier.testTag("welcome_goal_$goal")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            ClayButton(
                text = s.get("welcome_start_cta"),
                onClick = { onStartPlaying(selectedAccent, dailyGoal) },
                style = ClayButtonStyle.PRIMARY,
                minHeight = 56.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_start_button"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = c.onPrimary
                    )
                }
            )
        }
    }
}
