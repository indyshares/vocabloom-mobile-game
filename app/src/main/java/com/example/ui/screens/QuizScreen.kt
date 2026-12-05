package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.domain.model.SessionFilter
import com.example.ui.components.CefrBadge
import com.example.ui.components.GameConfigureDialog
import com.example.ui.components.PosBadge
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayStageCard
import com.example.ui.components.clay.darkenColor
import com.example.ui.components.designsystem.AppLessonFeedbackBanner
import com.example.ui.components.designsystem.AppLessonTopBar
import com.example.ui.components.designsystem.LessonResultCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayElevation
import com.example.ui.theme.ClayTheme
import com.example.domain.logic.QuizQuestionType
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    BackHandler(onBack = onBack)

    val progressFraction = if (state.questions.isNotEmpty()) {
        ((state.currentIndex + if (state.isAnswerSubmitted) 1 else 0).toFloat() /
            state.questions.size.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppLessonTopBar(
                progress = if (state.isComplete) 1f else progressFraction,
                xpEarned = state.xpEarned,
                comboCount = state.comboCount,
                hasActiveConfig = state.activeFilter.hasAnyFilter,
                onClose = onBack,
                onOpenConfig = { viewModel.setFilterSheetVisible(true) },
                closeContentDescription = s.get("common_close"),
                configTestTag = "quiz_filter_button",
                trailingLabel = if (state.questions.isNotEmpty() && !state.isComplete) {
                    s.format(
                        "quiz_question_progress",
                        "current" to (state.currentIndex + 1),
                        "total" to state.questions.size
                    )
                } else {
                    s.get("quiz_title")
                }
            )

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.questions.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ClayEmptyState(
                            title = s.get("quiz_no_questions"),
                            subtitle = s.get("quiz_no_questions_sub"),
                            iconBadge = {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = c.secondary,
                                    modifier = Modifier.size(34.dp)
                                )
                            },
                            primaryActionLabel = s.get("quiz_reset_filters"),
                            onPrimaryAction = { viewModel.startQuizWithFilter(SessionFilter()) }
                        )
                    }
                }
                state.isComplete -> {
                    val accuracy = if (state.questions.isNotEmpty()) {
                        (state.correctCount * 100) / state.questions.size
                    } else 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (state.isJourneyFailedRetryRequired) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.warningContainer,
                                border = BorderStroke(1.5.dp, c.warning.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_journey_fail_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = c.onWarningContainer
                                    )
                                    Text(
                                        text = s.format("quiz_journey_fail_notice", "accuracy" to accuracy),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.onWarningContainer
                                    )
                                }
                            }
                        }

                        LessonResultCard(
                            title = if (state.isJourneyFailedRetryRequired) {
                                s.get("quiz_journey_fail_title")
                            } else {
                                s.get("quiz_finished")
                            },
                            subtitle = s.format(
                                "quiz_score_summary",
                                "correct" to state.correctCount,
                                "total" to state.questions.size,
                                "accuracy" to accuracy,
                                "xp" to state.xpEarned
                            ),
                            xpEarned = state.xpEarned,
                            coinsEarned = if (state.isJourneyFailedRetryRequired) 5 else (state.correctCount * 3).coerceAtLeast(10),
                            accuracyPercent = accuracy,
                            streakDays = 1,
                            primaryLabel = if (state.isJourneyFailedRetryRequired) {
                                s.get("quiz_retry_stage_cta")
                            } else {
                                s.get("quiz_replay_same_cta")
                            },
                            onPrimary = {
                                if (state.isJourneyFailedRetryRequired) viewModel.startNewQuiz()
                                else viewModel.replayCurrentFilter()
                            },
                            secondaryLabel = s.get("quiz_back_menu"),
                            onSecondary = onBack
                        )

                        if (state.missedQuestions.isNotEmpty()) {
                            ClayButton(
                                text = s.format("quiz_adaptive_retry_cta", "count" to state.missedQuestions.size),
                                style = ClayButtonStyle.SECONDARY,
                                onClick = { viewModel.startAdaptiveRetryRound() },
                                leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_adaptive_retry_button")
                            )
                        }

                        if (!state.isJourneyNode) {
                            ClayButton(
                                text = s.get("quiz_start_new_set_cta"),
                                style = ClayButtonStyle.OUTLINE,
                                onClick = { viewModel.startNewQuiz() },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_start_new_button")
                            )
                        }
                    }
                }
                state.currentQuestion != null -> {
                    val q = state.currentQuestion!!
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Prompt Speech-Bubble Stage with Chicken Companion
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VocabloomAnimatedMascot(
                                animationState = MascotAnimationState.IDLE,
                                equippedCosmetics = equippedCosmetics,
                                motionQuality = motionQuality,
                                size = 84.dp,
                                showStateBadge = false,
                                stageMode = MascotStageMode.FULL_BODY_STAGE,
                                listenToReactionBus = true,
                                modifier = Modifier.testTag("quiz_mascot_buddy")
                            )
                            ClayStageCard(
                                accentColor = c.primary,
                                containerColor = c.surfaceElevated,
                                borderColor = c.primary.copy(alpha = 0.35f),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = c.secondaryContainer,
                                                border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = q.type.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = c.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            q.wordEntry.cefrLevel?.let { CefrBadge(level = it) }
                                            if (q.isRetry) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = c.warningContainer,
                                                    modifier = Modifier.testTag("quiz_retry_badge")
                                                ) {
                                                    Text(
                                                        text = s.get("quiz_retry_round_badge"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.onWarningContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else if (state.isReplayingSnapshot) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = c.primaryContainer,
                                                    modifier = Modifier.testTag("quiz_replay_badge")
                                                ) {
                                                    Text(
                                                        text = s.get("session_replaying_badge"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val canPlayAudio = q.type == QuizQuestionType.MEANING_EN_TO_TH ||
                                            q.type == QuizQuestionType.PART_OF_SPEECH ||
                                            q.type == QuizQuestionType.LISTENING_COMPREHENSION ||
                                            state.isAnswerSubmitted

                                        ClayIconButton(
                                            onClick = { if (canPlayAudio) viewModel.speakPromptWord() },
                                            enabled = canPlayAudio,
                                            containerColor = if (canPlayAudio) c.primaryContainer else c.surfaceElevated,
                                            borderColor = c.primary.copy(alpha = if (canPlayAudio) 0.40f else 0.15f),
                                            cornerRadius = 50.dp,
                                            size = 44.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (canPlayAudio) s.get("pron_hear_sentence") else "Audio available after answering",
                                                tint = if (canPlayAudio) c.onPrimaryContainer else c.textSecondary.copy(alpha = 0.35f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = q.prompt,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.textPrimary
                                    )

                                    if (q.type == QuizQuestionType.LISTENING_COMPREHENSION && !state.isAnswerSubmitted) {
                                        ClayButton(
                                            text = s.get("quiz_listening_play_cta"),
                                            style = ClayButtonStyle.SECONDARY,
                                            onClick = { viewModel.speakPromptWord() },
                                            minHeight = 46.dp,
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = null
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quiz_listening_play_button")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = q.subtitleHint ?: s.get("quiz_tap_to_answer"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (q.type == QuizQuestionType.MEANING_EN_TO_TH || state.isAnswerSubmitted) {
                                            PosBadge(pos = q.wordEntry.partOfSpeech)
                                        }
                                    }
                                }
                            }
                        }

                        // Tactile Option Tiles (Select -> Check -> Feedback Banner)
                        val keyLetters = listOf("A", "B", "C", "D")
                        val idleKeyPairs = listOf(
                            c.primaryContainer to c.onPrimaryContainer,
                            c.successContainer to c.onSuccessContainer,
                            c.warningContainer to c.onWarningContainer,
                            c.secondaryContainer to c.onSecondaryContainer
                        )
                        q.options.forEachIndexed { idx, optionText ->
                            val isSelected = state.selectedOptionIndex == idx
                            val isCorrectOption = idx == q.correctOptionIndex
                            val isWrongSelected = state.isAnswerSubmitted && isSelected && !isCorrectOption

                            ClayQuizOptionTile(
                                keyLetter = keyLetters.getOrElse(idx) { "${idx + 1}" },
                                optionText = optionText,
                                isSubmitted = state.isAnswerSubmitted,
                                isSelected = isSelected,
                                isCorrectOption = isCorrectOption,
                                isWrongSelected = isWrongSelected,
                                idleBadgeContainer = idleKeyPairs.getOrElse(idx) { c.primaryContainer to c.onPrimaryContainer }.first,
                                idleBadgeContent = idleKeyPairs.getOrElse(idx) { c.primaryContainer to c.onPrimaryContainer }.second,
                                onClick = { viewModel.selectOption(idx) },
                                modifier = Modifier.testTag("quiz_option_$idx")
                            )
                        }
                    }

                    // Bottom Action Bar: Check button OR Slide-up Feedback Banner
                    if (!state.isAnswerSubmitted) {
                        ClayButton(
                            text = s.get("quiz_check_cta"),
                            style = ClayButtonStyle.SUCCESS,
                            enabled = state.selectedOptionIndex != null,
                            onClick = { viewModel.submitSelectedOption() },
                            minHeight = 54.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_check_button")
                        )
                    } else {
                        val gotItRight = state.selectedOptionIndex == q.correctOptionIndex
                        val detailedExplanation = if (!gotItRight && !state.selectedWrongContrastNote.isNullOrBlank()) {
                            "${state.selectedWrongContrastNote}\n\n${q.explanation}"
                        } else {
                            q.explanation
                        }
                        AppLessonFeedbackBanner(
                            visible = true,
                            isCorrect = gotItRight,
                            title = if (gotItRight) s.get("quiz_correct_title") else s.get("quiz_wrong_title"),
                            explanation = detailedExplanation,
                            continueLabel = if (state.currentIndex + 1 < state.questions.size) {
                                s.get("quiz_continue_cta")
                            } else {
                                s.get("quiz_see_results")
                            },
                            onContinue = { viewModel.nextQuestion() },
                            continueTestTag = "quiz_next_button"
                        )
                    }
                }
            }
        }
    }

    if (state.showFilterSheet) {
        val selectedBook = state.activeFilter.effectiveWordbooks.firstOrNull()
        GameConfigureDialog(
            testTagPrefix = "quiz",
            selectedCefr = state.activeFilter.cefrLevel,
            hasMultipleCefr = state.activeFilter.effectiveCefrLevels.size > 1,
            selectedPos = state.activeFilter.partOfSpeech,
            hasMultiplePos = state.activeFilter.effectivePartsOfSpeech.size > 1,
            selectedWordbookId = selectedBook,
            onSelectCefr = { lvl -> viewModel.updateFilterQuick(cefr = lvl) },
            onSelectPos = { pos -> viewModel.updateFilterQuick(pos = pos) },
            onSelectWordbook = { bookId ->
                viewModel.updateFilterQuick(
                    oxfordOnly = bookId == "oxford",
                    wordbookId = bookId
                )
            },
            onResetAll = { viewModel.startQuizWithFilter(SessionFilter()) },
            onDismiss = { viewModel.setFilterSheetVisible(false) }
        )
    }
}

@Composable
private fun ClayQuizOptionTile(
    keyLetter: String,
    optionText: String,
    isSubmitted: Boolean,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    isWrongSelected: Boolean,
    idleBadgeContainer: Color,
    idleBadgeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetBorderColor = when {
        !isSubmitted && isSelected -> c.primary
        !isSubmitted -> c.border
        isCorrectOption -> c.success
        isWrongSelected -> c.error
        else -> c.border.copy(alpha = 0.55f)
    }
    val targetLipColor = when {
        !isSubmitted && isSelected -> darkenColor(c.primary, 0.22f)
        !isSubmitted -> c.surfaceLip
        isCorrectOption -> darkenColor(c.success, 0.20f)
        isWrongSelected -> darkenColor(c.error, 0.20f)
        else -> c.surfaceLip.copy(alpha = 0.50f)
    }
    val targetBgColor = when {
        !isSubmitted && isSelected -> c.primaryContainer.copy(alpha = 0.72f)
        !isSubmitted -> c.surface
        isCorrectOption -> c.successContainer
        isWrongSelected -> c.errorContainer
        else -> c.surfaceSecondary.copy(alpha = 0.72f)
    }

    val borderColor by animateColorAsState(targetBorderColor, label = "optBorder")
    val lipColor by animateColorAsState(targetLipColor, label = "optLip")
    val bgColor by animateColorAsState(targetBgColor, label = "optBg")
    val lipHeight by animateDpAsState(
        targetValue = when {
            !isSubmitted && isPressed -> 0.dp
            isSubmitted && !isSelected && !isCorrectOption -> 1.dp
            else -> ClayElevation.lipMd
        },
        label = "optLipHeight"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            !isSubmitted && isPressed -> 0.985f
            isSubmitted && (isSelected || isCorrectOption) -> 1.012f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "optScale"
    )

    val badgeContainer = when {
        isSubmitted && isCorrectOption -> c.success
        isWrongSelected -> c.error
        !isSubmitted && isSelected -> c.primary
        else -> idleBadgeContainer
    }
    val badgeFg = when {
        isSubmitted && isCorrectOption -> c.onSuccess
        isWrongSelected -> c.onError
        !isSubmitted && isSelected -> c.onPrimary
        else -> idleBadgeContent
    }
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (!isSubmitted && isPressed) 1.dp else ClayElevation.shadowSm,
                shape = shape,
                ambientColor = c.ambientShadow,
                spotColor = c.ambientShadow
            )
            .clip(shape)
            .background(lipColor, shape)
            .padding(bottom = lipHeight)
    ) {
        Surface(
            shape = shape,
            color = bgColor,
            border = BorderStroke(
                width = if ((!isSubmitted && isSelected) || (isSubmitted && (isCorrectOption || isWrongSelected))) 2.dp else 1.2.dp,
                color = borderColor
            ),
            modifier = modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !isSubmitted,
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeContainer,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = keyLetter,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = badgeFg
                        )
                    }
                }
                Text(
                    text = optionText,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSubmitted && isCorrectOption) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Correct",
                        tint = c.success
                    )
                } else if (isWrongSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = "Incorrect",
                        tint = c.error
                    )
                }
            }
        }
    }
}
