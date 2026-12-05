package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.audio.ShadowRecordingState
import com.example.data.speech.SpeechCaptureState
import com.example.domain.logic.ExerciseEvaluationResult
import com.example.domain.logic.PronunciationCheckResult
import com.example.domain.model.ExerciseOption
import com.example.domain.model.SoundExercise
import com.example.domain.model.SoundExerciseType
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.IpaFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundExerciseCard(
    exercise: SoundExercise,
    indexLabel: String,
    selectedIds: List<String>,
    result: ExerciseEvaluationResult?,
    shadowState: ShadowRecordingState,
    hasRecordedShadow: Boolean,
    isThai: Boolean,
    onPlayPrompt: (Boolean) -> Unit,
    onPlayOption: (ExerciseOption) -> Unit,
    onSelectSingleOption: (String) -> Unit,
    onToggleWordBuilderToken: (String) -> Unit,
    onClearWordBuilder: () -> Unit,
    onSubmit: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPlayRecording: () -> Unit,
    onStopPlayback: () -> Unit,
    modifier: Modifier = Modifier,
    speechCaptureState: SpeechCaptureState = SpeechCaptureState.Idle,
    shadowPronResult: PronunciationCheckResult? = null,
    onStartLiveMic: ((String, String?) -> Unit)? = null,
    onStopLiveMic: (() -> Unit)? = null
) {
    val c = ClayTheme.colors
    val context = LocalContext.current
    var micDenied by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDenied = false
            onStartRecording()
        } else {
            micDenied = true
        }
    }

    ClayCard(
        containerColor = c.surface,
        borderColor = when {
            result?.isCorrect == true -> c.success
            result != null -> c.warning
            else -> c.border
        },
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sa_exercise_${exercise.exerciseId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayStatPill(
                    text = "$indexLabel • ${if (isThai) exercise.type.labelTh else exercise.type.labelEn}",
                    accentColor = c.primary,
                    containerColor = c.primaryContainer
                )
                if (result?.isCorrect == true) {
                    ClayStatPill(
                        text = "+10 XP",
                        accentColor = c.success,
                        containerColor = c.successContainer
                    )
                }
            }

            Text(
                text = if (isThai) exercise.promptTh else exercise.promptEn,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )

            if (exercise.targetIpa.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surfaceSecondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IpaText(
                        text = exercise.targetIpa,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (exercise.accentScopeNote.isNotBlank()) {
                Text(
                    text = exercise.accentScopeNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary
                )
            }

            if (exercise.contour != null) {
                IntonationContourCanvas(contour = exercise.contour, isThai = isThai)
            }

            if (exercise.stressSyllables.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    exercise.stressSyllables.forEachIndexed { idx, syl ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${idx + 1}. $syl",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Prompt Audio Controls
            if (exercise.speechText.isNotBlank() || !exercise.audioCueId.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayButton(
                        text = if (isThai) "ฟังเสียงตัวอย่าง" else "Listen",
                        onClick = { onPlayPrompt(false) },
                        style = ClayButtonStyle.SECONDARY,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sa_ex_play_${exercise.exerciseId}"),
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = c.onSecondary)
                        }
                    )
                    ClayButton(
                        text = if (isThai) "ช้า 0.7x" else "Slow 0.7x",
                        onClick = { onPlayPrompt(true) },
                        style = ClayButtonStyle.OUTLINE,
                        minHeight = 48.dp,
                        modifier = Modifier.testTag("sa_ex_slow_${exercise.exerciseId}"),
                        leadingIcon = {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = c.primary)
                        }
                    )
                }
            }

            // Type-specific Interactive Body
            when (exercise.type) {
                SoundExerciseType.WORD_BUILDER -> {
                    val chosenLabels = selectedIds.mapNotNull { id ->
                        exercise.options.firstOrNull { it.id == id }?.label
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.surfaceSecondary,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (chosenLabels.isEmpty()) {
                                    if (isThai) "แตะตัวเลือกด้านล่างตามลำดับที่ถูกต้อง..." else "Tap tokens below in the right order..."
                                } else {
                                    chosenLabels.joinToString("  •  ")
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = IpaFontFamily),
                                color = if (chosenLabels.isEmpty()) c.textSecondary else c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            ClayIconButton(
                                onClick = onClearWordBuilder,
                                size = 44.dp,
                                modifier = Modifier.testTag("sa_wb_clear_${exercise.exerciseId}")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset tokens", tint = c.primary)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        exercise.options.forEach { opt ->
                            val orderIdx = selectedIds.indexOf(opt.id)
                            val prefix = if (orderIdx >= 0) "${orderIdx + 1}. " else ""
                            ClayFilterChip(
                                selected = orderIdx >= 0,
                                onClick = { onToggleWordBuilderToken(opt.id) },
                                label = "$prefix${opt.label}",
                                modifier = Modifier.testTag("sa_ex_opt_${exercise.exerciseId}_${opt.id}")
                            )
                        }
                    }
                }

                SoundExerciseType.MINIMAL_PAIR_BATTLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        exercise.options.forEach { opt ->
                            val isSelected = opt.id in selectedIds
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) c.primaryContainer else c.surfaceSecondary,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) c.primary else c.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectSingleOption(opt.id) }
                                    .testTag("sa_ex_opt_${exercise.exerciseId}_${opt.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) c.onPrimaryContainer else c.textPrimary
                                    )
                                    if (opt.ipaSub.isNotBlank()) {
                                        IpaText(
                                            text = opt.ipaSub,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.primary
                                        )
                                    }
                                    if (!opt.spokenText.isNullOrBlank()) {
                                        ClayIconButton(
                                            onClick = { onPlayOption(opt) },
                                            size = 44.dp
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear ${opt.label}", tint = c.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SoundExerciseType.SHADOWING -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isThai) {
                                    "ฝึกพูดตามแล้วฟังเสียงตนเองเทียบกับตัวอย่าง (ไม่มีคะแนน % สุ่ม)"
                                } else {
                                    "Record your voice and compare side-by-side with the model (no fabricated % score)."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSecondaryContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isRecording = shadowState is ShadowRecordingState.Recording
                                ClayButton(
                                    text = if (isRecording) {
                                        if (isThai) "หยุดอัด" else "Stop"
                                    } else {
                                        if (isThai) "อัดเสียง" else "Record"
                                    },
                                    onClick = {
                                        if (isRecording) {
                                            onStopRecording()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onStartRecording() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    style = if (isRecording) ClayButtonStyle.PRIMARY else ClayButtonStyle.SECONDARY,
                                    minHeight = 48.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sa_shadow_record_${exercise.exerciseId}"),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = if (isRecording) c.onPrimary else c.onSecondary
                                        )
                                    }
                                )

                                val canPlay = shadowState is ShadowRecordingState.ReadyToCompare ||
                                    shadowState is ShadowRecordingState.PlayingBack ||
                                    hasRecordedShadow
                                val isPlayingBack = shadowState is ShadowRecordingState.PlayingBack
                                ClayButton(
                                    text = if (isPlayingBack) {
                                        if (isThai) "หยุดฟัง" else "Stop"
                                    } else {
                                        if (isThai) "ฟังเสียงฉัน" else "My Voice"
                                    },
                                    onClick = {
                                        if (isPlayingBack) onStopPlayback() else onPlayRecording()
                                    },
                                    enabled = canPlay,
                                    style = ClayButtonStyle.OUTLINE,
                                    minHeight = 48.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sa_shadow_play_${exercise.exerciseId}"),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isPlayingBack) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = c.primary
                                        )
                                    }
                                )
                            }
                            if (micDenied) {
                                Text(
                                    text = if (isThai) {
                                        "ยังไม่ได้อนุญาตไมโครโฟน คุณสามารถฝึกออกเสียงแล้วเลือกผลประเมินตนเองด้านล่างได้ทันที"
                                    } else {
                                        "Microphone permission was declined. You can still practice aloud and self-assess below."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.warning
                                )
                            }
                            if (shadowState is ShadowRecordingState.Error) {
                                Text(
                                    text = shadowState.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.warning
                                )
                            }
                        }
                    }

                    val targetSpeech = exercise.speechText.trim()
                    if (targetSpeech.isNotBlank() && onStartLiveMic != null && onStopLiveMic != null) {
                        LiveSpeechPracticeCard(
                            targetWord = targetSpeech,
                            targetIpa = exercise.targetIpa,
                            captureState = speechCaptureState,
                            pronResult = shadowPronResult,
                            isThai = isThai,
                            onStartCheck = { onStartLiveMic(targetSpeech, exercise.targetIpa) },
                            onStopCheck = onStopLiveMic
                        )
                    }

                    OptionListColumn(
                        exerciseId = exercise.exerciseId,
                        options = exercise.options,
                        selectedIds = selectedIds,
                        result = result,
                        onSelect = onSelectSingleOption,
                        onPlayOption = onPlayOption
                    )
                }

                else -> {
                    OptionListColumn(
                        exerciseId = exercise.exerciseId,
                        options = exercise.options,
                        selectedIds = selectedIds,
                        result = result,
                        onSelect = onSelectSingleOption,
                        onPlayOption = onPlayOption
                    )
                }
            }

            ClayButton(
                text = if (isThai) "ตรวจคำตอบ" else "Check Answer",
                onClick = onSubmit,
                enabled = selectedIds.isNotEmpty(),
                style = ClayButtonStyle.PRIMARY,
                minHeight = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sa_ex_submit_${exercise.exerciseId}")
            )

            if (result != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (result.isCorrect) c.successContainer else c.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_ex_feedback_${exercise.exerciseId}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (result.isCorrect) c.onSuccessContainer else c.onWarningContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isThai) result.feedbackTh else result.feedbackEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (result.isCorrect) c.onSuccessContainer else c.onWarningContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionListColumn(
    exerciseId: String,
    options: List<ExerciseOption>,
    selectedIds: List<String>,
    result: ExerciseEvaluationResult?,
    onSelect: (String) -> Unit,
    onPlayOption: (ExerciseOption) -> Unit
) {
    val c = ClayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { opt ->
            val isSelected = opt.id in selectedIds
            val isExpected = result != null && opt.id in result.expectedOptionIds
            val bg = when {
                isExpected -> c.successContainer.copy(alpha = 0.65f)
                isSelected -> c.primaryContainer
                else -> c.surfaceSecondary
            }
            val border = when {
                isExpected -> c.success
                isSelected -> c.primary
                else -> c.border
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(if (isSelected || isExpected) 2.dp else 1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(opt.id) }
                    .testTag("sa_ex_opt_${exerciseId}_${opt.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = c.textPrimary
                        )
                        if (opt.ipaSub.isNotBlank() || opt.groupKey.isNotBlank()) {
                            val sub = listOfNotNull(
                                opt.ipaSub.takeIf { it.isNotBlank() },
                                opt.groupKey.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            IpaText(
                                text = sub,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.primary
                            )
                        }
                    }
                    if (!opt.spokenText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        ClayIconButton(
                            onClick = { onPlayOption(opt) },
                            size = 44.dp
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Hear option",
                                tint = c.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
