package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlaybackState
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.QuizGenerator
import com.example.domain.logic.QuizQuestion
import com.example.domain.model.Accent
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.ReviewRating
import com.example.domain.model.SessionFilter
import com.example.domain.model.VocabCourseCatalog
import com.example.domain.model.WordEntry
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FlashcardsUiState(
    val filter: SessionFilter = SessionFilter(),
    val cards: List<WordEntry> = emptyList(),
    val currentIndex: Int = 0,
    val isRevealed: Boolean = false,
    val isSessionComplete: Boolean = false,
    val cardsPickedCount: Int = 0,
    val cardsRatedCount: Int = 0,
    val xpEarnedThisSession: Int = 0,
    val selectedAccent: Accent = Accent.US,
    val targetRetention: Float = 0.90f,
    val isLoading: Boolean = true,
    val showFilterSheet: Boolean = false,
    val swipeFeedbackKey: String? = null,
    val swipeFeedbackNonce: Long = 0L,
    val isReplayingSnapshot: Boolean = false,
    val miniQuizQuestions: List<QuizQuestion> = emptyList(),
    val miniQuizActive: Boolean = false,
    val miniQuizIndex: Int = 0,
    val miniQuizSelectedOption: Int? = null,
    val miniQuizSubmitted: Boolean = false,
    val miniQuizCorrectCount: Int = 0,
    val miniQuizDone: Boolean = false
) {
    val currentCard: WordEntry? get() = cards.getOrNull(currentIndex)
}

class FlashcardsViewModel(
    private val container: AppContainer,
    private val useCustomFilter: Boolean = false,
    private val initialCefr: String? = null,
    private val journeyNodeId: String? = null,
    private val replayPreviousSet: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardsUiState())
    val uiState: StateFlow<FlashcardsUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<AudioPlaybackState> = container.pronunciationPlayer.playbackState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioPlaybackState.Idle)

    private val pickedEntryIds = mutableSetOf<String>()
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
                    sessionSize = settings.dailyGoalCards
                )
            }
            _uiState.update {
                it.copy(
                    selectedAccent = settings.preferredAccent,
                    targetRetention = settings.srsTargetRetention,
                    filter = initialFilter
                )
            }
            loadSessionInternal(initialFilter, useReplay = replayPreviousSet)
        }
    }

    fun loadSession(filter: SessionFilter) {
        viewModelScope.launch {
            loadSessionInternal(filter, useReplay = false)
        }
    }

    fun replayCurrentSet() {
        val currentCards = _uiState.value.cards
        if (currentCards.isEmpty()) {
            loadSession(_uiState.value.filter)
            return
        }
        journeyRecordedForRound = false
        pickedEntryIds.clear()
        _uiState.update {
            it.copy(
                currentIndex = 0,
                isRevealed = false,
                isSessionComplete = false,
                cardsPickedCount = 0,
                cardsRatedCount = 0,
                xpEarnedThisSession = 0,
                isReplayingSnapshot = true,
                miniQuizActive = false,
                miniQuizIndex = 0,
                miniQuizSelectedOption = null,
                miniQuizSubmitted = false,
                miniQuizCorrectCount = 0,
                miniQuizDone = false
            )
        }
    }

    fun startNewSet() {
        viewModelScope.launch {
            loadSessionInternal(_uiState.value.filter, useReplay = false)
        }
    }

    private suspend fun loadSessionInternal(filter: SessionFilter, useReplay: Boolean) {
        journeyRecordedForRound = false
        _uiState.update { it.copy(isLoading = true, filter = filter, showFilterSheet = false) }
        pickedEntryIds.clear()

        val settings = container.settingsRepository.settings.first()
        val trackId = if (!journeyNodeId.isNullOrBlank()) {
            GamificationEngine.trackIdFromJourneyNodeId(journeyNodeId)
        } else {
            settings.activeCourseTrackId
        }
        val modeId = if (useCustomFilter) "custom_play" else "flashcards"

        var sessionCards: List<WordEntry> = emptyList()
        var replayed = false
        if (useReplay && journeyNodeId.isNullOrBlank()) {
            val snap = container.settingsRepository.getModeSessionSnapshotOnce(trackId, modeId)
            if (snap != null && snap.wordEntryIds.isNotEmpty()) {
                sessionCards = container.vocabularyRepository.getWordEntriesByIds(snap.wordEntryIds)
                replayed = sessionCards.isNotEmpty()
            }
        }

        if (sessionCards.isEmpty() && !journeyNodeId.isNullOrBlank() && initialCefr != null) {
            sessionCards = container.vocabularyRepository.getJourneyUnitCohortEntries(
                trackId = trackId,
                cefr = initialCefr,
                unitSize = 10
            )
        }

        if (sessionCards.isEmpty()) {
            sessionCards = container.vocabularyRepository.getSessionWordEntries(filter)
        }
        if (sessionCards.isEmpty() && !journeyNodeId.isNullOrBlank() && filter.hasAnyFilter) {
            if (filter.effectiveWordbooks.isNotEmpty()) {
                sessionCards = container.vocabularyRepository.getSessionWordEntries(
                    filter.copy(cefrLevel = null, cefrLevels = emptySet())
                )
            }
            if (sessionCards.isEmpty() && filter.effectiveCefrLevels.isNotEmpty()) {
                sessionCards = container.vocabularyRepository.getSessionWordEntries(
                    SessionFilter(
                        cefrLevel = filter.cefrLevel,
                        cefrLevels = filter.cefrLevels,
                        sessionSize = filter.sessionSize
                    )
                )
            }
            if (sessionCards.isEmpty()) {
                sessionCards = container.vocabularyRepository.getSessionWordEntries(
                    SessionFilter(sessionSize = filter.sessionSize)
                )
            }
        }

        if (journeyNodeId.isNullOrBlank() && sessionCards.isNotEmpty()) {
            container.settingsRepository.saveModeSessionSnapshot(
                ModeSessionSnapshot(
                    modeId = modeId,
                    courseTrackId = trackId,
                    wordEntryIds = sessionCards.map { it.id },
                    previewWords = sessionCards.take(4).map { it.lemma },
                    lastScorePercent = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }

        val miniCheck = if (sessionCards.size >= 2) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val allForDistractors = container.vocabularyRepository.getAllActiveEntries()
                QuizGenerator.generateQuestions(
                    pool = sessionCards,
                    questionCount = minOf(3, sessionCards.size),
                    distractorPool = allForDistractors
                )
            }
        } else emptyList()

        container.settingsRepository.recordContinueLearning(
            modeRoute = "flashcards",
            wordbookId = filter.effectiveWordbooks.firstOrNull(),
            lastWordLemma = sessionCards.firstOrNull()?.lemma
        )
        _uiState.update {
            it.copy(
                cards = sessionCards,
                currentIndex = 0,
                isRevealed = false,
                isSessionComplete = false,
                cardsPickedCount = 0,
                cardsRatedCount = 0,
                xpEarnedThisSession = 0,
                targetRetention = settings.srsTargetRetention,
                isLoading = false,
                isReplayingSnapshot = replayed,
                miniQuizQuestions = miniCheck,
                miniQuizActive = false,
                miniQuizIndex = 0,
                miniQuizSelectedOption = null,
                miniQuizSubmitted = false,
                miniQuizCorrectCount = 0,
                miniQuizDone = false
            )
        }
    }

    fun startMiniRetrievalCheck() {
        if (_uiState.value.miniQuizQuestions.isEmpty()) return
        _uiState.update {
            it.copy(
                miniQuizActive = true,
                miniQuizIndex = 0,
                miniQuizSelectedOption = null,
                miniQuizSubmitted = false,
                miniQuizCorrectCount = 0,
                miniQuizDone = false
            )
        }
    }

    fun answerMiniRetrieval(optionIdx: Int) {
        val st = _uiState.value
        val q = st.miniQuizQuestions.getOrNull(st.miniQuizIndex) ?: return
        if (st.miniQuizSubmitted) return
        val correct = optionIdx == q.correctOptionIndex
        container.gameAudioManager.playGameplaySfx(
            if (correct) GameplaySfxEvent.QUIZ_CORRECT else GameplaySfxEvent.QUIZ_WRONG
        )
        _uiState.update {
            it.copy(
                miniQuizSelectedOption = optionIdx,
                miniQuizSubmitted = true,
                miniQuizCorrectCount = if (correct) it.miniQuizCorrectCount + 1 else it.miniQuizCorrectCount,
                xpEarnedThisSession = it.xpEarnedThisSession + if (correct) 8 else 2
            )
        }
    }

    fun nextMiniRetrievalQuestion() {
        val st = _uiState.value
        if (st.miniQuizIndex + 1 < st.miniQuizQuestions.size) {
            _uiState.update {
                it.copy(
                    miniQuizIndex = it.miniQuizIndex + 1,
                    miniQuizSelectedOption = null,
                    miniQuizSubmitted = false
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    miniQuizActive = false,
                    miniQuizDone = true
                )
            }
        }
    }

    fun pickReveal() {
        val current = _uiState.value
        val card = current.currentCard ?: return
        if (current.isRevealed) return

        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_FLIP)
        MascotReactionBus.emit(MascotAnimationState.READING, "flashcards_reveal")
        val firstPickForCard = pickedEntryIds.add(card.id)
        _uiState.update {
            it.copy(
                isRevealed = true,
                cardsPickedCount = if (firstPickForCard) it.cardsPickedCount + 1 else it.cardsPickedCount,
                xpEarnedThisSession = if (firstPickForCard) it.xpEarnedThisSession + 10 else it.xpEarnedThisSession
            )
        }

        viewModelScope.launch {
            if (firstPickForCard) {
                container.gamificationRepository.recordFlashcardPick(card.id)
            }
            val settings = container.settingsRepository.settings.first()
            if (settings.autoPlayPronunciation) {
                playAudio(current.selectedAccent)
            }
        }
    }

    fun flipCard() {
        val current = _uiState.value
        if (current.currentCard == null) return
        if (!current.isRevealed) {
            pickReveal()
        } else {
            container.pronunciationPlayer.stop()
            container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_FLIP)
            _uiState.update { it.copy(isRevealed = false) }
        }
    }

    fun selectAccent(accent: Accent) {
        _uiState.update { it.copy(selectedAccent = accent) }
        playAudio(accent)
    }

    fun playAudio(accent: Accent = _uiState.value.selectedAccent) {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationPlayer.play(
                wordEntryId = card.id,
                textToSpeak = card.lemma,
                accent = accent,
                variant = card.pronunciationFor(accent),
                speechRate = settings.speechRate
            )
        }
    }

    fun stopAudio() = container.pronunciationPlayer.stop()

    fun toggleFavorite() {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            val newFav = container.vocabularyRepository.toggleFavorite(card.id)
            _uiState.update { state ->
                state.copy(
                    cards = state.cards.map {
                        if (it.id == card.id) it.copy(isFavorite = newFav) else it
                    }
                )
            }
        }
    }

    fun toggleFavoriteWithFeedback() {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            val newFav = container.vocabularyRepository.toggleFavorite(card.id)
            container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_FAVORITE)
            val feedbackKey = if (newFav) {
                "flashcards_feedback_fav_added"
            } else {
                "flashcards_feedback_fav_removed"
            }
            _uiState.update { state ->
                state.copy(
                    cards = state.cards.map {
                        if (it.id == card.id) it.copy(isFavorite = newFav) else it
                    },
                    swipeFeedbackKey = feedbackKey,
                    swipeFeedbackNonce = state.swipeFeedbackNonce + 1L
                )
            }
        }
    }

    fun markDontRememberAndAdvance() {
        if (_uiState.value.currentCard == null) return
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_AGAIN)
        _uiState.update {
            it.copy(
                swipeFeedbackKey = "flashcards_feedback_again",
                swipeFeedbackNonce = it.swipeFeedbackNonce + 1L
            )
        }
        rateAndAdvance(ReviewRating.AGAIN)
    }

    fun clearSwipeFeedback() {
        _uiState.update { it.copy(swipeFeedbackKey = null) }
    }

    fun rateAndAdvance(rating: ReviewRating) {
        val card = _uiState.value.currentCard ?: return
        val reaction = when (rating) {
            ReviewRating.EASY -> MascotAnimationState.HAPPY
            ReviewRating.GOOD -> MascotAnimationState.CORRECT
            ReviewRating.HARD, ReviewRating.AGAIN -> MascotAnimationState.THINKING
        }
        MascotReactionBus.emit(reaction, "flashcards_rate_${rating.name}")
        viewModelScope.launch {
            container.reviewRepository.submitRating(
                wordEntryId = card.id,
                rating = rating,
                reviewedAtMs = System.currentTimeMillis()
            )
            _uiState.update {
                it.copy(
                    cardsRatedCount = it.cardsRatedCount + 1,
                    xpEarnedThisSession = it.xpEarnedThisSession + rating.xpReward
                )
            }
            nextCard()
        }
    }

    fun nextCard() {
        container.pronunciationPlayer.stop()
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_SWIPE_NEXT)
        val current = _uiState.value
        if (current.currentIndex + 1 < current.cards.size) {
            _uiState.update { state ->
                state.copy(
                    currentIndex = (state.currentIndex + 1).coerceAtMost((state.cards.size - 1).coerceAtLeast(0)),
                    isRevealed = false
                )
            }
        } else {
            MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "flashcards_complete")
            val shouldRecordJourney = !journeyNodeId.isNullOrBlank() && !journeyRecordedForRound
            if (shouldRecordJourney) {
                journeyRecordedForRound = true
            }
            _uiState.update { it.copy(isSessionComplete = true) }
            if (shouldRecordJourney) {
                container.appScope.launch {
                    withContext(NonCancellable) {
                        container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId!!, 100)
                    }
                }
            }
        }
    }

    fun previousCard() {
        container.pronunciationPlayer.stop()
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_SWIPE_PREV)
        _uiState.update { state ->
            if (state.currentIndex > 0) {
                state.copy(
                    currentIndex = state.currentIndex - 1,
                    isRevealed = false
                )
            } else {
                state.copy(
                    swipeFeedbackKey = "flashcards_feedback_first_card",
                    swipeFeedbackNonce = state.swipeFeedbackNonce + 1L
                )
            }
        }
    }

    fun setFilterSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showFilterSheet = visible) }
    }

    fun updateFilterQuick(
        cefr: String? = _uiState.value.filter.cefrLevel,
        pos: PartOfSpeech? = _uiState.value.filter.partOfSpeech,
        oxfordOnly: Boolean = _uiState.value.filter.oxfordOnly,
        favoritesOnly: Boolean = _uiState.value.filter.favoritesOnly,
        wordbookId: String? = _uiState.value.filter.effectiveWordbooks.firstOrNull()
    ) {
        loadSession(
            _uiState.value.filter.copy(
                cefrLevel = cefr,
                cefrLevels = cefr?.let { setOf(it) } ?: emptySet(),
                partOfSpeech = pos,
                partsOfSpeech = pos?.let { setOf(it) } ?: emptySet(),
                oxfordOnly = oxfordOnly,
                wordbooks = when {
                    wordbookId != null -> setOf(wordbookId)
                    oxfordOnly -> setOf("oxford")
                    else -> emptySet()
                },
                favoritesOnly = favoritesOnly
            )
        )
    }

    fun selectWordbookQuick(wordbookId: String?) {
        loadSession(
            _uiState.value.filter.copy(
                oxfordOnly = wordbookId == "oxford",
                wordbooks = wordbookId?.let { setOf(it) } ?: emptySet()
            )
        )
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
            FlashcardsViewModel(container, useCustomFilter, initialCefr, journeyNodeId, replayPreviousSet) as T
    }
}
