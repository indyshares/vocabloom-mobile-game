package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.audio.AudioPlaybackState
import com.example.domain.model.Accent
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.WordEntry
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun GamePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ClayTheme.colors.primary,
    contentColor: Color = ClayTheme.colors.onPrimary,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    ClayButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColorOverride = containerColor,
        contentColorOverride = contentColor,
        minHeight = 54.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        leadingIcon = leadingIcon
    )
}

@Composable
fun PosBadge(
    pos: PartOfSpeech,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val (bg, fg, borderTint) = when (pos) {
        PartOfSpeech.NOUN -> Triple(c.successContainer, c.onSuccessContainer, c.success)
        PartOfSpeech.VERB -> Triple(c.primaryContainer, c.onPrimaryContainer, c.primary)
        PartOfSpeech.ADJECTIVE -> Triple(c.secondaryContainer, c.onSecondaryContainer, c.secondary)
        PartOfSpeech.ADVERB -> Triple(c.secondaryContainer, c.onSecondaryContainer, c.secondary)
        else -> Triple(c.surfaceSecondary, c.textSecondary, c.border)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, borderTint.copy(alpha = 0.35f))
    ) {
        Text(
            text = "${pos.label} (${pos.shortCode})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun CefrBadge(level: String, modifier: Modifier = Modifier) {
    val c = ClayTheme.colors
    Surface(
        modifier = modifier,
        color = c.successContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, c.success.copy(alpha = 0.35f))
    ) {
        Text(
            text = "CEFR $level",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = c.onSuccessContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OxfordBadge(label: String, modifier: Modifier = Modifier) {
    val c = ClayTheme.colors
    Surface(
        modifier = modifier,
        color = c.warningContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, c.warning.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = c.onWarningContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = c.onWarningContainer
            )
        }
    }
}

@Composable
fun PlayerHudPill(
    level: Int,
    totalXp: Int,
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier.shadow(2.dp, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow),
        shape = shape,
        color = c.surfaceElevated,
        border = BorderStroke(1.2.dp, c.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Level",
                    tint = c.warning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Lv.$level",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
            }
            Text(
                text = "$totalXp XP",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = c.primary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Daily streak",
                    tint = c.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "${streakDays}d",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
            }
        }
    }
}

@Composable
fun SyllableStressChips(
    syllableText: String,
    primaryStressIndex: Int?,
    secondaryStressIndex: Int?,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val parts = syllableText.split("·", "-", " ").filter { it.isNotBlank() }
    if (parts.isEmpty()) return

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        parts.forEachIndexed { idx, syl ->
            val isPrimary = primaryStressIndex == idx
            val isSecondary = secondaryStressIndex == idx
            val bg = when {
                isPrimary -> c.primaryContainer
                isSecondary -> c.secondaryContainer
                else -> c.surface
            }
            val border = when {
                isPrimary -> c.primary
                isSecondary -> c.secondary
                else -> c.border
            }
            val fg = when {
                isPrimary -> c.onPrimaryContainer
                isSecondary -> c.onSecondaryContainer
                else -> c.textSecondary
            }
            Surface(
                shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                color = bg,
                border = BorderStroke(if (isPrimary) 1.5.dp else 1.dp, border)
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 7.dp else 10.dp,
                        vertical = if (compact) 2.dp else 5.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = syl,
                        style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium).copy(
                            fontWeight = if (isPrimary) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = fg
                    )
                    if (!compact && (isPrimary || isSecondary)) {
                        val s = appStrings()
                        Text(
                            text = if (isPrimary) s.get("comp_stress_primary") else s.get("comp_stress_secondary"),
                            style = MaterialTheme.typography.labelSmall,
                            color = fg.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccentAudioButton(
    accent: Accent,
    ipa: String?,
    isSelected: Boolean,
    isPlayingThis: Boolean,
    isAvailable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val bg by animateColorAsState(
        targetValue = when {
            !isAvailable -> c.surfaceSecondary.copy(alpha = 0.55f)
            isPlayingThis -> c.success
            isSelected -> c.successContainer
            else -> c.surface
        },
        label = "accentBg"
    )
    val fg = when {
        !isAvailable -> c.textSecondary.copy(alpha = 0.5f)
        isPlayingThis -> c.onSuccess
        isSelected -> c.onSuccessContainer
        else -> c.textPrimary
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = if (isAvailable) 2.dp else 0.dp,
                shape = shape,
                ambientColor = c.ambientShadow,
                spotColor = c.ambientShadow
            )
            .clip(shape)
            .clickable(enabled = isAvailable, onClick = onClick)
            .testTag("audio_button_${accent.code}"),
        shape = shape,
        color = bg,
        border = BorderStroke(
            width = if (isSelected || isPlayingThis) 1.5.dp else 1.dp,
            color = if (isPlayingThis || isSelected) c.success else c.border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isPlayingThis) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Play ${accent.displayLabel} pronunciation",
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            val s = appStrings()
            Column {
                Text(
                    text = if (isAvailable) {
                        s.format("comp_audio_label", "accent" to accent.displayLabel)
                    } else {
                        s.format("comp_audio_na", "accent" to accent.displayLabel)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    maxLines = 1,
                    softWrap = false
                )
                if (!ipa.isNullOrBlank()) {
                    Text(
                        text = ipa,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = fg.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun HighlightedSentenceText(
    sentence: String,
    highlightedTerms: List<String>,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val annotated = buildAnnotatedString {
        if (highlightedTerms.isEmpty()) {
            append(sentence)
        } else {
            val pattern = highlightedTerms.joinToString("|") { Regex.escape(it) }
            val regex = Regex("\\b($pattern)\\b", RegexOption.IGNORE_CASE)
            var lastIndex = 0
            for (match in regex.findAll(sentence)) {
                if (match.range.first > lastIndex) {
                    append(sentence.substring(lastIndex, match.range.first))
                }
                withStyle(
                    SpanStyle(
                        color = c.primary,
                        fontWeight = FontWeight.ExtraBold,
                        background = c.primary.copy(alpha = 0.14f)
                    )
                ) {
                    append(match.value)
                }
                lastIndex = match.range.last + 1
            }
            if (lastIndex < sentence.length) {
                append(sentence.substring(lastIndex))
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        color = c.textPrimary,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordEntryRevealedDetails(
    word: WordEntry,
    selectedAccent: Accent,
    playbackState: AudioPlaybackState,
    onSelectAccent: (Accent) -> Unit,
    onToggleFavorite: () -> Unit,
    onShowProvenance: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val ukVariant = word.pronunciationFor(Accent.UK)
    val usVariant = word.pronunciationFor(Accent.US)
    val isPlayingUk = playbackState is AudioPlaybackState.Playing &&
        playbackState.wordEntryId == word.id &&
        playbackState.accent == Accent.UK
    val isPlayingUs = playbackState is AudioPlaybackState.Playing &&
        playbackState.wordEntryId == word.id &&
        playbackState.accent == Accent.US

    val s = appStrings()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = word.lemma,
                        style = MaterialTheme.typography.displayMedium,
                        color = c.textPrimary
                    )
                    PosBadge(pos = word.partOfSpeech)
                }
                if (!word.variantLabel.isNullOrBlank()) {
                    Text(
                        text = s.format("comp_sense_prefix", "sense" to word.variantLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_toggle_button")
            ) {
                Icon(
                    imageVector = if (word.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (word.isFavorite) "Remove from favorites" else "Save to favorites",
                    tint = if (word.isFavorite) c.primary else c.textSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AccentAudioButton(
                accent = Accent.UK,
                ipa = word.ukIpa,
                isSelected = selectedAccent == Accent.UK,
                isPlayingThis = isPlayingUk,
                isAvailable = ukVariant != null || !word.ukIpa.isNullOrBlank(),
                onClick = { onSelectAccent(Accent.UK) },
                modifier = Modifier.weight(1f)
            )
            AccentAudioButton(
                accent = Accent.US,
                ipa = word.usIpa,
                isSelected = selectedAccent == Accent.US,
                isPlayingThis = isPlayingUs,
                isAvailable = usVariant != null || !word.usIpa.isNullOrBlank(),
                onClick = { onSelectAccent(Accent.US) },
                modifier = Modifier.weight(1f)
            )
        }

        if (playbackState is AudioPlaybackState.Unavailable) {
            Text(
                text = playbackState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = c.error
            )
        } else if (playbackState is AudioPlaybackState.Playing && playbackState.wordEntryId == word.id) {
            Text(
                text = s.format("comp_playing", "source" to playbackState.sourceLabel),
                style = MaterialTheme.typography.labelMedium,
                color = c.success
            )
        }

        if (!word.thaiPronunciation.isNullOrBlank() || !word.syllableText.isNullOrBlank()) {
            ClayCard(
                containerColor = c.surfaceSecondary,
                lipHeight = 2.dp,
                shadowElevation = 2.dp,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!word.thaiPronunciation.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = s.get("comp_thai_reading"),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary
                            )
                            Text(
                                text = word.thaiPronunciation,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                        }
                    }
                    if (!word.syllableText.isNullOrBlank()) {
                        Text(
                            text = s.format("comp_syllables_stress", "count" to (word.syllableCount ?: 1)),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                        SyllableStressChips(
                            syllableText = word.syllableText,
                            primaryStressIndex = word.stressPattern.primaryIndex,
                            secondaryStressIndex = word.stressPattern.secondaryIndex
                        )
                    }
                }
            }
        }

        val thaiMeanings = word.meanings.filter {
            it.languageCode.equals("th", ignoreCase = true) && it.definition.isNotBlank()
        }
        val fallbackEnMeanings = if (thaiMeanings.isEmpty()) word.meanings else emptyList()
        if (thaiMeanings.isNotEmpty() || fallbackEnMeanings.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.get("comp_meanings"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.primary
                )
                if (thaiMeanings.isEmpty()) {
                    Text(
                        text = s.get("comp_meaning_th_fallback"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.secondary
                    )
                }
                val displayedMeanings = if (thaiMeanings.isNotEmpty()) thaiMeanings else fallbackEnMeanings
                displayedMeanings.forEachIndexed { idx, meaning ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = c.primaryContainer,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = meaning.languageCode.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.success
                                )
                                if (!meaning.usageLabel.isNullOrBlank()) {
                                    Text(
                                        text = "• ${meaning.usageLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary
                                    )
                                }
                            }
                            Text(
                                text = meaning.definition,
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.textPrimary
                            )
                        }
                    }
                }
            }
        }

        if (word.examples.isNotEmpty()) {
            val primaryThaiGloss = thaiMeanings.firstOrNull()?.definition
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.get("comp_examples"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.success
                )
                word.examples.forEach { example ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.successContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, c.success.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HighlightedSentenceText(
                                sentence = example.sentence,
                                highlightedTerms = example.highlightedTerms
                            )
                            val thaiTranslationText = example.translation?.trim()?.takeIf { it.isNotEmpty() }
                                ?: primaryThaiGloss?.let { "($it)" }
                            if (!thaiTranslationText.isNullOrBlank()) {
                                HorizontalDivider(
                                    color = c.success.copy(alpha = 0.25f),
                                    thickness = 0.8.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = s.get("comp_example_th_prefix"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSuccessContainer
                                    )
                                    Text(
                                        text = thaiTranslationText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textPrimary.copy(alpha = 0.9f),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            word.cefrLevel?.let { CefrBadge(level = it) }
            word.verifiedOxfordLabels.forEach { OxfordBadge(label = it) }
            word.wordbookLabels
                .filterNot { it.startsWith("Oxford", ignoreCase = true) }
                .take(5)
                .forEach { bookLabel ->
                    Surface(
                        color = c.secondaryContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = bookLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            if (onShowProvenance != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.surfaceSecondary,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onShowProvenance)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Source & license provenance",
                            tint = c.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = s.get("common_source"),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun XpProgressBar(
    level: Int,
    title: String,
    currentLevelXp: Int,
    nextLevelXp: Int,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lv.$level • $title",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary
            )
            Text(
                text = "$currentLevelXp / $nextLevelXp XP",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = c.primary
            )
        }
        ClayProgressBar(
            progress = progressFraction,
            height = 12.dp,
            fillColor = c.primary,
            trackColor = c.surfaceSecondary
        )
    }
}
