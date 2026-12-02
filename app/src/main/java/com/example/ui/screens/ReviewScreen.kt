package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.GameConfigureDialog
import com.example.ui.components.PosBadge
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.WordEntryRevealedDetails
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayStageCard
import com.example.ui.components.designsystem.AppLessonTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.ReviewViewModel

@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onBack: () -> Unit,
    onOpenFlashcards: () -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val reviewProgress = if (state.dueCards.isNotEmpty() && !state.isAllCaughtUp) {
                ((state.currentIndex + 1).toFloat() / state.dueCards.size.toFloat()).coerceIn(0f, 1f)
            } else if (state.isAllCaughtUp) 1f else 0f
            AppLessonTopBar(
                progress = reviewProgress,
                xpEarned = state.xpEarned,
                hasActiveConfig = state.activeFilter.hasAnyFilter,
                onClose = onBack,
                onOpenConfig = { viewModel.setFilterSheetVisible(true) },
                closeContentDescription = s.get("common_close"),
                configTestTag = "review_filter_button",
                progressColor = c.secondary,
                trailingLabel = if (state.dueCards.isEmpty()) {
                    s.get("review_title")
                } else {
                    s.format(
                        "review_due_progress",
                        "current" to (state.currentIndex + 1),
                        "total" to state.dueCards.size
                    )
                }
            )

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.isAllCaughtUp -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayEmptyState(
                                title = if (state.reviewedCount > 0) s.get("review_all_done") else s.get("review_none_due"),
                                subtitle = s.get("review_empty_sub"),
                                illustrationRes = R.drawable.img_empty_collection,
                                illustrationContentDescription = stringResource(id = R.string.cd_empty_state),
                                primaryActionLabel = if (state.activeFilter.hasAnyFilter && state.totalDueCount > 0) {
                                    s.get("flashcards_reset_filters")
                                } else {
                                    s.get("review_learn_new")
                                },
                                onPrimaryAction = {
                                    if (state.activeFilter.hasAnyFilter && state.totalDueCount > 0) {
                                        viewModel.resetFilters()
                                    } else {
                                        onOpenFlashcards()
                                    }
                                },
                                secondaryActionLabel = s.get("review_back_menu"),
                                onSecondaryAction = onBack
                            )
                            if (state.activeFilter.hasAnyFilter && state.totalDueCount > 0) {
                                ClayButton(
                                    text = s.get("review_learn_new"),
                                    style = ClayButtonStyle.SECONDARY,
                                    onClick = onOpenFlashcards,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                state.currentCard != null -> {
                    val card = state.currentCard!!
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!state.isRevealed) {
                            ClayStageCard(
                                accentColor = c.secondary,
                                containerColor = c.surfaceElevated,
                                borderColor = c.secondary.copy(alpha = 0.42f),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 48.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    PosBadge(pos = card.partOfSpeech)
                                    Text(
                                        text = card.lemma,
                                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ClayButton(
                                        text = s.get("flashcards_pick_cta"),
                                        style = ClayButtonStyle.PRIMARY,
                                        onClick = { viewModel.pickReveal() },
                                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth(0.78f)
                                            .testTag("review_pick_button")
                                    )
                                }
                            }
                        } else {
                            ClayElevatedCard(
                                borderColor = c.secondary.copy(alpha = 0.45f),
                                contentPadding = PaddingValues(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        ClayButton(
                                            text = s.get("flashcards_flip_front"),
                                            style = ClayButtonStyle.OUTLINE,
                                            onClick = { viewModel.flipCard() },
                                            cornerRadius = 50.dp,
                                            minHeight = 44.dp,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flip,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .widthIn(min = 176.dp, max = 240.dp)
                                                .testTag("review_flip_back_button")
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    WordEntryRevealedDetails(
                                        word = card,
                                        selectedAccent = state.selectedAccent,
                                        playbackState = playbackState,
                                        onSelectAccent = { viewModel.selectAccent(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite() }
                                    )
                                }
                            }

                            Text(
                                text = s.get("review_recall_prompt"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = c.textSecondary
                            )

                            ClaySrsRatingBar(
                                card = card,
                                onRate = { viewModel.submitRating(it) },
                                useTestTags = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showFilterSheet) {
        GameConfigureDialog(
            testTagPrefix = "review",
            selectedCefr = state.activeFilter.effectiveCefrLevels.singleOrNull(),
            hasMultipleCefr = state.activeFilter.effectiveCefrLevels.size > 1,
            selectedPos = state.activeFilter.effectivePartsOfSpeech.singleOrNull(),
            hasMultiplePos = state.activeFilter.effectivePartsOfSpeech.size > 1,
            selectedWordbookId = state.activeFilter.effectiveWordbooks.firstOrNull(),
            onSelectCefr = { viewModel.updateFilterQuick(cefr = it) },
            onSelectPos = { viewModel.updateFilterQuick(pos = it) },
            onSelectWordbook = { bookId ->
                viewModel.updateFilterQuick(
                    oxfordOnly = bookId == "oxford",
                    wordbookId = bookId
                )
            },
            onResetAll = { viewModel.resetFilters() },
            onDismiss = { viewModel.setFilterSheetVisible(false) }
        )
    }
}
