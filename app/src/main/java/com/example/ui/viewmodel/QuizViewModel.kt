package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.QuizGenerator
import com.example.domain.logic.QuizQuestion
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.SessionFilter
import com.example.domain.model.VocabCourseCatalog
import com.example.domain.model.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuizUiState(
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val comboCount: Int = 0,
    val xpEarned: Int = 0,
    val isComplete: Boolean = false,
    val isLoading: Boolean = true,
    val selectedCefrFilter: String? = null,
    val activeFilter: SessionFilter = SessionFilter(),
    val showFilterSheet: Boolean = false,
    val selectedWrongContrastNote: String? = null,
    val missedQuestions: List<QuizQuestion> = emptyList(),
    val isRetryRound: Boolean = false,
    val isReplayingSnapshot: Boolean = false,
    val isJourneyNode: Boolean = false,
    val isJourneyFailedRetryRequired: Boolean = false
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
}

class QuizViewModel(
    private val container: AppContainer,
    private val useCustomFilter: Boolean = false,
    private val initialCefr: String? = null,
    private val journeyNodeId: String? = null,
    private val replayPreviousSet: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var sessionStartMs: Long = System.currentTimeMillis()
    private var journeyRecordedForRound: Boolean = false

    init {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            val trackId = if (!journeyNodeId.isNullOrBlank()) {
                GamificationEngine.trackIdFromJourneyNodeId(journeyNodeId)
            } else {
                settings.activeCourseTrackId
            }
            val trackBookId = VocabCourseCatalog.findById(trackId).wordbookId
            val initialFilter = when {
                useCustomFilter -> container.customPlayFilter.value
                else -> SessionFilter(
                    cefrLevel = initialCefr,
                    cefrLevels = initialCefr?.let { setOf(it) } ?: emptySet(),
                    oxfordOnly = trackBookId == "oxford",
                    wordbooks = trackBookId?.let { setOf(it) } ?: emptySet(),
                    sessionSize = 8
                )
            }
            startQuizWithFilterInternal(initialFilter, useReplay = replayPreviousSet)
        }
    }

    fun startQuiz(cefrFilter: String?) {
        val base = _uiState.value.activeFilter
        startQuizWithFilter(
            base.copy(
                cefrLevel = cefrFilter,
                cefrLevels = cefrFilter?.let { setOf(it) } ?: emptySet()
            )
        )
    }

    fun selectWordbook(wordbookId: String?) {
        val base = _uiState.value.activeFilter
        startQuizWithFilter(
            base.copy(
                oxfordOnly = wordbookId == "oxford",
                wordbooks = wordbookId?.let { setOf(it) } ?: emptySet()
            )
        )
    }

    fun selectPos(pos: PartOfSpeech?) {
        val base = _uiState.value.activeFilter
        startQuizWithFilter(
            base.copy(
                partOfSpeech = pos,
                partsOfSpeech = pos?.let { setOf(it) } ?: emptySet()
            )
        )
    }

    fun setFilterSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showFilterSheet = visible) }
    }

    fun updateFilterQuick(
        cefr: String? = _uiState.value.activeFilter.cefrLevel,
        pos: PartOfSpeech? = _uiState.value.activeFilter.partOfSpeech,
        oxfordOnly: Boolean = _uiState.value.activeFilter.oxfordOnly,
        wordbookId: String? = _uiState.value.activeFilter.effectiveWordbooks.firstOrNull()
    ) {
        startQuizWithFilter(
            _uiState.value.activeFilter.copy(
                cefrLevel = cefr,
                cefrLevels = cefr?.let { setOf(it) } ?: emptySet(),
                partOfSpeech = pos,
                partsOfSpeech = pos?.let { setOf(it) } ?: emptySet(),
                oxfordOnly = oxfordOnly,
                wordbooks = when {
                    wordbookId != null -> setOf(wordbookId)
                    oxfordOnly -> setOf("oxford")
                    else -> emptySet()
                }
            )
        )
    }

    fun replayCurrentFilter() {
        val currentWords = _uiState.value.questions.map { it.wordEntry }.distinctBy { it.id }
        viewModelScope.launch {
            if (currentWords.isNotEmpty()) {
                val regenerated = withContext(Dispatchers.Default) {
                    val all = container.vocabularyRepository.getAllActiveEntries()
                    QuizGenerator.generateQuestions(
                        pool = currentWords,
                        questionCount = _uiState.value.questions.size.coerceAtLeast(6),
                        distractorPool = all
                    )
                }
                journeyRecordedForRound = false
                sessionStartMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        questions = regenerated,
                        currentIndex = 0,
                        selectedOptionIndex = null,
                        isAnswerSubmitted = false,
                        correctCount = 0,
                        comboCount = 0,
                        xpEarned = 0,
                        isComplete = false,
                        selectedWrongContrastNote = null,
                        missedQuestions = emptyList(),
                        isRetryRound = false,
                        isReplayingSnapshot = true,
                        isJourneyFailedRetryRequired = false
                    )
                }
            } else {
                startQuizWithFilterInternal(_uiState.value.activeFilter, useReplay = true)
            }
        }
    }

    fun startNewQuiz() {
        viewModelScope.launch {
            startQuizWithFilterInternal(_uiState.value.activeFilter, useReplay = false)
        }
    }

    fun startAdaptiveRetryRound() {
        val missed = _uiState.value.missedQuestions
        if (missed.isEmpty()) return
        sessionStartMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                questions = missed,
                currentIndex = 0,
                selectedOptionIndex = null,
                isAnswerSubmitted = false,
                correctCount = 0,
                comboCount = 0,
                isComplete = false,
                selectedWrongContrastNote = null,
                missedQuestions = emptyList(),
                isRetryRound = true,
                isJourneyFailedRetryRequired = false
            )
        }
    }

    fun startQuizWithFilter(filter: SessionFilter) {
        viewModelScope.launch {
            startQuizWithFilterInternal(filter, useReplay = false)
        }
    }

    private suspend fun startQuizWithFilterInternal(
        filter: SessionFilter,
        useReplay: Boolean = false
    ) {
        journeyRecordedForRound = false
        val singleCefr = filter.effectiveCefrLevels.singleOrNull()
        val settings = container.settingsRepository.settings.first()
        val trackId = if (!journeyNodeId.isNullOrBlank()) {
            GamificationEngine.trackIdFromJourneyNodeId(journeyNodeId)
        } else {
            settings.activeCourseTrackId
        }
        val modeId = if (useCustomFilter) "custom_play" else "quiz"
        val isJourney = !journeyNodeId.isNullOrBlank()
        _uiState.update {
            it.copy(
                isLoading = true,
                selectedCefrFilter = singleCefr,
                activeFilter = filter,
                isJourneyNode = isJourney
            )
        }
        val generated = withContext(Dispatchers.Default) {
            val all = container.vocabularyRepository.getAllActiveEntries()
            val questionTarget = if (filter.hasAnyFilter) filter.sessionSize.coerceAtLeast(6) else 8

            var targetPool: List<WordEntry> = emptyList()
            if (useReplay && !isJourney) {
                val snap = container.settingsRepository.getModeSessionSnapshotOnce(trackId, modeId)
                if (snap != null && snap.wordEntryIds.isNotEmpty()) {
                    targetPool = container.vocabularyRepository.getWordEntriesByIds(snap.wordEntryIds)
                }
            }

            if (targetPool.isEmpty() && isJourney && initialCefr != null) {
                val cohort = container.vocabularyRepository.getJourneyUnitCohortEntries(
                    trackId = trackId,
                    cefr = initialCefr,
                    unitSize = 10
                )
                val isBoss = GamificationEngine.baseJourneyNodeId(journeyNodeId!!).endsWith("_boss")
                targetPool = if (isBoss && cohort.isNotEmpty()) {
                    val cefrOrder = listOf("A1", "A2", "B1", "B2", "C1", "C2")
                    val curIdx = cefrOrder.indexOf(initialCefr.uppercase()).coerceAtLeast(0)
                    val priorLevels = cefrOrder.take(curIdx).toSet()
                    val priorWords = if (priorLevels.isNotEmpty()) {
                        val cohortIds = cohort.map { it.id }.toSet()
                        all.filter { it.cefrLevel?.uppercase() in priorLevels && it.id !in cohortIds }
                            .take(4)
                    } else emptyList()
                    (cohort + priorWords).distinctBy { it.id }
                } else {
                    cohort
                }
            }

            if (targetPool.isEmpty()) {
                targetPool = if (filter.hasAnyFilter) {
                    container.vocabularyRepository.getSessionWordEntries(
                        filter.copy(sessionSize = questionTarget.coerceAtLeast(8), unlearnedFirst = false)
                    )
                } else {
                    all
                }
            }

            var built = QuizGenerator.generateQuestions(
                pool = targetPool,
                questionCount = questionTarget,
                distractorPool = all
            )
            // Ensure Journey nodes or sparse course+CEFR filters never produce 0 questions
            if (built.isEmpty() && filter.hasAnyFilter && isJourney) {
                val trackOnly = filter.copy(
                    cefrLevel = null,
                    cefrLevels = emptySet(),
                    sessionSize = 8,
                    unlearnedFirst = false
                )
                if (trackOnly.effectiveWordbooks.isNotEmpty()) {
                    targetPool = container.vocabularyRepository.getSessionWordEntries(trackOnly)
                    built = QuizGenerator.generateQuestions(
                        pool = targetPool,
                        questionCount = questionTarget,
                        distractorPool = all
                    )
                }
                if (built.isEmpty() && filter.effectiveCefrLevels.isNotEmpty()) {
                    val cefrOnly = SessionFilter(
                        cefrLevel = filter.cefrLevel,
                        cefrLevels = filter.cefrLevels,
                        sessionSize = 8,
                        unlearnedFirst = false
                    )
                    targetPool = container.vocabularyRepository.getSessionWordEntries(cefrOnly)
                    built = QuizGenerator.generateQuestions(
                        pool = targetPool,
                        questionCount = questionTarget,
                        distractorPool = all
                    )
                }
                if (built.isEmpty()) {
                    built = QuizGenerator.generateQuestions(
                        pool = all,
                        questionCount = questionTarget,
                        distractorPool = all
                    )
                }
            }
            built
        }
        val replayed = useReplay && !isJourney && generated.isNotEmpty() &&
            container.settingsRepository.getModeSessionSnapshotOnce(trackId, modeId) != null

        if (!isJourney && generated.isNotEmpty()) {
            container.settingsRepository.saveModeSessionSnapshot(
                ModeSessionSnapshot(
                    modeId = modeId,
                    courseTrackId = trackId,
                    wordEntryIds = generated.map { it.wordEntry.id }.distinct(),
                    previewWords = generated.map { it.wordEntry.lemma }.distinct().take(4),
                    lastScorePercent = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }

        sessionStartMs = System.currentTimeMillis()
        _uiState.update {
            QuizUiState(
                questions = generated,
                currentIndex = 0,
                selectedOptionIndex = null,
                isAnswerSubmitted = false,
                correctCount = 0,
                comboCount = 0,
                xpEarned = 0,
                isComplete = false,
                isLoading = false,
                selectedCefrFilter = singleCefr,
                activeFilter = filter,
                selectedWrongContrastNote = null,
                missedQuestions = emptyList(),
                isRetryRound = false,
                isReplayingSnapshot = replayed,
                isJourneyNode = isJourney,
                isJourneyFailedRetryRequired = false
            )
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        if (state.isAnswerSubmitted || state.currentQuestion == null) return
        _uiState.update { it.copy(selectedOptionIndex = optionIndex) }
    }

    fun submitSelectedOption() {
        val selected = _uiState.value.selectedOptionIndex ?: return
        submitAnswer(selected)
    }

    fun submitAnswer(optionIndex: Int) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (state.isAnswerSubmitted) return

        val isCorrect = optionIndex == question.correctOptionIndex
        val newCombo = if (isCorrect) state.comboCount + 1 else 0
        val earned = if (isCorrect) 12 + (newCombo.coerceAtMost(4) * 2) else 3

        val sfx = when {
            !isCorrect -> GameplaySfxEvent.QUIZ_WRONG
            newCombo >= 5 -> GameplaySfxEvent.QUIZ_COMBO_5
            newCombo >= 2 -> GameplaySfxEvent.QUIZ_COMBO_2
            else -> GameplaySfxEvent.QUIZ_CORRECT
        }
        container.gameAudioManager.playGameplaySfx(sfx)
        MascotReactionBus.emit(
            state = when {
                !isCorrect -> MascotAnimationState.WRONG
                newCombo >= 3 -> MascotAnimationState.CELEBRATE
                else -> MascotAnimationState.CORRECT
            },
            source = "quiz_answer"
        )

        val contrastNote = if (!isCorrect) question.optionNotes[optionIndex] else null
        val retryItem = if (!isCorrect && !question.isRetry) {
            question.copy(id = "${question.id}_retry", isRetry = true)
        } else null

        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                isAnswerSubmitted = true,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                comboCount = newCombo,
                xpEarned = it.xpEarned + earned,
                selectedWrongContrastNote = contrastNote,
                missedQuestions = if (retryItem != null && it.missedQuestions.none { m -> m.wordEntry.id == retryItem.wordEntry.id }) {
                    it.missedQuestions + retryItem
                } else it.missedQuestions
            )
        }

        container.appScope.launch {
            withContext(NonCancellable) {
                container.gamificationRepository.recordQuizAnswer(question.wordEntry.id, isCorrect)
            }
        }
    }

    fun speakPromptWord() {
        val q = _uiState.value.currentQuestion ?: return
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationPlayer.play(
                wordEntryId = q.wordEntry.id,
                textToSpeak = q.wordEntry.lemma,
                accent = settings.preferredAccent,
                variant = q.wordEntry.pronunciationFor(settings.preferredAccent),
                speechRate = settings.speechRate
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.currentIndex + 1 < state.questions.size) {
            _uiState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOptionIndex = null,
                    isAnswerSubmitted = false,
                    selectedWrongContrastNote = null
                )
            }
        } else {
            val duration = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(1000L)
            val perfect = state.questions.isNotEmpty() && state.correctCount == state.questions.size
            val bonus = if (perfect) 25 else 10
            val pct = if (state.questions.isNotEmpty()) {
                (state.correctCount * 100) / state.questions.size
            } else 100
            val journeyFailed = !state.isRetryRound && !journeyNodeId.isNullOrBlank() && pct < 50

            container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.QUIZ_SESSION_COMPLETE)
            MascotReactionBus.emit(
                if (journeyFailed) MascotAnimationState.THINKING else MascotAnimationState.CELEBRATE,
                "quiz_complete"
            )
            _uiState.update {
                it.copy(
                    isComplete = true,
                    xpEarned = it.xpEarned + bonus,
                    selectedWrongContrastNote = null,
                    isJourneyFailedRetryRequired = journeyFailed
                )
            }
            val shouldRecordJourney = !state.isRetryRound && !journeyNodeId.isNullOrBlank() && !journeyRecordedForRound
            if (shouldRecordJourney) {
                journeyRecordedForRound = true
            }
            container.appScope.launch {
                withContext(NonCancellable) {
                    if (shouldRecordJourney) {
                        container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId!!, pct)
                    }
                    if (journeyNodeId.isNullOrBlank() && !state.isRetryRound && state.questions.isNotEmpty()) {
                        val settings = container.settingsRepository.settings.first()
                        val modeId = if (useCustomFilter) "custom_play" else "quiz"
                        container.settingsRepository.saveModeSessionSnapshot(
                            ModeSessionSnapshot(
                                modeId = modeId,
                                courseTrackId = settings.activeCourseTrackId,
                                wordEntryIds = state.questions.map { it.wordEntry.id }.distinct(),
                                previewWords = state.questions.map { it.wordEntry.lemma }.distinct().take(4),
                                lastScorePercent = pct,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                    container.gamificationRepository.recordQuizSessionComplete(
                        correctCount = state.correctCount,
                        totalCount = state.questions.size,
                        durationMs = duration
                    )
                }
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val useCustomFilter: Boolean = false,
        private val initialCefr: String? = null,
        private val journeyNodeId: String? = null,
        private val replayPreviousSet: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            QuizViewModel(container, useCustomFilter, initialCefr, journeyNodeId, replayPreviousSet) as T
    }
}
