package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.audio.AudioPlaybackState
import com.example.domain.model.Accent
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.WordEntry
import com.example.domain.model.WordbookCatalog
import com.example.ui.components.CefrBadge
import com.example.ui.components.PosBadge
import com.example.ui.components.WordEntryRevealedDetails
import com.example.ui.components.clay.ClayBottomSheet
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayInputField
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.CollectionViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel,
    preferredAccent: Accent,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    var showCreateDialog by remember { mutableStateOf(false) }
    var assignWordId by remember { mutableStateOf<String?>(null) }
    var showAdvancedFilters by remember { mutableStateOf(false) }

    val activeFilterCount = listOfNotNull(
        state.selectedCefr,
        state.selectedPos,
        state.selectedWordbook,
        state.selectedCollectionId,
        if (state.favoritesOnly) "fav" else null
    ).size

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
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Title + Count Clay Pill + Create New Deck Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = s.get("library_title"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ClayStatPill(
                        text = s.format("library_word_count_badge", "count" to state.words.size),
                        accentColor = c.success,
                        containerColor = c.successContainer
                    )
                }
                Surface(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = c.primaryContainer,
                    border = BorderStroke(1.2.dp, c.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .shadow(2.dp, RoundedCornerShape(16.dp), ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = c.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.get("library_new_deck"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Clay Search Field + Filter Expand Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaySearchField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = s.get("library_search_hint"),
                    inputTestTag = "collection_search_input",
                    modifier = Modifier.weight(1f)
                )

                val filtersHighlighted = showAdvancedFilters || activeFilterCount > 0
                Surface(
                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                    shape = RoundedCornerShape(18.dp),
                    color = if (filtersHighlighted) c.secondaryContainer else c.surfaceElevated,
                    border = BorderStroke(
                        width = if (filtersHighlighted) 1.5.dp else 1.dp,
                        color = if (filtersHighlighted) c.secondary else c.border
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .shadow(2.dp, RoundedCornerShape(18.dp), ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
                        .testTag("collection_filter_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = s.get("library_filter_toggle"),
                            tint = if (filtersHighlighted) c.onSecondaryContainer else c.textSecondary
                        )
                        if (activeFilterCount > 0) {
                            Text(
                                text = "$activeFilterCount",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Primary Quick Strip: Favorites + CEFR Levels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayFilterChip(
                    selected = state.favoritesOnly,
                    onClick = { viewModel.toggleFavoritesOnly() },
                    label = s.get("library_favorites"),
                    selectedColor = c.primary,
                    selectedContainerColor = c.primaryContainer,
                    selectedContentColor = c.onPrimaryContainer,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                WordbookCatalog.cefrLevels.forEach { lvl ->
                    ClayFilterChip(
                        selected = state.selectedCefr == lvl,
                        onClick = { viewModel.setCefrFilter(lvl) },
                        label = lvl
                    )
                }
            }

            // Expandable Secondary Filters: Wordbooks + Part of Speech + Custom Decks
            AnimatedVisibility(
                visible = showAdvancedFilters || state.selectedWordbook != null || state.selectedPos != null || state.collections.isNotEmpty()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WordbookCatalog.allWordbooks.forEach { book ->
                            ClayFilterChip(
                                selected = state.selectedWordbook == book.id,
                                onClick = { viewModel.setWordbookFilter(book.id) },
                                label = book.shortLabel,
                                selectedColor = c.success,
                                selectedContainerColor = c.successContainer,
                                selectedContentColor = c.onSuccessContainer
                            )
                        }
                    }

                    if (showAdvancedFilters || state.selectedPos != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PartOfSpeech.entries.forEach { pos ->
                                ClayFilterChip(
                                    selected = state.selectedPos == pos,
                                    onClick = { viewModel.setPosFilter(pos) },
                                    label = pos.label,
                                    selectedColor = c.primary,
                                    selectedContainerColor = c.primaryContainer,
                                    selectedContentColor = c.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (state.collections.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.collections.forEach { col ->
                                ClayFilterChip(
                                    selected = state.selectedCollectionId == col.id,
                                    onClick = { viewModel.selectCollection(col.id) },
                                    label = "${col.emoji} ${col.name} (${col.wordEntryIds.size})",
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { viewModel.deleteCollection(col.id) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete collection",
                                                tint = c.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (state.words.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ClayEmptyState(
                        title = s.get("library_empty_title"),
                        subtitle = s.get("library_empty_sub"),
                        illustrationRes = R.drawable.img_empty_collection,
                        illustrationContentDescription = stringResource(id = R.string.cd_empty_state)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.words, key = { it.id }) { word ->
                        CollectionWordCard(
                            word = word,
                            preferredAccent = preferredAccent,
                            onInspect = { viewModel.inspectWord(word.id) },
                            onAssignToDeck = { assignWordId = word.id },
                            onToggleFavorite = { viewModel.toggleFavorite(word.id) },
                            saveToDeckDescription = s.get("library_save_to_deck"),
                            favoriteDescription = s.get("library_favorites")
                        )
                    }
                }
            }
        }
    }

    state.inspectedWord?.let { word ->
        ClayBottomSheet(onDismissRequest = { viewModel.inspectWord(null) }) {
            WordEntryRevealedDetails(
                word = word,
                selectedAccent = preferredAccent,
                playbackState = AudioPlaybackState.Idle,
                onSelectAccent = { viewModel.speakWord(word) },
                onToggleFavorite = { viewModel.toggleFavorite(word.id) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("🌟") }
        ClayDialog(
            onDismissRequest = { showCreateDialog = false },
            title = s.get("library_create_deck_title"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = c.primary
                )
            },
            dismissButton = {
                ClayButton(
                    text = s.get("common_cancel"),
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 48.dp,
                    onClick = { showCreateDialog = false }
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.get("library_create"),
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 48.dp,
                    onClick = {
                        viewModel.createCollection(name, emoji, "")
                        showCreateDialog = false
                    }
                )
            }
        ) {
            ClayInputField(
                value = name,
                onValueChange = { name = it },
                label = s.get("library_deck_name")
            )
            ClayInputField(
                value = emoji,
                onValueChange = { emoji = it },
                label = s.get("library_deck_emoji")
            )
        }
    }

    assignWordId?.let { wordId ->
        ClayDialog(
            onDismissRequest = { assignWordId = null },
            title = s.get("library_save_to_deck"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    tint = c.success
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.get("common_done"),
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 48.dp,
                    onClick = { assignWordId = null }
                )
            }
        ) {
            if (state.collections.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.textSecondary)
                    Text(
                        text = s.get("library_no_decks_msg"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            } else {
                state.collections.forEach { col ->
                    val isIn = wordId in col.wordEntryIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.toggleWordInCollection(col.id, wordId, isIn)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isIn,
                            onCheckedChange = {
                                viewModel.toggleWordInCollection(col.id, wordId, isIn)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = c.primary)
                        )
                        Text(
                            text = "${col.emoji} ${col.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionWordCard(
    word: WordEntry,
    preferredAccent: Accent,
    onInspect: () -> Unit,
    onAssignToDeck: () -> Unit,
    onToggleFavorite: () -> Unit,
    saveToDeckDescription: String,
    favoriteDescription: String
) {
    val c = ClayTheme.colors
    val firstMeaning = word.meanings.firstOrNull { it.languageCode == "th" }?.definition
        ?: word.meanings.firstOrNull()?.definition.orEmpty()
    val ipa = if (preferredAccent == Accent.UK) {
        word.ukIpa ?: word.usIpa
    } else {
        word.usIpa ?: word.ukIpa
    }

    ClayCard(
        onClick = onInspect,
        containerColor = c.surface,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_word_${word.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Lemma + IPA on the left, Action buttons on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = word.lemma,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!ipa.isNullOrBlank()) {
                        Text(
                            text = ipa,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAssignToDeck,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = saveToDeckDescription,
                            tint = c.success
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (word.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = favoriteDescription,
                            tint = if (word.isFavorite) c.primary else c.textSecondary
                        )
                    }
                }
            }

            // Middle Full-Width FlowRow: Badges never squeeze or wrap inside themselves
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PosBadge(
                    pos = word.partOfSpeech,
                    modifier = Modifier.testTag("library_pos_badge_${word.id}")
                )
                word.cefrLevel?.let { lvl ->
                    CefrBadge(
                        level = lvl,
                        modifier = Modifier.testTag("library_cefr_badge_${word.id}")
                    )
                }
                word.wordbookLabels.firstOrNull()?.let { bookLabel ->
                    Surface(
                        color = c.surfaceSecondary,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Text(
                            text = bookLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Thai Definition Preview
            if (firstMeaning.isNotBlank()) {
                Text(
                    text = firstMeaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
