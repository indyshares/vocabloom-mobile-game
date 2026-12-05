package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audio.GameAudioManager
import com.example.data.audio.LocalAudioPracticeRecorder
import com.example.data.audio.ShadowRecordingState
import com.example.data.audio.SoundAcademyAudioPlayer
import com.example.data.repository.LessonCompletionOutcome
import com.example.data.repository.SoundAcademyRepository
import com.example.data.speech.SpeechCaptureState
import com.example.di.AppContainer
import com.example.domain.logic.ExerciseEvaluationResult
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.PhoneticPronunciationScorer
import com.example.domain.logic.PronunciationCheckResult
import com.example.domain.logic.SoundAcademyExerciseEvaluator
import com.example.domain.model.Accent
import com.example.domain.model.AppSettings
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.LessonStepKind
import com.example.domain.model.ListenPromptItem
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotAudioEvent
import com.example.domain.model.MinimalPairItem
import com.example.domain.model.PhonemeSpec
import com.example.domain.model.SoundCourse
import com.example.domain.model.SoundExercise
import com.example.domain.model.SoundExerciseType
import com.example.domain.model.SoundLesson
import com.example.domain.model.SoundModule
import com.example.domain.model.SoundPlaybackStatus
import com.example.domain.model.UiSfxEvent
import com.example.domain.model.UserSoundLessonProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SoundAcademyUiState(
    val isLoading: Boolean = true,
    val course: SoundCourse? = null,
    val settings: AppSettings = AppSettings(),
    val activeAccent: Accent = Accent.UK,
    val equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    val lessonProgress: Map<String, UserSoundLessonProgress> = emptyMap(),
    val ukStudioInstalled: Boolean = false,
    val usStudioInstalled: Boolean = false,
    val playbackStatus: SoundPlaybackStatus = SoundPlaybackStatus(),
    val playbackSpeed: Float = 1.0f,
    val showThaiHotspotsOnly: Boolean = false,
    val shadowState: ShadowRecordingState = ShadowRecordingState.Idle,
    val speechCaptureState: SpeechCaptureState = SpeechCaptureState.Idle,
    val shadowPronResult: PronunciationCheckResult? = null,
    val shadowCheckTargetWord: String? = null,
    val shadowCheckTargetIpa: String? = null,
    val selectedChartPhoneme: PhonemeSpec? = null,
    val activeModuleId: String? = null,
    val activeLessonId: String? = null,
    val currentStepIndex: Int = 0,
    val exerciseSelections: Map<String, List<String>> = emptyMap(),
    val exerciseResults: Map<String, ExerciseEvaluationResult> = emptyMap(),
    val hasRecordedForExercise: Set<String> = emptySet(),
    val lastCompletionOutcome: LessonCompletionOutcome? = null,
    val errorMessage: String? = null
) {
    val activeModule: SoundModule?
        get() = activeModuleId?.let { course?.moduleById?.get(it) }

    val activeLesson: SoundLesson?
        get() = activeLessonId?.let { course?.lessonById?.get(it) }

    val totalLessonsCount: Int
        get() = course?.modules?.sumOf { it.lessons.size } ?: 0

    val completedLessonsCount: Int
        get() = lessonProgress.values.count { it.isCompleted }

    val completedModulesCount: Int
        get() = course?.modules?.count { mod ->
            mod.lessons.isNotEmpty() && mod.lessons.all { lessonProgress[it.lessonId]?.isCompleted == true }
        } ?: 0
}

class SoundAcademyViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo: SoundAcademyRepository = container.soundAcademyRepository
    private val audioPlayer: SoundAcademyAudioPlayer = container.soundAcademyAudioPlayer
    private val recorder: LocalAudioPracticeRecorder = container.localAudioPracticeRecorder
    private val gameAudio: GameAudioManager = container.gameAudioManager

    private val _uiState = MutableStateFlow(SoundAcademyUiState())
    val uiState: StateFlow<SoundAcademyUiState> = _uiState.asStateFlow()

    private var accentOverriddenByUser = false

    init {
        loadCourseAndObserve()
    }

    private fun loadCourseAndObserve() {
        viewModelScope.launch {
            runCatching { repo.getCourse() }
                .onSuccess { loaded ->
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            course = loaded,
                            selectedChartPhoneme = st.selectedChartPhoneme ?: loaded.phonemes.firstOrNull(),
                            ukStudioInstalled = audioPlayer.hasStudioAudioPackInstalled(Accent.UK),
                            usStudioInstalled = audioPlayer.hasStudioAudioPackInstalled(Accent.US)
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }

        viewModelScope.launch {
            container.settingsRepository.settings.collect { s ->
                _uiState.update { st ->
                    st.copy(
                        settings = s,
                        activeAccent = if (accentOverriddenByUser) st.activeAccent else s.preferredAccent
                    )
                }
            }
        }

        viewModelScope.launch {
            repo.observeLessonProgress().collect { prog ->
                _uiState.update { it.copy(lessonProgress = prog) }
            }
        }

        viewModelScope.launch {
            combine(
                container.economyAndCosmeticRepository.catalog,
                container.economyAndCosmeticRepository.observeEquippedBySlot()
            ) { catalog, equippedIds ->
                val byId = catalog.associateBy { it.itemId }
                equippedIds.mapNotNull { (slot, itemId) ->
                    byId[itemId]?.let { slot to it }
                }.toMap()
            }.collect { eqMap ->
                _uiState.update { it.copy(equippedCosmetics = eqMap) }
            }
        }

        viewModelScope.launch {
            audioPlayer.status.collect { status ->
                _uiState.update { it.copy(playbackStatus = status) }
            }
        }

        viewModelScope.launch {
            recorder.state.collect { rec ->
                _uiState.update { st ->
                    val updatedRecorded = if (rec is ShadowRecordingState.ReadyToCompare || rec is ShadowRecordingState.PlayingBack) {
                        val activeShadowIds = st.activeLesson
                            ?.let { it.practiceExercises + it.challengeExercises }
                            ?.filter { it.type == SoundExerciseType.SHADOWING }
                            ?.map { it.exerciseId }
                            .orEmpty()
                        st.hasRecordedForExercise + activeShadowIds
                    } else {
                        st.hasRecordedForExercise
                    }
                    st.copy(shadowState = rec, hasRecordedForExercise = updatedRecorded)
                }
            }
        }

        viewModelScope.launch {
            container.speechRecognizer.captureState.collect { cap ->
                _uiState.update { st ->
                    val pronResult = if (cap is SpeechCaptureState.Captured && !st.shadowCheckTargetWord.isNullOrBlank()) {
                        PhoneticPronunciationScorer.evaluate(
                            targetWord = st.shadowCheckTargetWord,
                            targetIpa = st.shadowCheckTargetIpa,
                            spokenHypotheses = cap.hypotheses,
                            engineUsed = cap.engineLabel
                        )
                    } else {
                        st.shadowPronResult
                    }
                    st.copy(
                        speechCaptureState = cap,
                        shadowPronResult = pronResult
                    )
                }
            }
        }
    }

    fun setAccent(accent: Accent) {
        accentOverriddenByUser = true
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { it.copy(activeAccent = accent) }
    }

    fun setPlaybackSpeed(speed: Float) {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { it.copy(playbackSpeed = speed.coerceIn(0.65f, 1.2f)) }
    }

    fun toggleThaiHotspotsOnly() {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { it.copy(showThaiHotspotsOnly = !it.showThaiHotspotsOnly) }
    }

    fun selectChartPhonemeById(phonemeId: String) {
        val ph = _uiState.value.course?.phonemeById?.get(phonemeId) ?: return
        selectChartPhoneme(ph)
    }

    fun selectChartPhoneme(phoneme: PhonemeSpec) {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { it.copy(selectedChartPhoneme = phoneme, shadowPronResult = null) }
        playPhoneme(phoneme, slowSpeed = false)
    }

    fun playPhoneme(phoneme: PhonemeSpec, slowSpeed: Boolean = false) {
        val st = _uiState.value
        val accent = st.activeAccent
        val rate = if (slowSpeed) 0.7f else st.playbackSpeed
        audioPlayer.playPrompt(
            label = "${phoneme.displayIpa(accent)} (${phoneme.exampleWord(accent)})",
            speechText = phoneme.exampleWord(accent),
            accent = accent,
            cueAudioId = phoneme.cueAudioId,
            slowSpeed = rate < 0.85f,
            speechRate = rate
        )
    }

    fun playListenPrompt(item: ListenPromptItem, slowSpeed: Boolean = false) {
        val st = _uiState.value
        val accent = st.activeAccent
        val rate = if (slowSpeed) 0.7f else st.playbackSpeed
        audioPlayer.playPrompt(
            label = item.textToSpeak.ifBlank { item.titleEn },
            speechText = item.textToSpeak,
            accent = accent,
            cueAudioId = item.audioCueId,
            slowSpeed = rate < 0.85f,
            speechRate = rate
        )
    }

    fun playMinimalPairWord(pair: MinimalPairItem, isWordA: Boolean, slowSpeed: Boolean = false) {
        val st = _uiState.value
        val accent = st.activeAccent
        val word = if (isWordA) pair.wordA else pair.wordB
        val rate = if (slowSpeed) 0.7f else st.playbackSpeed
        audioPlayer.playPrompt(
            label = word,
            speechText = word,
            accent = accent,
            cueAudioId = null,
            slowSpeed = rate < 0.85f,
            speechRate = rate
        )
    }

    fun playExercisePrompt(exercise: SoundExercise, slowSpeed: Boolean = false) {
        val st = _uiState.value
        val accent = st.activeAccent
        val speech = exercise.speechText.ifBlank {
            exercise.targetPhonemeId?.let { st.course?.phonemeById?.get(it)?.exampleWord(accent) }.orEmpty()
        }
        val rate = if (slowSpeed) 0.7f else st.playbackSpeed
        audioPlayer.playPrompt(
            label = exercise.targetIpa.ifBlank { speech },
            speechText = speech,
            accent = accent,
            cueAudioId = exercise.audioCueId,
            slowSpeed = rate < 0.85f,
            speechRate = rate
        )
    }

    fun playOptionSample(option: com.example.domain.model.ExerciseOption, slowSpeed: Boolean = false) {
        val st = _uiState.value
        val accent = st.activeAccent
        val speech = option.spokenText ?: option.label
        val rate = if (slowSpeed) 0.7f else st.playbackSpeed
        audioPlayer.playPrompt(
            label = speech,
            speechText = speech,
            accent = accent,
            cueAudioId = option.cueAudioId,
            slowSpeed = rate < 0.85f,
            speechRate = rate
        )
    }

    fun startLiveMicCheck(targetWord: String, targetIpa: String?) {
        if (targetWord.isBlank()) return
        audioPlayer.stop()
        recorder.stopPlayback()
        _uiState.update {
            it.copy(
                shadowCheckTargetWord = targetWord,
                shadowCheckTargetIpa = targetIpa,
                shadowPronResult = null
            )
        }
        viewModelScope.launch {
            container.speechRecognizer.startListening(_uiState.value.activeAccent)
        }
    }

    fun stopLiveMicCheck() {
        container.speechRecognizer.stopListening()
    }

    fun clearLiveMicCheck() {
        container.speechRecognizer.resetState()
        _uiState.update { it.copy(shadowPronResult = null, shadowCheckTargetWord = null, shadowCheckTargetIpa = null) }
    }

    fun openModule(moduleId: String) {
        _uiState.update { it.copy(activeModuleId = moduleId) }
    }

    fun openLesson(moduleId: String, lessonId: String) {
        audioPlayer.stop()
        recorder.reset()
        val savedStep = _uiState.value.lessonProgress[lessonId]?.lastStepIndex
            ?.coerceIn(0, LessonStepKind.entries.lastIndex) ?: 0
        val startStep = if (_uiState.value.lessonProgress[lessonId]?.isCompleted == true) 0 else savedStep
        _uiState.update {
            it.copy(
                activeModuleId = moduleId,
                activeLessonId = lessonId,
                currentStepIndex = startStep,
                exerciseSelections = emptyMap(),
                exerciseResults = emptyMap(),
                hasRecordedForExercise = emptySet(),
                lastCompletionOutcome = null
            )
        }
    }

    fun goToStep(stepIndex: Int) {
        val clamped = stepIndex.coerceIn(0, LessonStepKind.entries.lastIndex)
        audioPlayer.stop()
        recorder.stopPlayback()
        _uiState.update { it.copy(currentStepIndex = clamped) }
        val lesson = _uiState.value.activeLesson ?: return
        viewModelScope.launch {
            repo.saveLastStep(lesson.lessonId, lesson.moduleId, clamped)
        }
    }

    fun selectSingleOption(exercise: SoundExercise, optionId: String) {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { st ->
            st.copy(
                exerciseSelections = st.exerciseSelections + (exercise.exerciseId to listOf(optionId)),
                exerciseResults = st.exerciseResults - exercise.exerciseId
            )
        }
    }

    fun toggleWordBuilderToken(exercise: SoundExercise, optionId: String) {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { st ->
            val current = st.exerciseSelections[exercise.exerciseId].orEmpty()
            val updated = if (optionId in current) current - optionId else current + optionId
            st.copy(
                exerciseSelections = st.exerciseSelections + (exercise.exerciseId to updated),
                exerciseResults = st.exerciseResults - exercise.exerciseId
            )
        }
    }

    fun clearWordBuilder(exerciseId: String) {
        gameAudio.playUiSfx(UiSfxEvent.BUTTON_TAP)
        _uiState.update { st ->
            st.copy(
                exerciseSelections = st.exerciseSelections + (exerciseId to emptyList()),
                exerciseResults = st.exerciseResults - exerciseId
            )
        }
    }

    fun submitExercise(exercise: SoundExercise) {
        val state = _uiState.value
        val selected = state.exerciseSelections[exercise.exerciseId].orEmpty()
        if (selected.isEmpty()) return

        val hasRec = exercise.exerciseId in state.hasRecordedForExercise
        val result = SoundAcademyExerciseEvaluator.evaluate(exercise, selected, hasRec)

        _uiState.update { st ->
            st.copy(exerciseResults = st.exerciseResults + (exercise.exerciseId to result))
        }

        if (result.isCorrect) {
            gameAudio.playGameplaySfx(GameplaySfxEvent.QUIZ_CORRECT)
            MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "sa_ex_pass_${exercise.exerciseId}")
        } else {
            gameAudio.playGameplaySfx(GameplaySfxEvent.QUIZ_WRONG)
            MascotReactionBus.emit(MascotAnimationState.WRONG, "sa_ex_retry_${exercise.exerciseId}")
        }

        viewModelScope.launch {
            repo.recordExerciseAttempt(exercise, result.isCorrect, selected)
        }
    }

    fun startShadowRecording() {
        audioPlayer.stop()
        recorder.startRecording()
    }

    fun stopShadowRecording() {
        recorder.stopRecording()
    }

    fun playShadowRecording() {
        audioPlayer.stop()
        recorder.playLastRecording()
    }

    fun stopShadowPlayback() {
        recorder.stopPlayback()
    }

    fun completeActiveLesson() {
        val st = _uiState.value
        val mod = st.activeModule ?: return
        val lesson = st.activeLesson ?: return
        val allExercises = lesson.practiceExercises + lesson.challengeExercises
        val passedIds = st.exerciseResults.filterValues { it.isCorrect }.keys
        val score = SoundAcademyExerciseEvaluator.computeScorePercent(allExercises.size, passedIds)

        viewModelScope.launch {
            val outcome = repo.completeLesson(
                module = mod,
                lesson = lesson,
                scorePercent = score,
                lastStepIndex = LessonStepKind.REVIEW.ordinal
            )
            gameAudio.playGameplaySfx(GameplaySfxEvent.QUIZ_SESSION_COMPLETE)
            MascotReactionBus.emit(
                if (outcome.moduleJustCompleted) MascotAnimationState.LEVEL_UP else MascotAnimationState.CELEBRATE,
                "sa_lesson_complete_${lesson.lessonId}"
            )
            _uiState.update { it.copy(lastCompletionOutcome = outcome) }
        }
    }

    fun dismissCompletionOutcome() {
        _uiState.update { it.copy(lastCompletionOutcome = null) }
    }

    fun onMascotTap() {
        gameAudio.playMascotAudio(MascotAudioEvent.HAPPY)
        MascotReactionBus.emit(MascotAnimationState.HAPPY, "sa_mascot_tap")
    }

    override fun onCleared() {
        container.speechRecognizer.resetState()
        audioPlayer.release()
        recorder.reset()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SoundAcademyViewModel(container) as T
        }
    }
}
