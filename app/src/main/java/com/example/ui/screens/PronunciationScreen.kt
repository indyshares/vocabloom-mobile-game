package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.audio.AudioPlaybackState
import com.example.data.speech.SpeechCaptureState
import com.example.domain.logic.PronunciationGrade
import com.example.domain.model.Accent
import com.example.domain.model.AppLanguage
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MotionQuality
import com.example.ui.components.CefrBadge
import com.example.ui.components.GameConfigureDialog
import com.example.ui.components.PosBadge
import com.example.ui.components.SyllableStressChips
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStageCard
import com.example.ui.components.designsystem.AppLessonTopBar
import com.example.ui.components.designsystem.LessonResultCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.PronunciationViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PronunciationScreen(
    viewModel: PronunciationViewModel,
    onBack: () -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val ttsMeta by viewModel.ttsEngineMeta.collectAsStateWithLifecycle()
    val captureState by viewModel.captureState.collectAsStateWithLifecycle()
    val voskInstalled by viewModel.voskModelInstalled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val s = appStrings()
    val c = ClayTheme.colors
    var showTtsEngineDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    fun requestMicAndStartCheck() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startPronunciationCheck()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val pronProgress = if (state.entries.isNotEmpty()) {
                ((state.currentIndex + 1).toFloat() / state.entries.size.toFloat()).coerceIn(0f, 1f)
            } else 0f
            AppLessonTopBar(
                progress = if (state.isComplete) 1f else pronProgress,
                xpEarned = state.xpEarned,
                hasActiveConfig = state.activeFilter.hasAnyFilter || state.slowMode,
                onClose = onBack,
                onOpenConfig = { viewModel.setFilterSheetVisible(true) },
                closeContentDescription = s.get("common_close"),
                configTestTag = "pron_filter_button",
                progressColor = c.success,
                trailingLabel = null
            )

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.isComplete -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LessonResultCard(
                            title = s.get("pron_finished"),
                            subtitle = s.format(
                                "pron_score_summary",
                                "count" to state.entries.size,
                                "xp" to state.xpEarned
                            ),
                            xpEarned = state.xpEarned,
                            coinsEarned = (state.entries.size * 3).coerceAtLeast(10),
                            accuracyPercent = 100,
                            streakDays = 1,
                            primaryLabel = s.get("session_choice_replay_cta"),
                            onPrimary = { viewModel.replaySession() },
                            secondaryLabel = s.get("quiz_back_menu"),
                            onSecondary = onBack
                        )
                        ClayButton(
                            text = s.get("quiz_start_new_set_cta"),
                            style = ClayButtonStyle.OUTLINE,
                            onClick = { viewModel.startNewSession() },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pron_start_new_button")
                        )
                    }
                }
                state.currentEntry == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ClayEmptyState(
                            title = s.get("flashcards_empty_title"),
                            subtitle = s.get("flashcards_empty_subtitle"),
                            iconBadge = {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = c.secondary,
                                    modifier = Modifier.size(34.dp)
                                )
                            },
                            primaryActionLabel = s.get("flashcards_reset_filters"),
                            onPrimaryAction = { viewModel.resetFilters() }
                        )
                    }
                }
                else -> {
                    val entry = state.currentEntry!!
                    val activeIpa = entry.ipaFor(state.selectedAccent)
                        ?: entry.ukIpa
                        ?: entry.usIpa
                    val isPlayingWord = playbackState is AudioPlaybackState.Playing

                    // Strict zero-scroll full-screen viewport body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Hero Soft 3D Clay Studio Card (stretches gracefully via weight(1f))
                        ClayStageCard(
                            accentColor = c.secondary,
                            containerColor = c.surfaceElevated,
                            borderColor = c.secondary.copy(alpha = 0.40f),
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val compactHeight = maxHeight < 250.dp
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                // Top Meta Row: POS + CEFR + Active Accent/Speed Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PosBadge(pos = entry.partOfSpeech)
                                        entry.cefrLevel?.let { CefrBadge(level = it) }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VocabloomAnimatedMascot(
                                            animationState = MascotAnimationState.IDLE,
                                            equippedCosmetics = equippedCosmetics,
                                            motionQuality = motionQuality,
                                            size = 34.dp,
                                            listenToReactionBus = true,
                                            showStateBadge = false,
                                            modifier = Modifier.testTag("pron_mascot_buddy")
                                        )
                                        Surface(
                                            onClick = { viewModel.setFilterSheetVisible(true) },
                                            shape = RoundedCornerShape(50),
                                            color = c.secondaryContainer,
                                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.40f)),
                                            modifier = Modifier.testTag("pron_active_audio_pill")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Tune,
                                                    contentDescription = null,
                                                    tint = c.onSecondaryContainer,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${state.selectedAccent.displayLabel} • ${if (state.slowMode) "0.7x" else "1.0x"}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = c.onSecondaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                // Center Word Showcase
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 2.dp else 4.dp)
                                ) {
                                    Text(
                                        text = entry.lemma,
                                        style = (if (compactHeight) {
                                            MaterialTheme.typography.headlineMedium
                                        } else {
                                            MaterialTheme.typography.displayMedium
                                        }).copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = if (compactHeight) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!activeIpa.isNullOrBlank()) {
                                        Text(
                                            text = activeIpa,
                                            style = (if (compactHeight) {
                                                MaterialTheme.typography.bodyMedium
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            }).copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = c.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!entry.thaiPronunciation.isNullOrBlank()) {
                                        Text(
                                            text = s.format("pron_read_as", "thai" to entry.thaiPronunciation),
                                            style = (if (compactHeight) {
                                                MaterialTheme.typography.bodyMedium
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            }).copy(fontWeight = FontWeight.SemiBold),
                                            color = c.primary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!entry.syllableText.isNullOrBlank()) {
                                        SyllableStressChips(
                                            syllableText = entry.syllableText,
                                            primaryStressIndex = entry.stressPattern.primaryIndex,
                                            secondaryStressIndex = entry.stressPattern.secondaryIndex,
                                            compact = compactHeight
                                        )
                                    }
                                }

                                // Bottom Quick Listen Row (Word + Sentence)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (playbackState is AudioPlaybackState.Unavailable) {
                                        Text(
                                            text = (playbackState as AudioPlaybackState.Unavailable).message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ClayButton(
                                            text = "${s.get("pron_listen_word")} (${state.selectedAccent.displayLabel})",
                                            style = ClayButtonStyle.SECONDARY,
                                            onClick = { viewModel.playCurrent() },
                                            minHeight = if (compactHeight) 40.dp else 44.dp,
                                            cornerRadius = 14.dp,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isPlayingWord) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pron_play_word_button")
                                        )
                                        ClayButton(
                                            text = s.get("pron_hear_sentence"),
                                            style = ClayButtonStyle.OUTLINE,
                                            enabled = entry.examples.isNotEmpty(),
                                            onClick = { viewModel.playExampleSentence() },
                                            minHeight = if (compactHeight) 40.dp else 44.dp,
                                            cornerRadius = 14.dp,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                }
                            }
                        }

                        // 2. Compact Practice Sentence Strip
                        entry.examples.firstOrNull()?.let { ex ->
                            ClayCard(
                                containerColor = c.surfaceSecondary,
                                lipHeight = 2.dp,
                                shadowElevation = 2.dp,
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ex.sentence,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                ex.translation?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // 3. Compact Open-Source STT Pronunciation Check Panel
                        ClayCard(
                            containerColor = c.surface,
                            borderColor = c.primary.copy(alpha = 0.35f),
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pronunciation_check_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.get("pron_check_title"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (voskInstalled) {
                                                s.get("pron_stt_vosk_ready")
                                            } else {
                                                s.get("pron_stt_system_fallback")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!voskInstalled && captureState !is SpeechCaptureState.DownloadingModel) {
                                        Surface(
                                            onClick = { viewModel.downloadVoskModel() },
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.surfaceSecondary,
                                            border = BorderStroke(1.dp, c.border),
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("pronunciation_download_vosk_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CloudDownload,
                                                    contentDescription = null,
                                                    tint = c.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = s.get("pron_stt_download_vosk_short"),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = c.textPrimary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                val st = captureState
                                when (st) {
                                    is SpeechCaptureState.DownloadingModel -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = s.format("pron_stt_downloading", "percent" to st.progressPercent),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.primary
                                            )
                                            ClayProgressBar(
                                                progress = st.progressPercent / 100f,
                                                height = 8.dp,
                                                fillColor = c.primary
                                            )
                                        }
                                    }
                                    is SpeechCaptureState.Listening -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(c.primaryContainer)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = c.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            ClayProgressBar(
                                                progress = st.rmsLevel.coerceIn(0.08f, 1f),
                                                height = 8.dp,
                                                fillColor = c.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = st.partialText.ifBlank { st.engineLabel },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = c.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    is SpeechCaptureState.Error -> {
                                        Text(
                                            text = if (st.detail.isNotBlank()) {
                                                "${s.get(st.messageKey)} (${st.detail})"
                                            } else {
                                                s.get(st.messageKey)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.error,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    else -> {}
                                }

                                if (state.micPermissionDenied) {
                                    Text(
                                        text = s.get("pron_stt_permission_denied"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val isListening = captureState is SpeechCaptureState.Listening
                                val isDownloading = captureState is SpeechCaptureState.DownloadingModel
                                ClayButton(
                                    text = if (isListening) s.get("pron_stt_stop") else s.get("pron_stt_speak_cta"),
                                    style = if (isListening) ClayButtonStyle.ERROR else ClayButtonStyle.PRIMARY,
                                    enabled = !isDownloading,
                                    onClick = {
                                        if (isListening) {
                                            viewModel.stopPronunciationCheck()
                                        } else {
                                            requestMicAndStartCheck()
                                        }
                                    },
                                    minHeight = 48.dp,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pronunciation_mic_button")
                                )

                                state.checkResult?.let { result ->
                                    val (accent, container, fg) = when (result.grade) {
                                        PronunciationGrade.EXCELLENT -> Triple(c.success, c.successContainer, c.onSuccessContainer)
                                        PronunciationGrade.GOOD -> Triple(c.secondary, c.secondaryContainer, c.onSecondaryContainer)
                                        PronunciationGrade.NEEDS_PRACTICE -> Triple(c.warning, c.warningContainer, c.onWarningContainer)
                                    }
                                    val gradeLabel = when (result.grade) {
                                        PronunciationGrade.EXCELLENT -> s.get("pron_grade_excellent")
                                        PronunciationGrade.GOOD -> s.get("pron_grade_good")
                                        PronunciationGrade.NEEDS_PRACTICE -> s.get("pron_grade_practice")
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = container,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pronunciation_score_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "$gradeLabel • ${s.format("pron_stt_recognized", "text" to result.recognizedText)}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = fg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = s.format(
                                                            "pron_stt_phonetic_diff",
                                                            "target" to result.targetPhonetic,
                                                            "spoken" to result.spokenPhonetic
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                        color = fg.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "${result.scorePercent}%",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = fg
                                                )
                                            }
                                            val diagnosticTip = if (s.language == AppLanguage.THAI) {
                                                result.diagnosticTipTh
                                            } else {
                                                result.diagnosticTipEn
                                            }
                                            if (!diagnosticTip.isNullOrBlank()) {
                                                Text(
                                                    text = diagnosticTip,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = fg,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("pron_l1_diagnostic_tip")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayIconButton(
                            onClick = { viewModel.previous() },
                            enabled = state.currentIndex > 0,
                            size = 48.dp
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.get("flashcards_prev"),
                                tint = if (state.currentIndex > 0) c.textPrimary else c.textSecondary.copy(alpha = 0.4f)
                            )
                        }
                        ClayButton(
                            text = s.get("pron_practiced_next"),
                            style = ClayButtonStyle.PRIMARY,
                            onClick = { viewModel.markPracticedAndNext() },
                            minHeight = 50.dp,
                            leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pronunciation_practiced_button")
                        )
                    }
                }
            }
        }
    }

    if (showTtsEngineDialog) {
        ClayDialog(
            onDismissRequest = { showTtsEngineDialog = false },
            title = s.get("pron_tts_dialog_title"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = c.secondary
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.get("common_close"),
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 48.dp,
                    onClick = { showTtsEngineDialog = false }
                )
            }
        ) {
            Text(
                text = s.get("pron_tts_dialog_sub"),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            ttsMeta.availableEngines.forEach { (pkg, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.switchTtsEngine(pkg)
                            showTtsEngineDialog = false
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadioButton(
                        selected = pkg == ttsMeta.packageName,
                        onClick = {
                            viewModel.switchTtsEngine(pkg)
                            showTtsEngineDialog = false
                        },
                        colors = RadioButtonDefaults.colors(selectedColor = c.primary)
                    )
                    Column {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        Text(
                            text = pkg,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }
    }

    if (state.showFilterSheet) {
        val selectedBook = state.activeFilter.effectiveWordbooks.firstOrNull()
        val entry = state.currentEntry
        GameConfigureDialog(
            testTagPrefix = "pron",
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
            onResetAll = {
                viewModel.resetFilters()
                if (state.slowMode) viewModel.toggleSlowMode()
            },
            onDismiss = { viewModel.setFilterSheetVisible(false) },
            extraTopContent = {
                Text(
                    text = s.get("pron_accent_speed_section"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ukSuffix = entry?.ukIpa?.let { " $it" }.orEmpty()
                    ClayFilterChip(
                        selected = state.selectedAccent == Accent.UK,
                        onClick = { viewModel.selectAccent(Accent.UK) },
                        label = "UK$ukSuffix",
                        modifier = Modifier.testTag("pron_config_accent_uk")
                    )
                    val usSuffix = entry?.usIpa?.let { " $it" }.orEmpty()
                    ClayFilterChip(
                        selected = state.selectedAccent == Accent.US,
                        onClick = { viewModel.selectAccent(Accent.US) },
                        label = "US$usSuffix",
                        modifier = Modifier.testTag("pron_config_accent_us")
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClayFilterChip(
                        selected = !state.slowMode,
                        onClick = { if (state.slowMode) viewModel.toggleSlowMode() },
                        label = s.get("pron_normal_speed"),
                        leadingIcon = {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("pron_config_speed_normal")
                    )
                    ClayFilterChip(
                        selected = state.slowMode,
                        onClick = { if (!state.slowMode) viewModel.toggleSlowMode() },
                        label = s.get("pron_slow_mode"),
                        leadingIcon = {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("pron_config_speed_slow")
                    )
                }
                Text(
                    text = s.get("pron_tts_engine_section"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
                ClayFilterChip(
                    selected = ttsMeta.isKnownOpenSource,
                    onClick = {
                        if (ttsMeta.availableEngines.isNotEmpty()) {
                            showTtsEngineDialog = true
                        }
                    },
                    label = s.format("pron_tts_engine_chip", "engine" to ttsMeta.label),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("pronunciation_tts_engine_chip")
                )
            }
        )
    }
}
