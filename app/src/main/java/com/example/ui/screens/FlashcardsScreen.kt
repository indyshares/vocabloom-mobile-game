package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MotionQuality
import com.example.domain.model.WordEntry
import com.example.ui.components.GameConfigureDialog
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.designsystem.AppLessonTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.FlashcardsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun FlashcardsScreen(
    viewModel: FlashcardsViewModel,
    onBack: () -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    var provenanceWord by remember { mutableStateOf<WordEntry?>(null) }
    val s = appStrings()
    val c = ClayTheme.colors

    BackHandler(onBack = onBack)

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val cardProgress = if (state.cards.isNotEmpty()) {
                ((state.currentIndex + if (state.isSessionComplete) 1 else 0).toFloat() /
                    state.cards.size.toFloat()).coerceIn(0f, 1f)
            } else 0f
            AppLessonTopBar(
                progress = cardProgress,
                xpEarned = state.xpEarnedThisSession,
                hasActiveConfig = state.filter.hasAnyFilter,
                onClose = onBack,
                onOpenConfig = { viewModel.setFilterSheetVisible(true) },
                closeContentDescription = s.get("common_close"),
                configTestTag = "flashcards_filter_button",
                progressColor = c.primary,
                trailingLabel = if (state.cards.isEmpty()) {
                    s.get("flashcards_title")
                } else {
                    s.format(
                        "flashcards_card_progress",
                        "current" to (state.currentIndex + 1),
                        "total" to state.cards.size
                    )
                }
            )

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.cards.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ClayEmptyState(
                            title = s.get("flashcards_empty_title"),
                            subtitle = s.get("flashcards_empty_subtitle"),
                            illustrationRes = R.drawable.img_empty_collection,
                            illustrationContentDescription = stringResource(id = R.string.cd_empty_state),
                            primaryActionLabel = s.get("flashcards_reset_filters"),
                            onPrimaryAction = {
                                viewModel.updateFilterQuick(
                                    cefr = null,
                                    pos = null,
                                    oxfordOnly = false,
                                    favoritesOnly = false,
                                    wordbookId = null
                                )
                            }
                        )
                    }
                }
                state.isSessionComplete -> {
                    FlashcardSessionSummary(
                        cardsPicked = state.cardsPickedCount,
                        cardsRated = state.cardsRatedCount,
                        xpEarned = state.xpEarnedThisSession,
                        onPlayAgain = { viewModel.replayCurrentSet() },
                        onBackToMenu = onBack,
                        isMiniQuizReady = state.miniQuizQuestions.isNotEmpty(),
                        miniQuizQuestions = state.miniQuizQuestions,
                        miniQuizActive = state.miniQuizActive,
                        miniQuizIndex = state.miniQuizIndex,
                        miniQuizSelectedOption = state.miniQuizSelectedOption,
                        miniQuizSubmitted = state.miniQuizSubmitted,
                        miniQuizCorrectCount = state.miniQuizCorrectCount,
                        miniQuizDone = state.miniQuizDone,
                        onStartMiniQuiz = { viewModel.startMiniRetrievalCheck() },
                        onAnswerMiniQuiz = { viewModel.answerMiniRetrieval(it) },
                        onNextMiniQuiz = { viewModel.nextMiniRetrievalQuestion() },
                        onStartNewSet = { viewModel.startNewSet() }
                    )
                }
                else -> {
                    if (state.isReplayingSnapshot) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.secondaryContainer,
                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("flashcards_replay_badge")
                        ) {
                            Text(
                                text = s.get("session_replaying_badge"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    val card = state.currentCard!!
                    val scrollState = rememberScrollState()
                    val coroutineScope = rememberCoroutineScope()
                    val density = LocalDensity.current
                    val swipeThresholdPx = with(density) { 64.dp.toPx() }
                    val offsetX = remember(card.id) { Animatable(0f) }
                    val offsetY = remember(card.id) { Animatable(0f) }
                    val currentIsRevealed by rememberUpdatedState(state.isRevealed)
                    val currentIndexState by rememberUpdatedState(state.currentIndex)

                    val flipRotation by animateFloatAsState(
                        targetValue = if (state.isRevealed) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "flashcard3dFlip"
                    )

                    LaunchedEffect(state.swipeFeedbackNonce) {
                        if (state.swipeFeedbackKey != null) {
                            delay(2000L)
                            viewModel.clearSwipeFeedback()
                        }
                    }

                    AnimatedVisibility(
                        visible = state.swipeFeedbackKey != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        state.swipeFeedbackKey?.let { key ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = c.secondaryContainer,
                                border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("flashcard_swipe_feedback")
                            ) {
                                Text(
                                    text = s.get(key),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 4-Way Tinder Swipe + 3D Flippable Clay Card Stage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("flashcard_swipe_container")
                            .pointerInput(card.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    val touchSlop = viewConfiguration.touchSlop
                                    var totalDx = 0f
                                    var totalDy = 0f
                                    var swipeClaimed = false
                                    var released = false

                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            released = true
                                            break
                                        }
                                        val delta = change.positionChange()
                                        totalDx += delta.x
                                        totalDy += delta.y

                                        if (!swipeClaimed) {
                                            if (hypot(totalDx, totalDy) > touchSlop) {
                                                val isHorizontal = abs(totalDx) >= abs(totalDy)
                                                val canVerticalSwipe = !currentIsRevealed ||
                                                    scrollState.maxValue == 0 ||
                                                    (totalDy > 0f && !scrollState.canScrollBackward) ||
                                                    (totalDy < 0f && !scrollState.canScrollForward)
                                                if (isHorizontal || canVerticalSwipe) {
                                                    swipeClaimed = true
                                                    change.consume()
                                                    val nextX = totalDx
                                                    val nextY = totalDy
                                                    coroutineScope.launch {
                                                        offsetX.snapTo(nextX)
                                                        offsetY.snapTo(nextY)
                                                    }
                                                } else {
                                                    break
                                                }
                                            }
                                        } else {
                                            change.consume()
                                            val nextX = totalDx
                                            val nextY = totalDy
                                            coroutineScope.launch {
                                                offsetX.snapTo(nextX)
                                                offsetY.snapTo(nextY)
                                            }
                                        }
                                    }

                                    if (swipeClaimed && released) {
                                        val dx = totalDx
                                        val dy = totalDy
                                        coroutineScope.launch {
                                            val horizontalDominant = abs(dx) >= abs(dy)
                                            when {
                                                horizontalDominant && dx < -swipeThresholdPx -> {
                                                    offsetX.animateTo(dx - 420f, spring(stiffness = Spring.StiffnessMedium))
                                                    viewModel.nextCard()
                                                    offsetX.snapTo(0f)
                                                    offsetY.snapTo(0f)
                                                }
                                                horizontalDominant && dx > swipeThresholdPx -> {
                                                    if (currentIndexState > 0) {
                                                        offsetX.animateTo(dx + 420f, spring(stiffness = Spring.StiffnessMedium))
                                                        viewModel.previousCard()
                                                        offsetX.snapTo(0f)
                                                        offsetY.snapTo(0f)
                                                    } else {
                                                        viewModel.previousCard()
                                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                        offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    }
                                                }
                                                !horizontalDominant && dy < -swipeThresholdPx -> {
                                                    viewModel.toggleFavoriteWithFeedback()
                                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                }
                                                !horizontalDominant && dy > swipeThresholdPx -> {
                                                    offsetY.animateTo(dy + 420f, spring(stiffness = Spring.StiffnessMedium))
                                                    viewModel.markDontRememberAndAdvance()
                                                    offsetX.snapTo(0f)
                                                    offsetY.snapTo(0f)
                                                }
                                                else -> {
                                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .graphicsLayer {
                                    translationX = offsetX.value
                                    translationY = offsetY.value
                                    rotationZ = (offsetX.value / 26f).coerceIn(-12f, 12f)
                                    rotationY = flipRotation
                                    cameraDistance = 14f * this.density
                                },
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (flipRotation > 90f) {
                                            rotationY = 180f
                                        }
                                    }
                            ) {
                                if (flipRotation <= 90f) {
                                    ClayFlashcardFront(
                                        card = card,
                                        onFlip = { viewModel.flipCard() },
                                        onPickReveal = { viewModel.pickReveal() },
                                        onToggleFavorite = { viewModel.toggleFavorite() }
                                    )
                                } else {
                                    ClayFlashcardBack(
                                        card = card,
                                        selectedAccent = state.selectedAccent,
                                        playbackState = playbackState,
                                        onFlipToFront = { viewModel.flipCard() },
                                        onSelectAccent = { viewModel.selectAccent(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite() },
                                        onShowProvenance = { provenanceWord = card }
                                    )
                                }
                            }
                        }

                        FlashcardSwipeStampOverlay(
                            dx = offsetX.value,
                            dy = offsetY.value,
                            swipeThresholdPx = swipeThresholdPx,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                        )
                    }

                    Text(
                        text = s.get("flashcards_swipe_hint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flashcard_swipe_hint")
                    )

                    if (state.isRevealed) {
                        Text(
                            text = s.get("flashcards_rate_prompt"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = c.textSecondary
                        )
                        ClaySrsRatingBar(
                            card = card,
                            onRate = { viewModel.rateAndAdvance(it) },
                            useTestTags = true,
                            targetRetention = state.targetRetention.toDouble()
                        )
                    }

                    // Bottom Prev / Next Clay Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayButton(
                            text = s.get("flashcards_prev"),
                            style = ClayButtonStyle.OUTLINE,
                            enabled = state.currentIndex > 0,
                            onClick = { viewModel.previousCard() },
                            minHeight = 48.dp,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flashcard_prev_button")
                        )
                        ClayButton(
                            text = s.get("flashcards_next"),
                            style = ClayButtonStyle.NEUTRAL,
                            onClick = { viewModel.nextCard() },
                            minHeight = 48.dp,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flashcard_next_button")
                        )
                    }
                }
            }
        }
    }

    if (state.showFilterSheet) {
        GameConfigureDialog(
            testTagPrefix = "flashcards",
            selectedCefr = state.filter.effectiveCefrLevels.singleOrNull(),
            hasMultipleCefr = state.filter.effectiveCefrLevels.size > 1,
            selectedPos = state.filter.effectivePartsOfSpeech.singleOrNull(),
            hasMultiplePos = state.filter.effectivePartsOfSpeech.size > 1,
            selectedWordbookId = state.filter.effectiveWordbooks.firstOrNull(),
            onSelectCefr = { viewModel.updateFilterQuick(cefr = it) },
            onSelectPos = { viewModel.updateFilterQuick(pos = it) },
            onSelectWordbook = { bookId ->
                viewModel.updateFilterQuick(
                    oxfordOnly = bookId == "oxford",
                    wordbookId = bookId
                )
            },
            onResetAll = {
                viewModel.updateFilterQuick(
                    cefr = null,
                    pos = null,
                    oxfordOnly = false,
                    favoritesOnly = false,
                    wordbookId = null
                )
            },
            onDismiss = { viewModel.setFilterSheetVisible(false) },
            favoritesOnly = state.filter.favoritesOnly,
            onToggleFavoritesOnly = { viewModel.updateFilterQuick(favoritesOnly = !state.filter.favoritesOnly) }
        )
    }

    provenanceWord?.let { word ->
        ClayDialog(
            onDismissRequest = { provenanceWord = null },
            title = s.get("flashcards_provenance_title"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = c.secondary
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.get("common_close"),
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 48.dp,
                    onClick = { provenanceWord = null }
                )
            }
        ) {
            Text(
                text = s.format("flashcards_word_entry_id", "id" to word.id),
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
            word.classifications.forEach { cls ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceSecondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${cls.scheme.label}: ${cls.value} (${cls.verificationStatus.code})\nSource: ${cls.sourceName ?: "Verified"} • ${cls.licenseName ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
