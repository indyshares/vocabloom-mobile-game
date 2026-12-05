package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.speech.SpeechCaptureState
import com.example.domain.logic.PronunciationCheckResult
import com.example.domain.logic.PronunciationGrade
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
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.IpaFontFamily
import kotlin.math.abs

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

@DrawableRes
fun resolveFrontMouthDrawableRes(phoneme: PhonemeSpec): Int {
    return when {
        phoneme.place == PlaceOfArticulation.BILABIAL -> R.drawable.sa_mouth_front_bilabial
        phoneme.place == PlaceOfArticulation.LABIODENTAL -> R.drawable.sa_mouth_front_labiodental
        phoneme.place == PlaceOfArticulation.DENTAL -> R.drawable.sa_mouth_front_dental
        phoneme.isRounded -> R.drawable.sa_mouth_front_rounded
        phoneme.vowelChartY >= 0.58f -> R.drawable.sa_mouth_front_open
        else -> R.drawable.sa_mouth_front_spread
    }
}

@Composable
fun AccentReferenceBanner(
    activeAccent: Accent,
    onSelectAccent: (Accent) -> Unit,
    ukStudioInstalled: Boolean,
    usStudioInstalled: Boolean,
    isThai: Boolean,
    modifier: Modifier = Modifier,
    playbackSpeed: Float? = null,
    onSelectSpeed: ((Float) -> Unit)? = null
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
            if (playbackSpeed != null && onSelectSpeed != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isThai) "ความเร็วเสียง (HVPT):" else "Speed:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textSecondary
                    )
                    listOf(0.7f to "0.7x", 1.0f to "1.0x", 1.15f to "1.15x").forEach { (spd, label) ->
                        ClayFilterChip(
                            selected = abs(playbackSpeed - spd) < 0.04f,
                            onClick = { onSelectSpeed(spd) },
                            label = label,
                            modifier = Modifier.testTag("sa_speed_${label.replace('.', '_')}")
                        )
                    }
                }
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

    val frontDrawable = remember(phoneme.id) { resolveFrontMouthDrawableRes(phoneme) }
    val frontLabel = remember(phoneme.id, isThai) {
        when (frontDrawable) {
            R.drawable.sa_mouth_front_bilabial -> if (isThai) "ริมฝีปากประกบคู่" else "Lips Pressed"
            R.drawable.sa_mouth_front_labiodental -> if (isThai) "ฟันบนแตะปากล่าง" else "Upper Teeth + Lip"
            R.drawable.sa_mouth_front_dental -> if (isThai) "ปลายลิ้นระหว่างฟัน" else "Tongue Between Teeth"
            R.drawable.sa_mouth_front_rounded -> if (isThai) "ห่อริมฝีปากกลม" else "Rounded Lips"
            R.drawable.sa_mouth_front_open -> if (isThai) "อ้าปากลดขากรรไกร" else "Open Dropped Jaw"
            else -> if (isThai) "คลี่ริมฝีปากออกข้าง" else "Spread Relaxed Lips"
        }
    }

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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = IpaFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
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
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listen",
                            tint = c.onPrimaryContainer
                        )
                    }
                    ClayIconButton(
                        onClick = onPlaySlow,
                        containerColor = c.secondaryContainer,
                        size = 48.dp,
                        modifier = Modifier.testTag("sa_diagram_play_slow")
                    ) {
                        Icon(
                            Icons.Rounded.SlowMotionVideo,
                            contentDescription = "Listen slowly",
                            tint = c.onSecondaryContainer
                        )
                    }
                }
            }

            // Dual-View Articulator Studio: Left Sagittal Tract (CC0 Vector + Dynamic Tongue/Glottis Overlay) + Right Front Lip Posture (CC0 Vector)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = trackBg,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .weight(1.45f)
                        .height(164.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.sa_sagittal_base),
                            contentDescription = if (isThai) "ภาพตัดขวางช่องปากและลิ้น (CC0)" else "Sagittal vocal tract diagram (CC0)",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            val w = size.width
                            val h = size.height

                            // Nasal passage highlight for NASAL sounds
                            if (phoneme.manner == MannerOfArticulation.NASAL) {
                                drawLine(
                                    color = accentBlue,
                                    start = Offset(w * 0.68f, h * 0.28f),
                                    end = Offset(w * 0.28f, h * 0.22f),
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                            }

                            val targetX = when (phoneme.place) {
                                PlaceOfArticulation.BILABIAL -> w * 0.22f
                                PlaceOfArticulation.LABIODENTAL -> w * 0.26f
                                PlaceOfArticulation.DENTAL -> w * 0.29f
                                PlaceOfArticulation.ALVEOLAR -> w * 0.36f
                                PlaceOfArticulation.POST_ALVEOLAR -> w * 0.44f
                                PlaceOfArticulation.PALATAL -> w * 0.54f
                                PlaceOfArticulation.VELAR -> w * 0.66f
                                PlaceOfArticulation.GLOTTAL -> w * 0.72f
                                PlaceOfArticulation.VOWEL_SPACE -> w * (0.31f + phoneme.vowelChartX * 0.34f)
                            }
                            val targetY = if (phoneme.category == PhonemeCategory.CONSONANT) {
                                when (phoneme.place) {
                                    PlaceOfArticulation.GLOTTAL -> h * 0.78f
                                    PlaceOfArticulation.BILABIAL, PlaceOfArticulation.LABIODENTAL -> h * 0.50f
                                    else -> h * 0.34f
                                }
                            } else {
                                h * (0.36f + phoneme.vowelChartY * 0.30f)
                            }

                            // Active tongue posture arc
                            val tonguePath = Path().apply {
                                moveTo(w * 0.62f, h * 0.74f)
                                quadraticTo(
                                    (w * 0.62f + targetX) * 0.52f,
                                    targetY + h * 0.06f,
                                    targetX.coerceAtLeast(w * 0.27f),
                                    targetY.coerceAtLeast(h * 0.35f)
                                )
                                quadraticTo(w * 0.30f, h * 0.66f, w * 0.55f, h * 0.70f)
                            }
                            drawPath(
                                path = tonguePath,
                                color = primary.copy(alpha = 0.9f),
                                style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            // Contact / constriction marker + outer halo
                            val pulseColor = if (phoneme.voicing == VoicingType.VOICED) primary else accentBlue
                            drawCircle(
                                color = pulseColor.copy(alpha = 0.24f),
                                radius = 17f,
                                center = Offset(targetX, targetY)
                            )
                            drawCircle(
                                color = pulseColor,
                                radius = 9.5f,
                                center = Offset(targetX, targetY)
                            )

                            // Vocal fold vibration indicator at glottis
                            val voiced = phoneme.voicing != VoicingType.VOICELESS
                            if (voiced) {
                                drawCircle(
                                    color = warnRed.copy(alpha = 0.25f),
                                    radius = 15f,
                                    center = Offset(w * 0.72f, h * 0.80f)
                                )
                            }
                            drawCircle(
                                color = if (voiced) warnRed else Color.Gray.copy(alpha = 0.4f),
                                radius = if (voiced) 8.5f else 6f,
                                center = Offset(w * 0.72f, h * 0.80f)
                            )
                        }
                        Text(
                            text = if (isThai) "ภาพตัดขวางลิ้น" else "Sagittal View",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = c.textSecondary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                // Front Lip & Teeth View (CC0 VectorDrawable)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = trackBg,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(164.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isThai) "รูปปากด้านหน้า" else "Front Mouth",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = c.textSecondary
                        )
                        Image(
                            painter = painterResource(id = frontDrawable),
                            contentDescription = frontLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 2.dp)
                                .testTag("sa_front_mouth_image")
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = frontLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Voicing & Lip Rounding Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayStatPill(
                    text = if (isThai) phoneme.voicing.labelTh else phoneme.voicing.labelEn,
                    accentColor = if (phoneme.voicing != VoicingType.VOICELESS) c.warning else c.secondary,
                    containerColor = if (phoneme.voicing != VoicingType.VOICELESS) c.warningContainer else c.secondaryContainer
                )
                if (phoneme.isRounded) {
                    ClayStatPill(
                        text = if (isThai) "ห่อปาก" else "Rounded",
                        accentColor = c.secondary,
                        containerColor = c.secondaryContainer
                    )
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
                        text = if (isThai) "จุดที่คนไทยมักสับสน: ${phoneme.thaiPitfallNote}" else "Thai Learner Tip: ${phoneme.thaiPitfallNote}",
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

@Composable
fun LiveSpeechPracticeCard(
    targetWord: String,
    targetIpa: String,
    captureState: SpeechCaptureState,
    pronResult: PronunciationCheckResult?,
    isThai: Boolean,
    onStartCheck: () -> Unit,
    onStopCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val context = LocalContext.current
    var micDenied by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDenied = false
            onStartCheck()
        } else {
            micDenied = true
        }
    }

    val isListening = captureState is SpeechCaptureState.Listening
    ClayCard(
        containerColor = c.secondaryContainer.copy(alpha = 0.35f),
        borderColor = c.secondary.copy(alpha = 0.45f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isThai) "เช็กเสียงจริงด้วยไมโครโฟน" else "Live Mic Pronunciation Check",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    Text(
                        text = "$targetWord  $targetIpa",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = IpaFontFamily),
                        color = c.primary
                    )
                }
                ClayButton(
                    text = if (isListening) {
                        if (isThai) "หยุด" else "Stop"
                    } else {
                        if (isThai) "พูดคำนี้" else "Speak"
                    },
                    onClick = {
                        if (isListening) {
                            onStopCheck()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartCheck() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    style = if (isListening) ClayButtonStyle.PRIMARY else ClayButtonStyle.SECONDARY,
                    minHeight = 48.dp,
                    modifier = Modifier.testTag("sa_live_mic_check_btn"),
                    leadingIcon = {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isListening) c.onPrimary else c.onSecondary
                        )
                    }
                )
            }

            if (isListening) {
                Text(
                    text = if (isThai) "กำลังฟังเสียงของคุณ..." else "Listening for \"$targetWord\"...",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.primary
                )
            }
            if (micDenied) {
                Text(
                    text = if (isThai) "กรุณาอนุญาตไมโครโฟนเพื่อตรวจการออกเสียง" else "Allow microphone permission to analyze your pronunciation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.warning
                )
            }
            if (captureState is SpeechCaptureState.Error) {
                Text(
                    text = if (isThai) "ยังไม่จับเสียงได้ชัดเจน ลองแตะ 'พูดคำนี้' อีกครั้ง" else "No speech detected clearly — tap Speak to try again.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.warning
                )
            }

            AnimatedVisibility(visible = pronResult != null && pronResult.targetWord.equals(targetWord, ignoreCase = true)) {
                pronResult?.let { res ->
                    val gradeColor = when (res.grade) {
                        PronunciationGrade.EXCELLENT -> c.success
                        PronunciationGrade.GOOD -> c.primary
                        PronunciationGrade.NEEDS_PRACTICE -> c.warning
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_live_mic_result")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isThai) "คำที่ได้ยิน: \"${res.recognizedText}\"" else "Heard: \"${res.recognizedText}\"",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary
                                )
                                ClayStatPill(
                                    text = "${res.scorePercent}%",
                                    accentColor = gradeColor,
                                    containerColor = c.surfaceSecondary
                                )
                            }
                            ClayProgressBar(
                                progress = (res.scorePercent / 100f).coerceIn(0f, 1f),
                                height = 6.dp,
                                fillColor = gradeColor,
                                trackColor = c.surfaceSecondary
                            )
                            val tip = if (isThai) res.diagnosticTipTh else res.diagnosticTipEn
                            if (!tip.isNullOrBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.TipsAndUpdates,
                                        contentDescription = null,
                                        tint = c.warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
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
                modifier = Modifier
                    .weight(1f)
                    .testTag("sa_chart_tab_consonants")
            )
            ClayFilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = if (isThai) "สระ 20 เสียง" else "20 Vowels",
                modifier = Modifier
                    .weight(1f)
                    .testTag("sa_chart_tab_vowels")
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
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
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
