package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.MascotAnimationState
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayActionTile
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppTheme
import com.example.ui.viewmodel.HomeUiState

@Composable
fun PlayHubScreen(
    state: HomeUiState,
    onPlayContinue: (String) -> Unit,
    onPlayFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSoundAcademy: () -> Unit,
    onOpenCustomPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = AppTheme.colors
    val profile = state.profile
    val stats = state.personalStats

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = s.get("play_hub_title"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.textPrimary
                    )
                    Text(
                        text = s.get("play_hub_subtitle"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VocabloomAnimatedMascot(
                    animationState = MascotAnimationState.HAPPY,
                    equippedCosmetics = state.equippedCosmetics,
                    motionQuality = state.settings.motionQuality,
                    size = 56.dp,
                    showStateBadge = false,
                    modifier = Modifier.testTag("play_hub_mascot")
                )
            }

            // Continue Learning Hero Card
            val isNewUser = (stats?.learnedWordsCount ?: 0) == 0 && (profile?.totalXp ?: 0) == 0
            val todayDone = (stats?.todayLearnedCount ?: 0) >= state.settings.dailyGoalCards
            val continueTargetRoute = when {
                isNewUser -> "flashcards"
                state.dueReviewCount > 0 -> "review"
                todayDone -> "quiz"
                else -> state.continueLearning.modeRoute
            }
            val continueTitle = if (isNewUser) s.get("home_continue_new_title") else s.get("home_continue_title")
            val continueSubtitle = when {
                isNewUser -> s.get("home_continue_new_sub")
                state.dueReviewCount > 0 -> s.format("home_continue_due_sub", "count" to state.dueReviewCount)
                todayDone -> s.get("home_continue_done_sub")
                else -> {
                    val modeLabel = when (state.continueLearning.modeRoute) {
                        "quiz" -> s.get("mode_quiz")
                        "pronunciation" -> s.get("mode_pronunciation")
                        "review" -> s.get("mode_review")
                        else -> s.get("mode_flashcards")
                    }
                    val detail = state.continueLearning.lastWordLemma
                        ?: state.continueLearning.wordbookId
                        ?: s.format(
                            "menu_entries_offline",
                            "count" to state.totalWordsCount,
                            "version" to (state.installedDataset?.version ?: "2.2.0")
                        )
                    s.format("home_continue_resume_sub", "mode" to modeLabel, "book" to detail)
                }
            }
            val continueCtaLabel = if (isNewUser) s.get("home_continue_start_cta") else s.get("home_continue_cta")

            ClayElevatedCard(
                containerColor = c.surfaceElevated,
                borderColor = c.primary.copy(alpha = 0.45f),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_continue_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = continueTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = continueSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ClayButton(
                        text = continueCtaLabel,
                        onClick = { onPlayContinue(continueTargetRoute) },
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 54.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_play_button"),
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

            // Featured Sound Academy Card ("แนะนำ" / "Recommended")
            ClayActionTile(
                onClick = onOpenSoundAcademy,
                containerColor = c.surfaceElevated,
                borderColor = c.secondary.copy(alpha = 0.55f),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("mode_sound_academy_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.secondaryContainer,
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.40f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = c.onSecondaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.get("mode_sound_academy"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = c.primaryContainer,
                                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("sound_academy_recommended_badge")
                            ) {
                                Text(
                                    text = s.get("sa_recommended_badge"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = s.get("mode_sound_academy_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2x2 Tactile Learning Modes Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameModeCard(
                        title = s.get("mode_flashcards"),
                        subtitle = s.get("mode_flashcards_sub"),
                        icon = Icons.Rounded.Style,
                        accentColor = c.primary,
                        containerTint = c.primaryContainer,
                        iconTint = c.onPrimaryContainer,
                        onClick = onPlayFlashcards,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_flashcards_card")
                    )
                    GameModeCard(
                        title = s.get("mode_quiz"),
                        subtitle = s.get("mode_quiz_sub"),
                        icon = Icons.Rounded.Quiz,
                        accentColor = c.secondary,
                        containerTint = c.secondaryContainer,
                        iconTint = c.onSecondaryContainer,
                        onClick = onOpenQuiz,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_quiz_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameModeCard(
                        title = s.get("mode_pronunciation"),
                        subtitle = s.get("mode_pronunciation_sub"),
                        icon = Icons.Rounded.GraphicEq,
                        accentColor = c.success,
                        containerTint = c.successContainer,
                        iconTint = c.onSuccessContainer,
                        onClick = onOpenPronunciation,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_pronunciation_card")
                    )
                    GameModeCard(
                        title = s.get("mode_review"),
                        subtitle = if (state.dueReviewCount > 0) {
                            s.format("mode_review_due", "count" to state.dueReviewCount)
                        } else {
                            s.get("mode_review_caught_up")
                        },
                        icon = Icons.Rounded.Replay,
                        accentColor = c.warning,
                        containerTint = c.warningContainer,
                        iconTint = c.onWarningContainer,
                        badgeCount = state.dueReviewCount,
                        badgeContentColor = c.onWarning,
                        onClick = onOpenReview,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_review_card")
                    )
                }
            }

            // Custom Play Builder Card
            ClayActionTile(
                onClick = onOpenCustomPlay,
                containerColor = c.surface,
                borderColor = c.secondary.copy(alpha = 0.50f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(15.dp),
                modifier = Modifier.testTag("home_custom_play_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = c.secondaryContainer,
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = c.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.get("menu_custom_play_title"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = s.get("menu_custom_play_subtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
