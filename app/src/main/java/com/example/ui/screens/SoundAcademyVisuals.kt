package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Accent
import com.example.domain.model.MannerOfArticulation
import com.example.domain.model.PhonemeCategory
import com.example.domain.model.PhonemeSpec
import com.example.domain.model.PitchContourKind
import com.example.domain.model.PlaceOfArticulation
import com.example.domain.model.ReferenceAccent
import com.example.domain.model.SoundAudioOrigin
import com.example.domain.model.SoundPlaybackStatus
import com.example.domain.model.VoicingType
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.IpaFontFamily

@Composable
fun IpaText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = ClayTheme.colors.textPrimary,
    fontWeight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = 2
) {
    Text(
        text = text,
        style = style.copy(fontFamily = IpaFontFamily, fontWeight = fontWeight),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun AccentReferenceBanner(
    activeAccent: Accent,
    onSelectAccent: (Accent) -> Unit,
    ukStudioInstalled: Boolean,
    usStudioInstalled: Boolean,
    isThai: Boolean,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val ref = ReferenceAccent.fromAccent(activeAccent)
    val studioReady = if (activeAccent == Accent.UK) ukStudioInstalled else usStudioInstalled

    ClayCard(
        containerColor = c.surface,
        borderColor = c.secondary.copy(alpha = 0.45f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayFilterChip(
                    selected = activeAccent == Accent.UK,
                    onClick = { onSelectAccent(Accent.UK) },
                    label = "UK • SSBE / RP",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sa_accent_uk")
                )
                ClayFilterChip(
                    selected = activeAccent == Accent.US,
                    onClick = { onSelectAccent(Accent.US) },
                    label = "US • General American",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sa_accent_us")
                )
            }
            Text(
                text = if (isThai) {
                    "สำเนียงอ้างอิงที่เลือก: ${ref.titleTh} • ${if (studioReady) "เสียงแพ็กเสริมติดตั้งแล้ว" else "ใช้เสียง CC0 ในแอป + TTS เสริม"}"
                } else {
                    "Reference: ${ref.titleEn} • ${if (studioReady) "Studio Audio Installed" else "Bundled CC0 Cues + Supplementary TTS"}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary
            )
        }
    }
}

@Composable
fun AudioPlaybackOriginBadge(
    status: SoundPlaybackStatus,
    isThai: Boolean,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val (label, bg, fg) = when (status.origin) {
        SoundAudioOrigin.INSTALLED_STUDIO_PACK -> Triple(
            if (isThai) "แพ็กเสียงสตูดิโอออฟไลน์" else "Installed Studio Pack",
            c.successContainer,
            c.onSuccessContainer
        )
        SoundAudioOrigin.BUNDLED_CC0_CUE -> Triple(
            if (isThai) "เสียงฝึกสัทศาสตร์ CC0 ในแอป" else "Bundled CC0 Phonetic Cue",
            c.primaryContainer,
            c.onPrimaryContainer
        )
        SoundAudioOrigin.SUPPLEMENTARY_TTS -> Triple(
            if (isThai) "เสียงสังเคราะห์เสริม (Supplementary TTS)" else "Supplementary TTS Voice",
            c.secondaryContainer,
            c.onSecondaryContainer
        )
    }
    ClayStatPill(
        text = if (status.isPlaying) "$label • ${status.activeLabel}" else label,
        accentColor = fg,
        containerColor = bg,
        modifier = modifier
    )
}

@Composable
fun ArticulatoryMouthDiagram(
    phoneme: PhonemeSpec,
    accent: Accent,
    isThai: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val primary = c.primary
    val accentBlue = c.secondary
    val warnRed = c.warning
    val trackBg = c.surfaceSecondary
    val outline = c.textSecondary

    ClayCard(
        containerColor = c.surface,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sa_mouth_diagram")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.primaryContainer,
                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            IpaText(
                                text = phoneme.displayIpa(accent),
                                style = MaterialTheme.typography.headlineSmall,
                                color = c.onPrimaryContainer
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "${phoneme.exampleWord(accent)}  ${phoneme.exampleIpa(accent)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = IpaFontFamily, fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = if (isThai) {
                                "${phoneme.place.labelTh} • ${phoneme.manner.labelTh}"
                            } else {
                                "${phoneme.place.labelEn} • ${phoneme.manner.labelEn}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClayIconButton(
                        onClick = onPlayNormal,
                        containerColor = c.primaryContainer,
                        size = 48.dp,
                        modifier = Modifier.testTag("sa_diagram_play_normal")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen", tint = c.onPrimaryContainer)
                    }
                    ClayIconButton(
                        onClick = onPlaySlow,
                        containerColor = c.secondaryContainer,
                        size = 48.dp,
                        modifier = Modifier.testTag("sa_diagram_play_slow")
                    ) {
                        Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "Listen slowly", tint = c.onSecondaryContainer)
                    }
                }
            }

            // Custom Sagittal Vocal Tract & Tongue Position Diagram
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = trackBg,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        val w = size.width
                        val h = size.height

                        // Palate roof arc (lips -> alveolar ridge -> hard palate -> soft palate -> throat)
                        val roofPath = Path().apply {
                            moveTo(w * 0.14f, h * 0.25f) // upper lip
                            lineTo(w * 0.24f, h * 0.26f) // upper teeth
                            quadraticTo(w * 0.36f, h * 0.16f, w * 0.56f, h * 0.17f) // alveolar & hard palate
                            quadraticTo(w * 0.78f, h * 0.18f, w * 0.84f, h * 0.42f) // velum & pharynx
                            lineTo(w * 0.84f, h * 0.90f)
                        }
                        drawPath(
                            path = roofPath,
                            color = outline,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Nasal passage hint for NASAL sounds
                        if (phoneme.manner == MannerOfArticulation.NASAL) {
                            drawLine(
                                color = accentBlue,
                                start = Offset(w * 0.72f, h * 0.24f),
                                end = Offset(w * 0.22f, h * 0.10f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Lower jaw / chin floor
                        val floorPath = Path().apply {
                            moveTo(w * 0.15f, h * 0.66f)
                            lineTo(w * 0.24f, h * 0.66f)
                            lineTo(w * 0.66f, h * 0.74f)
                            lineTo(w * 0.68f, h * 0.92f)
                        }
                        drawPath(
                            path = floorPath,
                            color = outline,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )

                        // Active articulation contact point based on place or vowel height
                        val targetX = when (phoneme.place) {
                            PlaceOfArticulation.BILABIAL -> w * 0.15f
                            PlaceOfArticulation.LABIODENTAL -> w * 0.21f
                            PlaceOfArticulation.DENTAL -> w * 0.25f
                            PlaceOfArticulation.ALVEOLAR -> w * 0.34f
                            PlaceOfArticulation.POST_ALVEOLAR -> w * 0.43f
                            PlaceOfArticulation.PALATAL -> w * 0.55f
                            PlaceOfArticulation.VELAR -> w * 0.70f
                            PlaceOfArticulation.GLOTTAL -> w * 0.77f
                            PlaceOfArticulation.VOWEL_SPACE -> w * (0.28f + phoneme.vowelChartX * 0.40f)
                        }
                        val targetY = if (phoneme.category == PhonemeCategory.CONSONANT) {
                            when (phoneme.place) {
                                PlaceOfArticulation.GLOTTAL -> h * 0.80f
                                PlaceOfArticulation.BILABIAL, PlaceOfArticulation.LABIODENTAL -> h * 0.44f
                                else -> h * 0.24f
                            }
                        } else {
                            h * (0.30f + phoneme.vowelChartY * 0.34f)
                        }

                        // Tongue posture curve reaching toward targetX/targetY
                        val tonguePath = Path().apply {
                            moveTo(w * 0.64f, h * 0.82f)
                            quadraticTo(
                                (w * 0.64f + targetX) * 0.52f,
                                targetY + h * 0.08f,
                                targetX.coerceAtLeast(w * 0.24f),
                                targetY.coerceAtLeast(h * 0.25f)
                            )
                            quadraticTo(w * 0.26f, h * 0.64f, w * 0.56f, h * 0.69f)
                        }
                        drawPath(
                            path = tonguePath,
                            color = primary,
                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Contact / constriction pulse marker
                        drawCircle(
                            color = if (phoneme.voicing == VoicingType.VOICED) primary else accentBlue,
                            radius = 12f,
                            center = Offset(targetX, targetY)
                        )

                        // Vocal fold vibration indicator at glottis
                        val glottisColor = if (phoneme.voicing != VoicingType.VOICELESS) warnRed else outline.copy(alpha = 0.35f)
                        drawCircle(
                            color = glottisColor,
                            radius = if (phoneme.voicing != VoicingType.VOICELESS) 11f else 7f,
                            center = Offset(w * 0.77f, h * 0.84f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ClayStatPill(
                            text = if (isThai) phoneme.voicing.labelTh else phoneme.voicing.labelEn,
                            accentColor = if (phoneme.voicing == VoicingType.VOICED) c.primary else c.secondary,
                            containerColor = c.surface
                        )
                    }
                    if (phoneme.isRounded) {
                        ClayStatPill(
                            text = if (isThai) "ห่อริมฝีปาก" else "Rounded lips",
                            accentColor = c.secondary,
                            containerColor = c.surface,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    }
                }
            }

            // Articulators, Airflow & Thai Learner Tip
            Text(
                text = if (isThai) "ตำแหน่งอวัยวะ: ${phoneme.articulatorsTh}" else "Articulators: ${phoneme.articulatorsEn}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = c.textPrimary
            )
            Text(
                text = if (isThai) "ลมและการสั่น: ${phoneme.airflowTipTh}" else "Airflow: ${phoneme.airflowTipEn}",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            if (phoneme.thaiPitfallNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "จุดที่คนไทยมักสับสน: ${phoneme.thaiPitfallNote}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onWarningContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            if (phoneme.accentDifferenceNoteTh.isNotBlank() && phoneme.accentDifferenceNoteTh != "ออกเสียงเหมือนกันทั้ง UK และ US") {
                Text(
                    text = if (isThai) {
                        "ความต่าง UK/US: ${phoneme.accentDifferenceNoteTh}"
                    } else {
                        "UK/US Note: ${phoneme.accentDifferenceNoteEn}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveIpaExplorerCard(
    phonemes: List<PhonemeSpec>,
    accent: Accent,
    selectedPhoneme: PhonemeSpec?,
    onSelectPhoneme: (PhonemeSpec) -> Unit,
    isThai: Boolean,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    var subTab by remember { mutableIntStateOf(0) } // 0 = Consonants (24), 1 = Vowels (20)

    val consonants = remember(phonemes) {
        phonemes.filter { it.category == PhonemeCategory.CONSONANT }
    }
    val monophthongs = remember(phonemes) {
        phonemes.filter { it.category == PhonemeCategory.MONOPHTHONG }
    }
    val diphthongs = remember(phonemes) {
        phonemes.filter { it.category == PhonemeCategory.DIPHTHONG }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClayFilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = if (isThai) "พยัญชนะ 24 เสียง" else "24 Consonants",
                modifier = Modifier.weight(1f).testTag("sa_chart_tab_consonants")
            )
            ClayFilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = if (isThai) "สระ 20 เสียง" else "20 Vowels",
                modifier = Modifier.weight(1f).testTag("sa_chart_tab_vowels")
            )
        }

        if (subTab == 0) {
            val groups = listOf(
                MannerOfArticulation.PLOSIVE to (if (isThai) "Plosives (เสียงกักระเบิด)" else "Plosives"),
                MannerOfArticulation.FRICATIVE to (if (isThai) "Fricatives (เสียงเสียดแทรก)" else "Fricatives"),
                MannerOfArticulation.AFFRICATE to (if (isThai) "Affricates (กักเสียดแทรก)" else "Affricates"),
                MannerOfArticulation.NASAL to (if (isThai) "Nasals (นาสิก)" else "Nasals"),
                MannerOfArticulation.APPROXIMANT to (if (isThai) "Approximants (เสียงเปิด)" else "Approximants")
            )
            groups.forEach { (manner, title) ->
                val list = consonants.filter { it.manner == manner }
                if (list.isNotEmpty()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        list.forEach { ph ->
                            PhonemeTileButton(
                                phoneme = ph,
                                accent = accent,
                                isSelected = selectedPhoneme?.id == ph.id,
                                onClick = { onSelectPhoneme(ph) }
                            )
                        }
                    }
                }
            }
        } else {
            // Vowel Quadrilateral Visual Map
            ClayCard(
                containerColor = c.surface,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isThai) "ผังตำแหน่งลิ้นสระ (หน้า-กลาง-หลัง / สูง-ต่ำ)" else "Vowel Quadrilateral (Front-Central-Back / Close-Open)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val topLeft = Offset(w * 0.10f, h * 0.14f)
                        val topRight = Offset(w * 0.90f, h * 0.14f)
                        val botRight = Offset(w * 0.90f, h * 0.86f)
                        val botLeft = Offset(w * 0.34f, h * 0.86f)
                        val quad = Path().apply {
                            moveTo(topLeft.x, topLeft.y)
                            lineTo(topRight.x, topRight.y)
                            lineTo(botRight.x, botRight.y)
                            lineTo(botLeft.x, botLeft.y)
                            close()
                        }
                        drawPath(quad, color = c.border, style = Stroke(width = 3f))
                        drawLine(
                            color = c.border.copy(alpha = 0.5f),
                            start = Offset(w * 0.22f, h * 0.50f),
                            end = Offset(w * 0.90f, h * 0.50f),
                            strokeWidth = 2f
                        )
                        monophthongs.forEach { ph ->
                            val x = w * (0.14f + ph.vowelChartX * 0.72f)
                            val y = h * (0.18f + ph.vowelChartY * 0.64f)
                            val active = selectedPhoneme?.id == ph.id
                            drawCircle(
                                color = if (active) c.primary else c.secondary,
                                radius = if (active) 13f else 8f,
                                center = Offset(x, y)
                            )
                        }
                        diphthongs.forEach { ph ->
                            val sx = w * (0.14f + ph.vowelChartX * 0.72f)
                            val sy = h * (0.18f + ph.vowelChartY * 0.64f)
                            val ex = w * (0.14f + (ph.glideEndX ?: ph.vowelChartX) * 0.72f)
                            val ey = h * (0.18f + (ph.glideEndY ?: ph.vowelChartY) * 0.64f)
                            val active = selectedPhoneme?.id == ph.id
                            drawLine(
                                color = if (active) c.primary else c.warning.copy(alpha = 0.65f),
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = if (active) 5f else 2.5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            Text(
                text = if (isThai) "สระเดี่ยว 12 เสียง (Monophthongs)" else "12 Monophthongs",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monophthongs.forEach { ph ->
                    PhonemeTileButton(
                        phoneme = ph,
                        accent = accent,
                        isSelected = selectedPhoneme?.id == ph.id,
                        onClick = { onSelectPhoneme(ph) }
                    )
                }
            }

            Text(
                text = if (isThai) "สระประสม 8 เสียง (Diphthongs)" else "8 Diphthongs",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                diphthongs.forEach { ph ->
                    PhonemeTileButton(
                        phoneme = ph,
                        accent = accent,
                        isSelected = selectedPhoneme?.id == ph.id,
                        onClick = { onSelectPhoneme(ph) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhonemeTileButton(
    phoneme: PhonemeSpec,
    accent: Accent,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val c = ClayTheme.colors
    val bg = when {
        isSelected -> c.primaryContainer
        phoneme.voicing == VoicingType.VOICED -> c.secondaryContainer.copy(alpha = 0.45f)
        else -> c.surface
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) c.primary else c.border
        ),
        modifier = Modifier
            .size(width = 76.dp, height = 60.dp)
            .clickable(onClick = onClick)
            .testTag("sa_phoneme_tile_${phoneme.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IpaText(
                text = phoneme.displayIpa(accent),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color = if (isSelected) c.onPrimaryContainer else c.textPrimary
            )
            Text(
                text = phoneme.exampleWord(accent),
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IntonationContourCanvas(
    contour: PitchContourKind,
    isThai: Boolean,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val (title, note) = when (contour) {
        PitchContourKind.RISING -> Pair(
            if (isThai) "ทำนองเสียงขึ้นสูง (Rising ↗)" else "Rising Pitch Contour ↗",
            if (isThai) "ต่างจากวรรณยุกต์ไทยตรงที่ไม่ได้เปลี่ยนความหมายคำ แต่ใช้แสดงคำถาม Yes/No หรือความไม่แน่ใจ" else "Signals yes/no curiosity or unfinished thoughts."
        )
        PitchContourKind.FALLING -> Pair(
            if (isThai) "ทำนองเสียงลงต่ำ (Falling ↘)" else "Falling Pitch Contour ↘",
            if (isThai) "ให้ความรู้สึกมั่นใจ ชัดเจน และจบประโยคบอกเล่า/คำถาม Wh-" else "Signals certainty, statements, and Wh-questions."
        )
        PitchContourKind.FALL_RISE -> Pair(
            if (isThai) "ทำนองลงแล้วขึ้น (Fall-Rise ↘↗)" else "Fall-Rise Pitch Contour ↘↗",
            if (isThai) "สื่อความสุภาพ แฝงความลังเล หรือมีข้อแม้" else "Signals politeness, reservation, or partial contrast."
        )
        PitchContourKind.LEVEL_STRESS -> Pair(
            if (isThai) "จังหวะเน้นคำสำคัญ (Stress-timed)" else "Stress-Timed Beat Pattern",
            if (isThai) "พยางค์ที่เน้นดังชัด ยาว และสูงกว่าพยางค์อ่อน" else "Stressed beats stay steady while weak syllables compress."
        )
    }

    ClayCard(
        containerColor = c.surfaceSecondary.copy(alpha = 0.65f),
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(c.border, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 2f)
                val p = Path()
                when (contour) {
                    PitchContourKind.RISING -> {
                        p.moveTo(w * 0.06f, h * 0.72f)
                        p.cubicTo(w * 0.45f, h * 0.72f, w * 0.65f, h * 0.48f, w * 0.94f, h * 0.16f)
                    }
                    PitchContourKind.FALLING -> {
                        p.moveTo(w * 0.06f, h * 0.24f)
                        p.cubicTo(w * 0.48f, h * 0.28f, w * 0.65f, h * 0.60f, w * 0.94f, h * 0.84f)
                    }
                    PitchContourKind.FALL_RISE -> {
                        p.moveTo(w * 0.06f, h * 0.28f)
                        p.cubicTo(w * 0.36f, h * 0.86f, w * 0.64f, h * 0.84f, w * 0.94f, h * 0.24f)
                    }
                    PitchContourKind.LEVEL_STRESS -> {
                        p.moveTo(w * 0.06f, h * 0.66f)
                        p.lineTo(w * 0.24f, h * 0.22f)
                        p.lineTo(w * 0.42f, h * 0.72f)
                        p.lineTo(w * 0.60f, h * 0.24f)
                        p.lineTo(w * 0.78f, h * 0.70f)
                        p.lineTo(w * 0.94f, h * 0.34f)
                    }
                }
                drawPath(p, color = c.primary, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
            Text(text = note, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        }
    }
}
