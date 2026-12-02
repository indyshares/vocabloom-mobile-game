package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.audio.AudioPlaybackState
import com.example.domain.logic.SrsScheduler
import com.example.domain.model.Accent
import com.example.domain.model.ReviewRating
import com.example.domain.model.WordEntry
import com.example.ui.components.PosBadge
import com.example.ui.components.WordEntryRevealedDetails
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClaySrsRatingButton
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayElevation
import com.example.ui.theme.ClayRadius
import com.example.ui.theme.ClayTheme
import kotlin.math.abs

@Composable
internal fun ClayFlashcardFront(
    card: WordEntry,
    onFlip: () -> Unit,
    onPickReveal: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val s = appStrings()
    val shape = RoundedCornerShape(ClayRadius.dialog)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(ClayElevation.shadowLg, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
            .clip(shape)
            .background(c.primary.copy(alpha = if (c.isDark) 0.35f else 0.24f), shape)
            .padding(bottom = ClayElevation.lipLg)
    ) {
        Surface(
            onClick = onFlip,
            shape = shape,
            color = c.surfaceElevated,
            border = BorderStroke(1.5.dp, c.primary.copy(alpha = 0.38f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("flashcard_front_surface")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                c.surfaceElevated,
                                c.primaryContainer.copy(alpha = if (c.isDark) 0.25f else 0.42f)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (card.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = s.get("library_favorites"),
                        tint = if (card.isFavorite) c.primary else c.textSecondary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 26.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PosBadge(
                        pos = card.partOfSpeech,
                        modifier = Modifier.testTag("flashcard_front_pos")
                    )
                    Text(
                        text = card.lemma,
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("flashcard_front_headword")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ClayButton(
                        text = s.get("flashcards_pick_cta"),
                        style = ClayButtonStyle.PRIMARY,
                        onClick = onPickReveal,
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .testTag("flashcard_pick_button"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null
                            )
                        }
                    )
                    Text(
                        text = s.get("flashcards_flip_back"),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun ClayFlashcardBack(
    card: WordEntry,
    selectedAccent: Accent,
    playbackState: AudioPlaybackState,
    onFlipToFront: () -> Unit,
    onSelectAccent: (Accent) -> Unit,
    onToggleFavorite: () -> Unit,
    onShowProvenance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val s = appStrings()
    val shape = RoundedCornerShape(ClayRadius.dialog)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(ClayElevation.shadowLg, shape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
            .clip(shape)
            .background(c.secondary.copy(alpha = if (c.isDark) 0.35f else 0.24f), shape)
            .padding(bottom = ClayElevation.lipLg)
    ) {
        Surface(
            shape = shape,
            color = c.surfaceElevated,
            border = BorderStroke(1.5.dp, c.secondary.copy(alpha = 0.42f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("flashcard_revealed_surface")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayButton(
                        text = s.get("flashcards_flip_front"),
                        onClick = onFlipToFront,
                        style = ClayButtonStyle.OUTLINE,
                        cornerRadius = 50.dp,
                        minHeight = 44.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = null,
                                tint = c.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .widthIn(min = 176.dp, max = 240.dp)
                            .testTag("flashcard_flip_back_button")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                WordEntryRevealedDetails(
                    word = card,
                    selectedAccent = selectedAccent,
                    playbackState = playbackState,
                    onSelectAccent = onSelectAccent,
                    onToggleFavorite = onToggleFavorite,
                    onShowProvenance = onShowProvenance
                )
            }
        }
    }
}

@Composable
internal fun FlashcardSwipeStampOverlay(
    dx: Float,
    dy: Float,
    swipeThresholdPx: Float,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val horizontalDominant = abs(dx) >= abs(dy)
    val stampSpec: Triple<String, Color, Color>? = when {
        horizontalDominant && dx < -20f -> Triple(s.get("flashcards_swipe_next"), c.success, c.onSuccess)
        horizontalDominant && dx > 20f -> Triple(s.get("flashcards_swipe_prev"), c.primary, c.onPrimary)
        !horizontalDominant && dy < -20f -> Triple(s.get("flashcards_swipe_fav"), c.secondary, c.onSecondary)
        !horizontalDominant && dy > 20f -> Triple(s.get("flashcards_swipe_again"), c.error, c.onError)
        else -> null
    }
    val dragMag = if (horizontalDominant) abs(dx) else abs(dy)
    val stampAlpha = (dragMag / swipeThresholdPx).coerceIn(0f, 1f)
    if (stampSpec != null && stampAlpha > 0.12f) {
        val (label, bgColor, fgColor) = stampSpec
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor.copy(alpha = 0.94f * stampAlpha),
            border = BorderStroke(2.dp, fgColor.copy(alpha = 0.85f * stampAlpha)),
            modifier = modifier.shadow(6.dp, RoundedCornerShape(16.dp))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = fgColor,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
internal fun ClaySrsRatingBar(
    card: WordEntry,
    onRate: (ReviewRating) -> Unit,
    useTestTags: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val s = appStrings()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ClaySrsRatingButton(
            label = s.ratingLabel(ReviewRating.AGAIN),
            intervalHint = SrsScheduler.previewIntervalLabel(card.reviewState, ReviewRating.AGAIN),
            accentColor = c.error,
            containerColor = c.errorContainer,
            onClick = { onRate(ReviewRating.AGAIN) },
            modifier = Modifier
                .weight(1f)
                .then(if (useTestTags) Modifier.testTag("rate_again_button") else Modifier)
        )
        ClaySrsRatingButton(
            label = s.ratingLabel(ReviewRating.HARD),
            intervalHint = SrsScheduler.previewIntervalLabel(card.reviewState, ReviewRating.HARD),
            accentColor = c.onWarningContainer,
            containerColor = c.warningContainer,
            onClick = { onRate(ReviewRating.HARD) },
            modifier = Modifier
                .weight(1f)
                .then(if (useTestTags) Modifier.testTag("rate_hard_button") else Modifier)
        )
        ClaySrsRatingButton(
            label = s.ratingLabel(ReviewRating.GOOD),
            intervalHint = SrsScheduler.previewIntervalLabel(card.reviewState, ReviewRating.GOOD),
            accentColor = c.secondary,
            containerColor = c.secondaryContainer,
            onClick = { onRate(ReviewRating.GOOD) },
            modifier = Modifier
                .weight(1f)
                .then(if (useTestTags) Modifier.testTag("rate_good_button") else Modifier)
        )
        ClaySrsRatingButton(
            label = s.ratingLabel(ReviewRating.EASY),
            intervalHint = SrsScheduler.previewIntervalLabel(card.reviewState, ReviewRating.EASY),
            accentColor = c.success,
            containerColor = c.successContainer,
            onClick = { onRate(ReviewRating.EASY) },
            modifier = Modifier
                .weight(1f)
                .then(if (useTestTags) Modifier.testTag("rate_easy_button") else Modifier)
        )
    }
}

@Composable
internal fun FlashcardSessionSummary(
    cardsPicked: Int,
    cardsRated: Int,
    xpEarned: Int,
    onPlayAgain: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ClayElevatedCard(
            borderColor = c.warning.copy(alpha = 0.45f),
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = c.warningContainer,
                    border = BorderStroke(2.dp, c.warning.copy(alpha = 0.5f)),
                    modifier = Modifier.size(144.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_celebration_trophy),
                        contentDescription = stringResource(id = R.string.cd_trophy),
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = s.get("flashcards_round_complete"),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.textPrimary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.format(
                            "flashcards_round_summary",
                            "picked" to cardsPicked,
                            "rated" to cardsRated,
                            "xp" to xpEarned
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        ClayButton(
            text = s.get("flashcards_play_another"),
            style = ClayButtonStyle.PRIMARY,
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        ClayButton(
            text = s.get("flashcards_back_menu"),
            style = ClayButtonStyle.OUTLINE,
            onClick = onBackToMenu,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
