package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.WordbookCatalog
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.CustomPlayViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomPlayScreen(
    viewModel: CustomPlayViewModel,
    onBack: () -> Unit,
    onLaunchMode: (CustomPlayMode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val selectedBooks = state.filter.effectiveWordbooks
    val selectedCefrs = state.filter.effectiveCefrLevels
    val selectedPos = state.filter.effectivePartsOfSpeech
    val effectivePlayCount = minOf(state.matchingCount, state.filter.sessionSize)

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ClayTopBar(
                title = s.get("custom_title"),
                onBack = onBack,
                backTestTag = "custom_back_button",
                backContentDescription = s.get("common_back"),
                trailingContent = {
                    TextButton(
                        onClick = { viewModel.resetAll() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("custom_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " ${s.get("common_reset")}",
                            color = c.primary,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )

            // Live match summary banner
            val hasMatches = state.matchingCount > 0
            ClayCard(
                containerColor = if (hasMatches) c.primaryContainer else c.errorContainer,
                borderColor = if (hasMatches) c.primary.copy(alpha = 0.40f) else c.error.copy(alpha = 0.45f),
                lipColor = if (hasMatches) c.primary.copy(alpha = 0.28f) else c.error.copy(alpha = 0.30f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_match_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasMatches) c.primary.copy(alpha = 0.16f) else c.error.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (hasMatches) c.onPrimaryContainer else c.onErrorContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasMatches) {
                                s.format("custom_match_ready", "count" to state.matchingCount)
                            } else {
                                s.get("custom_match_none")
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (hasMatches) c.onPrimaryContainer else c.onErrorContainer
                        )
                        Text(
                            text = s.format("custom_pool_info", "count" to state.totalActiveEntries),
                            style = MaterialTheme.typography.bodySmall,
                            color = (if (hasMatches) c.onPrimaryContainer else c.onErrorContainer).copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Scrollable configuration sections
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. Quick Presets
                CustomFilterSection(title = s.get("custom_sec_presets")) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("custom_presets_row")
                    ) {
                        ClayFilterChip(
                            selected = false,
                            onClick = { viewModel.applyPreset("quick_10") },
                            label = s.get("custom_preset_quick_10"),
                            modifier = Modifier.testTag("custom_preset_quick_10")
                        )
                        ClayFilterChip(
                            selected = false,
                            onClick = { viewModel.applyPreset("favorites") },
                            label = s.get("custom_preset_favorites"),
                            modifier = Modifier.testTag("custom_preset_favorites")
                        )
                        ClayFilterChip(
                            selected = false,
                            onClick = { viewModel.applyPreset("oxford_core") },
                            label = s.get("custom_preset_oxford_core"),
                            modifier = Modifier.testTag("custom_preset_oxford_core")
                        )
                        ClayFilterChip(
                            selected = false,
                            onClick = { viewModel.applyPreset("academic") },
                            label = s.get("custom_preset_academic"),
                            modifier = Modifier.testTag("custom_preset_academic")
                        )
                    }
                }

                // 1. Mode Selection
                CustomFilterSection(title = s.get("custom_sec_mode")) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomPlayMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                CustomPlayMode.FLASHCARDS -> Icons.Rounded.Style
                                CustomPlayMode.QUIZ -> Icons.Rounded.Quiz
                                CustomPlayMode.PRONUNCIATION -> Icons.Rounded.GraphicEq
                                CustomPlayMode.REVIEW -> Icons.Rounded.History
                            }
                            ClayFilterChip(
                                selected = state.selectedMode == mode,
                                onClick = { viewModel.selectMode(mode) },
                                label = s.modeLabel(mode),
                                selectedColor = c.primary,
                                selectedContainerColor = c.primaryContainer,
                                selectedContentColor = c.onPrimaryContainer,
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("custom_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                // 2. Wordbooks
                CustomFilterSection(
                    title = s.get("custom_sec_wordbooks"),
                    subtitle = s.get("custom_sec_wordbooks_sub")
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedBooks.isEmpty(),
                            onClick = { viewModel.clearWordbooks() },
                            label = s.get("custom_all_books"),
                            selectedColor = c.success,
                            selectedContainerColor = c.successContainer,
                            selectedContentColor = c.onSuccessContainer,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("custom_book_all")
                        )
                        WordbookCatalog.allWordbooks.forEach { book ->
                            val count = state.wordbookCounts[book.id] ?: 0
                            ClayFilterChip(
                                selected = book.id in selectedBooks,
                                onClick = { viewModel.toggleWordbook(book.id) },
                                label = "${book.shortLabel} ($count)",
                                selectedColor = c.success,
                                selectedContainerColor = c.successContainer,
                                selectedContentColor = c.onSuccessContainer,
                                modifier = Modifier.testTag("custom_book_${book.id}")
                            )
                        }
                    }
                }

                // 3. Difficulty Level (CEFR A1 - C2)
                CustomFilterSection(
                    title = s.get("custom_sec_cefr"),
                    subtitle = s.get("custom_sec_cefr_sub")
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedCefrs.isEmpty(),
                            onClick = { viewModel.clearCefr() },
                            label = s.get("custom_all_levels"),
                            modifier = Modifier.testTag("custom_cefr_all")
                        )
                        WordbookCatalog.cefrLevels.forEach { lvl ->
                            val count = state.cefrCounts[lvl] ?: 0
                            ClayFilterChip(
                                selected = lvl in selectedCefrs,
                                onClick = { viewModel.toggleCefr(lvl) },
                                label = "$lvl ($count)",
                                modifier = Modifier.testTag("custom_cefr_$lvl")
                            )
                        }
                    }
                }

                // 4. Part of Speech
                CustomFilterSection(
                    title = s.get("custom_sec_pos"),
                    subtitle = s.get("custom_sec_pos_sub")
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedPos.isEmpty(),
                            onClick = { viewModel.clearPos() },
                            label = s.get("custom_all_pos"),
                            selectedColor = c.primary,
                            selectedContainerColor = c.primaryContainer,
                            selectedContentColor = c.onPrimaryContainer,
                            modifier = Modifier.testTag("custom_pos_all")
                        )
                        PartOfSpeech.entries.forEach { pos ->
                            val count = state.posCounts[pos] ?: 0
                            ClayFilterChip(
                                selected = pos in selectedPos,
                                onClick = { viewModel.togglePos(pos) },
                                label = "${pos.label} ($count)",
                                selectedColor = c.primary,
                                selectedContainerColor = c.primaryContainer,
                                selectedContentColor = c.onPrimaryContainer,
                                modifier = Modifier.testTag("custom_pos_${pos.name.lowercase()}")
                            )
                        }
                    }
                }

                // 5. Session Options & Card Count
                CustomFilterSection(title = s.get("custom_sec_size")) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 20, 30).forEach { count ->
                            ClayFilterChip(
                                selected = state.filter.sessionSize == count,
                                onClick = { viewModel.setSessionSize(count) },
                                label = s.format("welcome_cards_unit", "count" to count),
                                modifier = Modifier.testTag("custom_size_$count")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = state.filter.favoritesOnly,
                            onClick = { viewModel.toggleFavoritesOnly() },
                            label = s.get("custom_favorites_only"),
                            selectedColor = c.primary,
                            selectedContainerColor = c.primaryContainer,
                            selectedContentColor = c.onPrimaryContainer,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("custom_favorites_toggle")
                        )
                        ClayFilterChip(
                            selected = state.filter.unlearnedFirst,
                            onClick = { viewModel.toggleUnlearnedFirst() },
                            label = s.get("custom_due_first"),
                            selectedColor = c.success,
                            selectedContainerColor = c.successContainer,
                            selectedContentColor = c.onSuccessContainer,
                            modifier = Modifier.testTag("custom_unlearned_toggle")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom Start CTAs (Replay Last Custom Set OR Start New Custom Set)
            val savedSnap = state.lastCustomSnapshot
            if (savedSnap != null && savedSnap.wordEntryIds.isNotEmpty()) {
                ClayButton(
                    text = s.format("custom_replay_cta", "count" to savedSnap.wordEntryIds.size),
                    style = ClayButtonStyle.OUTLINE,
                    onClick = {
                        val mode = viewModel.commitFilterForPlay()
                        onLaunchMode(mode, true)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_replay_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null
                        )
                    }
                )
            }

            ClayButton(
                text = if (hasMatches) {
                    s.format(
                        "custom_start_cta",
                        "mode" to s.modeLabel(state.selectedMode),
                        "count" to effectivePlayCount
                    )
                } else {
                    s.get("custom_no_matching_cta")
                },
                style = ClayButtonStyle.PRIMARY,
                enabled = hasMatches,
                onClick = {
                    val mode = viewModel.commitFilterForPlay()
                    onLaunchMode(mode, false)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_start_button"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                }
            )
        }
    }
}

@Composable
private fun CustomFilterSection(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    val c = ClayTheme.colors
    ClayCard(
        containerColor = c.surface,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
            content()
        }
    }
}
