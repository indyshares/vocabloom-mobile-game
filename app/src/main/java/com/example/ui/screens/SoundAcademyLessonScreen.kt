package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.SoundAcademyExerciseEvaluator
import com.example.domain.model.Accent
import com.example.domain.model.AppLanguage
import com.example.domain.model.LessonStepKind
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.SoundCourse
import com.example.domain.model.SoundLesson
import com.example.domain.model.SoundModule
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.IpaFontFamily
import com.example.ui.viewmodel.SoundAcademyUiState
import com.example.ui.viewmodel.SoundAcademyViewModel

@Composable
fun SoundLessonScreen(
    moduleId: String,
    lessonId: String,
    viewModel: SoundAcademyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI

    LaunchedEffect(moduleId, lessonId) {
        if (state.activeLessonId != lessonId) {
            viewModel.openLesson(moduleId, lessonId)
        }
    }

    val course = state.course
    val module = course?.moduleById?.get(moduleId)
    val lesson = course?.lessonById?.get(lessonId)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            ClayTopBar(
                title = lesson?.let { if (isThai) it.titleTh else it.titleEn } ?: s.get("sa_hub_title"),
                onBack = onBack,
                backTestTag = "sa_lesson_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )

            if (course == null || module == null || lesson == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }
                return@Column
            }

            val steps = LessonStepKind.entries
            val activeStep = steps[state.currentStepIndex.coerceIn(0, steps.lastIndex)]
            val activePhase = when (activeStep) {
                LessonStepKind.DISCOVER, LessonStepKind.LISTEN -> 0
                LessonStepKind.OBSERVE, LessonStepKind.UNDERSTAND -> 1
                LessonStepKind.PRACTICE, LessonStepKind.CHALLENGE -> 2
                LessonStepKind.REVIEW -> 3
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 4-Phase Visual Progress Pill Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val phases = if (isThai) {
                        listOf(0 to "I. ฟังแยก", 2 to "II. สตูดิโอปาก", 4 to "III. ฝึกจริง", 6 to "IV. สรุป")
                    } else {
                        listOf(0 to "I. Ear", 2 to "II. Mouth", 4 to "III. Drills", 6 to "IV. Summary")
                    }
                    phases.forEachIndexed { phaseIdx, (startStep, phaseTitle) ->
                        val isDonePhase = phaseIdx < activePhase
                        val isCurrentPhase = phaseIdx == activePhase
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCurrentPhase -> c.primaryContainer
                                isDonePhase -> c.successContainer
                                else -> c.surfaceSecondary
                            },
                            border = BorderStroke(
                                width = if (isCurrentPhase) 1.5.dp else 1.dp,
                                color = when {
                                    isCurrentPhase -> c.primary
                                    isDonePhase -> c.success
                                    else -> c.border
                                }
                            ),
                            onClick = { viewModel.goToStep(startStep) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sa_phase_pill_$phaseIdx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = phaseTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isCurrentPhase -> c.onPrimaryContainer
                                        isDonePhase -> c.onSuccessContainer
                                        else -> c.textSecondary
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                ClayProgressBar(
                    progress = (activeStep.ordinal + 1).toFloat() / steps.size.toFloat(),
                    height = 8.dp,
                    fillColor = c.primary,
                    trackColor = c.surfaceSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEachIndexed { idx, step ->
                        ClayFilterChip(
                            selected = idx == activeStep.ordinal,
                            onClick = { viewModel.goToStep(idx) },
                            label = if (isThai) "${step.stepNumber}. ${step.titleTh.substringBefore(" (")}" else "${step.stepNumber}. ${step.titleEn}",
                            modifier = Modifier.testTag("sa_step_tab_$idx")
                        )
                    }
                }
                AccentReferenceBanner(
                    activeAccent = state.activeAccent,
                    onSelectAccent = { viewModel.setAccent(it) },
                    ukStudioInstalled = state.ukStudioInstalled,
                    usStudioInstalled = state.usStudioInstalled,
                    isThai = isThai,
                    playbackSpeed = state.playbackSpeed,
                    onSelectSpeed = { viewModel.setPlaybackSpeed(it) }
                )
                AudioPlaybackOriginBadge(status = state.playbackStatus, isThai = isThai)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("sa_lesson_step_content"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeStep) {
                    LessonStepKind.DISCOVER -> LessonDiscoverStep(
                        lesson = lesson,
                        state = state,
                        isThai = isThai,
                        onMascotTap = { viewModel.onMascotTap() }
                    )
                    LessonStepKind.LISTEN -> LessonListenStep(
                        lesson = lesson,
                        accent = state.activeAccent,
                        isThai = isThai,
                        onPlay = { item, slow -> viewModel.playListenPrompt(item, slow) }
                    )
                    LessonStepKind.OBSERVE -> LessonObserveStep(
                        course = course,
                        lesson = lesson,
                        state = state,
                        isThai = isThai,
                        onPlayPhoneme = { ph, slow -> viewModel.playPhoneme(ph, slow) },
                        onStartLiveMic = { word, ipa -> viewModel.startLiveMicCheck(word, ipa) },
                        onStopLiveMic = { viewModel.stopLiveMicCheck() }
                    )
                    LessonStepKind.UNDERSTAND -> LessonUnderstandStep(
                        lesson = lesson,
                        isThai = isThai
                    )
                    LessonStepKind.PRACTICE -> LessonExercisesStep(
                        exercises = lesson.practiceExercises,
                        prefix = if (isThai) "ฝึกปฏิบัติ" else "Practice",
                        state = state,
                        isThai = isThai,
                        viewModel = viewModel
                    )
                    LessonStepKind.CHALLENGE -> LessonExercisesStep(
                        exercises = lesson.challengeExercises,
                        prefix = if (isThai) "ท้าทาย" else "Challenge",
                        state = state,
                        isThai = isThai,
                        viewModel = viewModel
                    )
                    LessonStepKind.REVIEW -> LessonReviewStep(
                        module = module,
                        lesson = lesson,
                        state = state,
                        isThai = isThai,
                        onCompleteLesson = { viewModel.completeActiveLesson() }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Stepper Navigation
            Surface(
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeStep.ordinal > 0) {
                        ClayButton(
                            text = s.get("common_back"),
                            onClick = { viewModel.goToStep(activeStep.ordinal - 1) },
                            style = ClayButtonStyle.OUTLINE,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f).testTag("sa_step_prev_button"),
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = c.textPrimary)
                            }
                        )
                    }
                    if (activeStep.ordinal < steps.lastIndex) {
                        ClayButton(
                            text = s.get("sa_next_step_cta"),
                            onClick = { viewModel.goToStep(activeStep.ordinal + 1) },
                            style = ClayButtonStyle.PRIMARY,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f).testTag("sa_step_next_button"),
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.onPrimary)
                            }
                        )
                    }
                }
            }
        }
    }

    state.lastCompletionOutcome?.let { outcome ->
        val totalBonus = outcome.lessonXpAwarded + outcome.moduleBonusXpAwarded + outcome.masteryBonusXpAwarded
        val totalCoins = outcome.lessonCoinsAwarded + outcome.moduleBonusCoinsAwarded + outcome.masteryBonusCoinsAwarded
        val isFinalMastery = module?.moduleId == "sa_mod_10_mastery" && outcome.moduleJustCompleted
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletionOutcome() },
            icon = {
                Icon(
                    imageVector = if (isFinalMastery) Icons.Rounded.WorkspacePremium else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = c.success,
                    modifier = Modifier.size(38.dp)
                )
            },
            title = {
                Text(
                    text = when {
                        isFinalMastery -> s.get("sa_cert_title")
                        outcome.moduleJustCompleted -> s.get("sa_module_complete_title")
                        else -> s.get("sa_lesson_complete_title")
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isFinalMastery) {
                        Text(
                            text = s.get("sa_cert_body"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                    Text(
                        text = if (totalBonus > 0 || totalCoins > 0) {
                            "+$totalBonus XP • +$totalCoins Coins"
                        } else {
                            s.get("sa_replay_no_duplicate_xp")
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.primary
                    )
                }
            },
            confirmButton = {
                ClayButton(
                    text = s.get("sa_done_cta"),
                    onClick = {
                        viewModel.dismissCompletionOutcome()
                        onBack()
                    },
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 46.dp,
                    modifier = Modifier.testTag("sa_completion_done_button")
                )
            }
        )
    }
}

@Composable
private fun LessonDiscoverStep(
    lesson: SoundLesson,
    state: SoundAcademyUiState,
    isThai: Boolean,
    onMascotTap: () -> Unit
) {
    val c = ClayTheme.colors
    ClayElevatedCard(
        containerColor = c.surfaceElevated,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VocabloomAnimatedMascot(
                    animationState = MascotAnimationState.READING,
                    equippedCosmetics = state.equippedCosmetics,
                    motionQuality = state.settings.motionQuality,
                    size = 72.dp,
                    onTap = onMascotTap,
                    listenToReactionBus = true,
                    showStateBadge = false
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = LessonStepKind.DISCOVER.let { if (isThai) it.titleTh else it.titleEn },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.primary
                    )
                    Text(
                        text = if (isThai) lesson.objectiveTh else lesson.objectiveEn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                }
            }
            Text(
                text = if (isThai) lesson.discoverSummaryTh else lesson.discoverSummaryEn,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.warningContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = c.onWarningContainer)
                    Text(
                        text = if (isThai) lesson.thaiPitfallBannerTh else lesson.thaiPitfallBannerEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onWarningContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonListenStep(
    lesson: SoundLesson,
    accent: Accent,
    isThai: Boolean,
    onPlay: (com.example.domain.model.ListenPromptItem, Boolean) -> Unit
) {
    val c = ClayTheme.colors
    lesson.listenPrompts.forEach { item ->
        ClayCard(
            containerColor = c.surface,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isThai) item.titleTh else item.titleEn,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary
                )
                Text(
                    text = item.textToSpeak,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.secondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = c.primaryContainer, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("UK (SSBE / RP)", style = MaterialTheme.typography.labelSmall, color = c.onPrimaryContainer)
                            IpaText(text = item.ukIpa, style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = c.secondaryContainer, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("US (GA)", style = MaterialTheme.typography.labelSmall, color = c.onSecondaryContainer)
                            IpaText(text = item.usIpa, style = MaterialTheme.typography.labelLarge, color = c.onSecondaryContainer)
                        }
                    }
                }
                if (item.contour != null) {
                    IntonationContourCanvas(contour = item.contour, isThai = isThai)
                }
                Text(
                    text = if (isThai) item.noteTh else item.noteEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayButton(
                        text = if (isThai) "ฟัง (${accent.name})" else "Listen (${accent.name})",
                        onClick = { onPlay(item, false) },
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 46.dp,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = c.onPrimary) }
                    )
                    ClayIconButton(
                        onClick = { onPlay(item, true) },
                        containerColor = c.secondaryContainer,
                        size = 46.dp
                    ) {
                        Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "Slow", tint = c.onSecondaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonObserveStep(
    course: SoundCourse,
    lesson: SoundLesson,
    state: SoundAcademyUiState,
    isThai: Boolean,
    onPlayPhoneme: (com.example.domain.model.PhonemeSpec, Boolean) -> Unit,
    onStartLiveMic: (String, String?) -> Unit,
    onStopLiveMic: () -> Unit
) {
    val c = ClayTheme.colors
    val accent = state.activeAccent
    val observed = remember(course, lesson) {
        lesson.observePhonemeIds.mapNotNull { course.phonemeById[it] }
    }
    var selectedId by remember(lesson.lessonId) { mutableStateOf(observed.firstOrNull()?.id) }
    val active = observed.firstOrNull { it.id == selectedId } ?: observed.firstOrNull()

    if (observed.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            observed.forEach { ph ->
                ClayFilterChip(
                    selected = ph.id == active?.id,
                    onClick = {
                        selectedId = ph.id
                        onPlayPhoneme(ph, false)
                    },
                    label = ph.displayIpa(accent)
                )
            }
        }
    }

    if (active != null) {
        ArticulatoryMouthDiagram(
            phoneme = active,
            accent = accent,
            isThai = isThai,
            onPlayNormal = { onPlayPhoneme(active, false) },
            onPlaySlow = { onPlayPhoneme(active, true) }
        )
        LiveSpeechPracticeCard(
            targetWord = active.exampleWord(accent),
            targetIpa = active.exampleIpa(accent),
            captureState = state.speechCaptureState,
            pronResult = state.shadowPronResult,
            isThai = isThai,
            onStartCheck = { onStartLiveMic(active.exampleWord(accent), active.exampleIpa(accent)) },
            onStopCheck = onStopLiveMic
        )
    } else {
        ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
            Text(
                text = if (isThai) lesson.discoverSummaryTh else lesson.discoverSummaryEn,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary
            )
        }
    }
}

@Composable
private fun LessonUnderstandStep(
    lesson: SoundLesson,
    isThai: Boolean
) {
    val c = ClayTheme.colors
    lesson.understandRules.forEach { rule ->
        ClayCard(
            containerColor = c.surface,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isThai) rule.titleTh else rule.titleEn,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.primary
                )
                Text(
                    text = if (isThai) rule.bodyTh else rule.bodyEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary
                )
                rule.examples.forEach { ex ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.surfaceSecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ex,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = IpaFontFamily),
                            color = c.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonExercisesStep(
    exercises: List<com.example.domain.model.SoundExercise>,
    prefix: String,
    state: SoundAcademyUiState,
    isThai: Boolean,
    viewModel: SoundAcademyViewModel
) {
    exercises.forEachIndexed { idx, ex ->
        SoundExerciseCard(
            exercise = ex,
            indexLabel = "$prefix ${idx + 1}/${exercises.size}",
            selectedIds = state.exerciseSelections[ex.exerciseId].orEmpty(),
            result = state.exerciseResults[ex.exerciseId],
            shadowState = state.shadowState,
            hasRecordedShadow = ex.exerciseId in state.hasRecordedForExercise,
            isThai = isThai,
            onPlayPrompt = { slow -> viewModel.playExercisePrompt(ex, slow) },
            onPlayOption = { opt -> viewModel.playOptionSample(opt) },
            onSelectSingleOption = { optId -> viewModel.selectSingleOption(ex, optId) },
            onToggleWordBuilderToken = { optId -> viewModel.toggleWordBuilderToken(ex, optId) },
            onClearWordBuilder = { viewModel.clearWordBuilder(ex.exerciseId) },
            onSubmit = { viewModel.submitExercise(ex) },
            onStartRecording = { viewModel.startShadowRecording() },
            onStopRecording = { viewModel.stopShadowRecording() },
            onPlayRecording = { viewModel.playShadowRecording() },
            onStopPlayback = { viewModel.stopShadowPlayback() },
            speechCaptureState = state.speechCaptureState,
            shadowPronResult = state.shadowPronResult,
            onStartLiveMic = { word, ipa -> viewModel.startLiveMicCheck(word, ipa) },
            onStopLiveMic = { viewModel.stopLiveMicCheck() }
        )
    }
}

@Composable
private fun LessonReviewStep(
    module: SoundModule,
    lesson: SoundLesson,
    state: SoundAcademyUiState,
    isThai: Boolean,
    onCompleteLesson: () -> Unit
) {
    val c = ClayTheme.colors
    val s = appStrings()
    val allEx = lesson.practiceExercises + lesson.challengeExercises
    val passedCount = allEx.count { state.exerciseResults[it.exerciseId]?.isCorrect == true }
    val score = SoundAcademyExerciseEvaluator.computeScorePercent(
        allEx.size,
        state.exerciseResults.filterValues { it.isCorrect }.keys
    )

    ClayElevatedCard(
        containerColor = c.surfaceElevated,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = s.get("sa_review_summary_title"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            ClayStatPill(
                text = "$passedCount / ${allEx.size} • $score%",
                accentColor = c.success,
                containerColor = c.successContainer
            )
            val takeaways = if (isThai) lesson.reviewTakeawaysTh else lesson.reviewTakeawaysEn
            takeaways.forEach { point ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            ClayButton(
                text = s.get("sa_complete_lesson_cta"),
                onClick = onCompleteLesson,
                style = ClayButtonStyle.PRIMARY,
                minHeight = 52.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sa_complete_lesson_button"),
                leadingIcon = {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = c.onPrimary)
                }
            )
        }
    }
}
