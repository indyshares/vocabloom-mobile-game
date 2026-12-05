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
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.SessionFilter
import com.example.domain.model.VocabCourseCatalog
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
    val showFilterSheet: Boolean = false
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
}

class QuizViewModel(
    private val container: AppContainer,
    private val useCustomFilter: Boolean = false,
    private val initialCefr: String? = null,
    private val journeyNodeId: String? = null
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
            startQuizWithFilterInternal(initialFilter)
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
        startQuizWithFilter(_uiState.value.activeFilter)
    }

    fun startQuizWithFilter(filter: SessionFilter) {
        viewModelScope.launch {
            startQuizWithFilterInternal(filter)
        }
    }

    private suspend fun startQuizWithFilterInternal(filter: SessionFilter) {
        journeyRecordedForRound = false
        val singleCefr = filter.effectiveCefrLevels.singleOrNull()
        _uiState.update {
            it.copy(
                isLoading = true,
                selectedCefrFilter = singleCefr,
                activeFilter = filter
            )
        }
        val all = container.vocabularyRepository.getAllActiveEntries()
        val questionTarget = if (filter.hasAnyFilter) filter.sessionSize.coerceAtLeast(6) else 8
        var targetPool = if (filter.hasAnyFilter) {
            container.vocabularyRepository.getSessionWordEntries(
                filter.copy(sessionSize = questionTarget.coerceAtLeast(8), unlearnedFirst = false)
            )
        } else {
            all
        }
        var generated = QuizGenerator.generateQuestions(
            pool = targetPool,
            questionCount = questionTarget,
            distractorPool = all
        )
        // Ensure Journey nodes or sparse course+CEFR filters never produce 0 questions
        if (generated.isEmpty() && filter.hasAnyFilter && !journeyNodeId.isNullOrBlank()) {
            val trackOnly = filter.copy(
                cefrLevel = null,
                cefrLevels = emptySet(),
                sessionSize = 8,
                unlearnedFirst = false
            )
            if (trackOnly.effectiveWordbooks.isNotEmpty()) {
                targetPool = container.vocabularyRepository.getSessionWordEntries(trackOnly)
                generated = QuizGenerator.generateQuestions(
                    pool = targetPool,
                    questionCount = questionTarget,
                    distractorPool = all
                )
            }
            if (generated.isEmpty() && filter.effectiveCefrLevels.isNotEmpty()) {
                val cefrOnly = SessionFilter(
                    cefrLevel = filter.cefrLevel,
                    cefrLevels = filter.cefrLevels,
                    sessionSize = 8,
                    unlearnedFirst = false
                )
                targetPool = container.vocabularyRepository.getSessionWordEntries(cefrOnly)
                generated = QuizGenerator.generateQuestions(
                    pool = targetPool,
                    questionCount = questionTarget,
                    distractorPool = all
                )
            }
            if (generated.isEmpty()) {
                generated = QuizGenerator.generateQuestions(
                    pool = all,
                    questionCount = questionTarget,
                    distractorPool = all
                )
            }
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
                activeFilter = filter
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

        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                isAnswerSubmitted = true,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                comboCount = newCombo,
                xpEarned = it.xpEarned + earned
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
                    isAnswerSubmitted = false
                )
            }
        } else {
            val duration = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(1000L)
            val perfect = state.questions.isNotEmpty() && state.correctCount == state.questions.size
            val bonus = if (perfect) 25 else 10
            container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.QUIZ_SESSION_COMPLETE)
            MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "quiz_complete")
            _uiState.update {
                it.copy(
                    isComplete = true,
                    xpEarned = it.xpEarned + bonus
                )
            }
            val shouldRecordJourney = !journeyNodeId.isNullOrBlank() && !journeyRecordedForRound
            if (shouldRecordJourney) {
                journeyRecordedForRound = true
            }
            val pct = if (state.questions.isNotEmpty()) {
                (state.correctCount * 100) / state.questions.size
            } else 100
            container.appScope.launch {
                withContext(NonCancellable) {
                    if (shouldRecordJourney) {
                        container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId!!, pct)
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
        private val journeyNodeId: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            QuizViewModel(container, useCustomFilter, initialCefr, journeyNodeId) as T
    }
}
