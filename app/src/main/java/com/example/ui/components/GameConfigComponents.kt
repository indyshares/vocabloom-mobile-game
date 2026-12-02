package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.WordbookCatalog
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme

@Composable
fun WordbookQuickSelectorBar(
    selectedWordbookId: String?,
    onSelectWordbook: (String?) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_wordbook_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "all_books") {
            ClayFilterChip(
                selected = selectedWordbookId == null,
                onClick = { onSelectWordbook(null) },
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
                modifier = Modifier.testTag("${testTagPrefix}_book_all")
            )
        }
        items(WordbookCatalog.allWordbooks, key = { it.id }) { book ->
            val isSelected = selectedWordbookId.equals(book.id, ignoreCase = true)
            ClayFilterChip(
                selected = isSelected,
                onClick = { onSelectWordbook(if (isSelected) null else book.id) },
                label = book.shortLabel,
                selectedColor = c.success,
                selectedContainerColor = c.successContainer,
                selectedContentColor = c.onSuccessContainer,
                modifier = Modifier.testTag("${testTagPrefix}_book_${book.id}")
            )
        }
    }
}

@Composable
fun CefrQuickSelectorRow(
    selectedCefr: String?,
    onSelectCefr: (String?) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "all_cefr") {
            ClayFilterChip(
                selected = selectedCefr == null,
                onClick = { onSelectCefr(null) },
                label = s.get("common_all"),
                selectedColor = c.secondary,
                selectedContainerColor = c.secondaryContainer,
                selectedContentColor = c.onSecondaryContainer,
                modifier = Modifier.testTag("${testTagPrefix}_cefr_all")
            )
        }
        items(WordbookCatalog.cefrLevels, key = { it }) { lvl ->
            val isSelected = selectedCefr.equals(lvl, ignoreCase = true)
            ClayFilterChip(
                selected = isSelected,
                onClick = { onSelectCefr(if (isSelected) null else lvl) },
                label = lvl,
                selectedColor = c.secondary,
                selectedContainerColor = c.secondaryContainer,
                selectedContentColor = c.onSecondaryContainer,
                modifier = Modifier.testTag("${testTagPrefix}_cefr_$lvl")
            )
        }
    }
}

@Composable
fun ConfigureMenuIconButton(
    hasActiveConfig: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val shape = RoundedCornerShape(15.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (hasActiveConfig) c.primaryContainer else c.surfaceElevated,
        border = BorderStroke(
            width = if (hasActiveConfig) 1.5.dp else 1.dp,
            color = if (hasActiveConfig) c.primary.copy(alpha = 0.7f) else c.border
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(2.dp, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = s.get("game_configure_menu"),
                tint = if (hasActiveConfig) c.onPrimaryContainer else c.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            if (hasActiveConfig) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(c.primary)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameConfigureDialog(
    testTagPrefix: String,
    selectedCefr: String?,
    hasMultipleCefr: Boolean,
    selectedPos: PartOfSpeech?,
    hasMultiplePos: Boolean,
    selectedWordbookId: String?,
    onSelectCefr: (String?) -> Unit,
    onSelectPos: (PartOfSpeech?) -> Unit,
    onSelectWordbook: (String?) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit,
    favoritesOnly: Boolean? = null,
    onToggleFavoritesOnly: (() -> Unit)? = null,
    extraTopContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val s = appStrings()
    val c = ClayTheme.colors

    ClayDialog(
        onDismissRequest = onDismiss,
        title = s.get("game_configure_menu"),
        icon = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = c.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        dismissButton = {
            ClayButton(
                text = s.get("common_reset"),
                onClick = onResetAll,
                style = ClayButtonStyle.OUTLINE,
                minHeight = 48.dp
            )
        },
        confirmButton = {
            ClayButton(
                text = s.get("common_done"),
                onClick = onDismiss,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 48.dp,
                modifier = Modifier.testTag("${testTagPrefix}_config_done_button")
            )
        }
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (extraTopContent != null) {
                extraTopContent()
                HorizontalDivider(color = c.border)
            }

            Text(
                text = s.get("flashcards_wordbook"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClayFilterChip(
                    selected = selectedWordbookId == null,
                    onClick = { onSelectWordbook(null) },
                    label = s.get("custom_all_books"),
                    selectedColor = c.success,
                    selectedContainerColor = c.successContainer,
                    selectedContentColor = c.onSuccessContainer,
                    modifier = Modifier.testTag("${testTagPrefix}_book_all")
                )
                WordbookCatalog.allWordbooks.forEach { book ->
                    val isSelected = selectedWordbookId.equals(book.id, ignoreCase = true)
                    ClayFilterChip(
                        selected = isSelected,
                        onClick = { onSelectWordbook(if (isSelected) null else book.id) },
                        label = book.shortLabel,
                        selectedColor = c.success,
                        selectedContainerColor = c.successContainer,
                        selectedContentColor = c.onSuccessContainer,
                        modifier = Modifier.testTag("${testTagPrefix}_book_${book.id}")
                    )
                }
            }

            Text(
                text = s.get("flashcards_cefr_level"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClayFilterChip(
                    selected = selectedCefr == null && !hasMultipleCefr,
                    onClick = { onSelectCefr(null) },
                    label = s.get("common_all"),
                    modifier = Modifier.testTag("${testTagPrefix}_cefr_all")
                )
                WordbookCatalog.cefrLevels.forEach { lvl ->
                    val isSelected = selectedCefr.equals(lvl, ignoreCase = true) && !hasMultipleCefr
                    ClayFilterChip(
                        selected = isSelected,
                        onClick = { onSelectCefr(if (isSelected) null else lvl) },
                        label = lvl,
                        modifier = Modifier.testTag("${testTagPrefix}_cefr_$lvl")
                    )
                }
            }

            Text(
                text = s.get("flashcards_pos"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClayFilterChip(
                    selected = selectedPos == null && !hasMultiplePos,
                    onClick = { onSelectPos(null) },
                    label = s.get("custom_all_pos"),
                    selectedColor = c.primary,
                    selectedContainerColor = c.primaryContainer,
                    selectedContentColor = c.onPrimaryContainer,
                    modifier = Modifier.testTag("${testTagPrefix}_pos_all")
                )
                PartOfSpeech.entries.forEach { pos ->
                    val isSelected = selectedPos == pos && !hasMultiplePos
                    ClayFilterChip(
                        selected = isSelected,
                        onClick = { onSelectPos(if (isSelected) null else pos) },
                        label = pos.label,
                        selectedColor = c.primary,
                        selectedContainerColor = c.primaryContainer,
                        selectedContentColor = c.onPrimaryContainer,
                        modifier = Modifier.testTag("${testTagPrefix}_pos_${pos.name.lowercase()}")
                    )
                }
            }

            if (favoritesOnly != null && onToggleFavoritesOnly != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClayFilterChip(
                        selected = favoritesOnly,
                        onClick = onToggleFavoritesOnly,
                        label = s.get("custom_favorites_only"),
                        selectedColor = c.primary,
                        selectedContainerColor = c.primaryContainer,
                        selectedContentColor = c.onPrimaryContainer
                    )
                }
            }
        }
    }
}
