package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlaybackState
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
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

data class ReviewUiState(
    val dueCards: List<WordEntry> = emptyList(),
    val totalDueCount: Int = 0,
    val currentIndex: Int = 0,
    val isRevealed: Boolean = false,
    val reviewedCount: Int = 0,
    val xpEarned: Int = 0,
    val selectedAccent: Accent = Accent.US,
    val targetRetention: Float = 0.90f,
    val activeFilter: SessionFilter = SessionFilter(),
    val isLoading: Boolean = true,
    val showFilterSheet: Boolean = false,
    val activeFallbackMode: String? = null,
    val isReplayingSnapshot: Boolean = false
) {
    val currentCard: WordEntry? get() = dueCards.getOrNull(currentIndex)
    val isAllCaughtUp: Boolean get() = !isLoading && (dueCards.isEmpty() || currentIndex >= dueCards.size)
}

class ReviewViewModel(
    private val container: AppContainer,
    private val useCustomFilter: Boolean = false,
    private val initialCefr: String? = null,
    private val journeyNodeId: String? = null,
    private val replayPreviousSet: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<AudioPlaybackState> = container.pronunciationPlayer.playbackState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioPlaybackState.Idle)

    private var allDueCards: List<WordEntry> = emptyList()
    private var journeyRecorded: Boolean = false

    init {
        loadDueCards(useReplay = replayPreviousSet)
    }

    fun loadDueCards(useReplay: Boolean = false) {
        viewModelScope.launch {
            journeyRecorded = false
            _uiState.update { it.copy(isLoading = true) }
            val settings = container.settingsRepository.settings.first()
            allDueCards = container.reviewRepository.observeDueReviews(System.currentTimeMillis()).first()
            val trackId = if (!journeyNodeId.isNullOrBlank()) {
                GamificationEngine.trackIdFromJourneyNodeId(journeyNodeId)
            } else {
                settings.activeCourseTrackId
            }
            val trackBookId = VocabCourseCatalog.findById(trackId).wordbookId
            val initialFilter = when {
                useCustomFilter -> container.customPlayFilter.value
                !_uiState.value.activeFilter.hasAnyFilter -> SessionFilter(
                    cefrLevel = initialCefr,
                    cefrLevels = initialCefr?.let { setOf(it) } ?: emptySet(),
                    oxfordOnly = trackBookId == "oxford",
                    wordbooks = trackBookId?.let { setOf(it) } ?: emptySet()
                )
                else -> _uiState.value.activeFilter
            }
            val modeId = if (useCustomFilter) "custom_play" else "review"
            var filtered: List<WordEntry> = emptyList()
            var replayed = false
            if (useReplay && journeyNodeId.isNullOrBlank()) {
                val snap = container.settingsRepository.getModeSessionSnapshotOnce(trackId, modeId)
                if (snap != null && snap.wordEntryIds.isNotEmpty()) {
                    filtered = container.vocabularyRepository.getWordEntriesByIds(snap.wordEntryIds)
                    replayed = filtered.isNotEmpty()
                }
            }
            if (filtered.isEmpty()) {
                filtered = filterDueCards(allDueCards, initialFilter)
            }
            if (filtered.isEmpty() && !journeyNodeId.isNullOrBlank()) {
                if (initialCefr != null) {
                    filtered = container.vocabularyRepository.getJourneyUnitCohortEntries(
                        trackId = trackId,
                        cefr = initialCefr,
                        unitSize = 5
                    )
                }
                if (filtered.isEmpty()) {
                    filtered = container.vocabularyRepository.getSessionWordEntries(
                        initialFilter.copy(sessionSize = 5, unlearnedFirst = false)
                    )
                }
                if (filtered.isEmpty() && initialFilter.effectiveWordbooks.isNotEmpty()) {
                    filtered = container.vocabularyRepository.getSessionWordEntries(
                        initialFilter.copy(cefrLevel = null, cefrLevels = emptySet(), sessionSize = 5, unlearnedFirst = false)
                    )
                }
                if (filtered.isEmpty()) {
                    filtered = container.vocabularyRepository.getSessionWordEntries(
                        SessionFilter(sessionSize = 5, unlearnedFirst = false)
                    )
                }
                if (filtered.isEmpty() && !journeyRecorded) {
                    journeyRecorded = true
                    container.appScope.launch {
                        withContext(NonCancellable) {
                            container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId, 100)
                        }
                    }
                }
            }
            if (journeyNodeId.isNullOrBlank() && filtered.isNotEmpty()) {
                container.settingsRepository.saveModeSessionSnapshot(
                    ModeSessionSnapshot(
                        modeId = modeId,
                        courseTrackId = trackId,
                        wordEntryIds = filtered.take(30).map { it.id },
                        previewWords = filtered.take(4).map { it.lemma },
                        lastScorePercent = null,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update {
                it.copy(
                    dueCards = filtered,
                    totalDueCount = allDueCards.size,
                    currentIndex = 0,
                    isRevealed = false,
                    selectedAccent = settings.preferredAccent,
                    targetRetention = settings.srsTargetRetention,
                    activeFilter = initialFilter,
                    isLoading = false,
                    activeFallbackMode = if (replayed) "replay" else null,
                    isReplayingSnapshot = replayed
                )
            }
        }
    }

    fun setTargetRetention(retention: Float) {
        viewModelScope.launch {
            container.settingsRepository.setSrsTargetRetention(retention)
            _uiState.update { it.copy(targetRetention = retention) }
        }
    }

    fun practiceLeeches() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val settings = container.settingsRepository.settings.first()
            val leeches = container.vocabularyRepository.getLeechWordEntries(settings.activeCourseTrackId, limit = 10)
            _uiState.update {
                it.copy(
                    dueCards = leeches,
                    currentIndex = 0,
                    isRevealed = false,
                    isLoading = false,
                    activeFallbackMode = "leeches",
                    isReplayingSnapshot = false
                )
            }
        }
    }

    fun practiceUpcomingAhead() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val settings = container.settingsRepository.settings.first()
            val upcoming = container.vocabularyRepository.getUpcomingReviewEntries(
                trackId = settings.activeCourseTrackId,
                nowMs = System.currentTimeMillis(),
                limit = 10
            )
            _uiState.update {
                it.copy(
                    dueCards = upcoming,
                    currentIndex = 0,
                    isRevealed = false,
                    isLoading = false,
                    activeFallbackMode = "ahead",
                    isReplayingSnapshot = false
                )
            }
        }
    }

    fun replayLastReviewSet() {
        loadDueCards(useReplay = true)
    }

    fun selectWordbook(wordbookId: String?) {
        val next = _uiState.value.activeFilter.copy(
            oxfordOnly = wordbookId == "oxford",
            wordbooks = wordbookId?.let { setOf(it) } ?: emptySet()
        )
        applyFilter(next)
    }

    fun selectCefr(cefr: String?) {
        val next = _uiState.value.activeFilter.copy(
            cefrLevel = cefr,
            cefrLevels = cefr?.let { setOf(it) } ?: emptySet()
        )
        applyFilter(next)
    }

    fun selectPos(pos: PartOfSpeech?) {
        val next = _uiState.value.activeFilter.copy(
            partOfSpeech = pos,
            partsOfSpeech = pos?.let { setOf(it) } ?: emptySet()
        )
        applyFilter(next)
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
        applyFilter(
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

    fun resetFilters() {
        applyFilter(SessionFilter())
    }

    private fun applyFilter(filter: SessionFilter) {
        container.pronunciationPlayer.stop()
        val filtered = filterDueCards(allDueCards, filter)
        _uiState.update {
            it.copy(
                dueCards = filtered,
                currentIndex = 0,
                isRevealed = false,
                activeFilter = filter
            )
        }
    }

    private fun filterDueCards(cards: List<WordEntry>, filter: SessionFilter): List<WordEntry> {
        if (!filter.hasAnyFilter) return cards
        val cefrFilter = filter.effectiveCefrLevels
        val posFilter = filter.effectivePartsOfSpeech
        val bookFilter = filter.effectiveWordbooks
        return cards.filter { entry ->
            val matchCefr = cefrFilter.isEmpty() ||
                (entry.cefrLevel != null && cefrFilter.any { it.equals(entry.cefrLevel, ignoreCase = true) })
            val matchPos = posFilter.isEmpty() || entry.partOfSpeech in posFilter
            val matchBook = bookFilter.isEmpty() || bookFilter.any { entry.matchesWordbook(it) }
            val matchFav = !filter.favoritesOnly || entry.isFavorite
            matchCefr && matchPos && matchBook && matchFav
        }
    }

    fun pickReveal() {
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.FLASHCARD_FLIP)
        MascotReactionBus.emit(MascotAnimationState.READING, "review_reveal")
        _uiState.update { it.copy(isRevealed = true) }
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

    fun toggleFavorite() {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            val newFav = container.vocabularyRepository.toggleFavorite(card.id)
            allDueCards = allDueCards.map { if (it.id == card.id) it.copy(isFavorite = newFav) else it }
            _uiState.update { state ->
                state.copy(
                    dueCards = state.dueCards.map { if (it.id == card.id) it.copy(isFavorite = newFav) else it }
                )
            }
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

    fun submitRating(rating: ReviewRating) {
        val currentState = _uiState.value
        val card = currentState.currentCard ?: return
        container.pronunciationPlayer.stop()
        val sfx = when (rating) {
            ReviewRating.AGAIN -> GameplaySfxEvent.SRS_RATING_AGAIN
            ReviewRating.HARD -> GameplaySfxEvent.SRS_RATING_HARD
            ReviewRating.GOOD -> GameplaySfxEvent.SRS_RATING_GOOD
            ReviewRating.EASY -> GameplaySfxEvent.SRS_RATING_EASY
        }
        container.gameAudioManager.playGameplaySfx(sfx)

        val nextIdx = currentState.currentIndex + 1
        val caughtUp = nextIdx >= currentState.dueCards.size
        val shouldRecordJourney = caughtUp && !journeyNodeId.isNullOrBlank() && !journeyRecorded
        if (shouldRecordJourney) {
            journeyRecorded = true
        }
        MascotReactionBus.emit(
            state = when {
                caughtUp -> MascotAnimationState.CELEBRATE
                rating == ReviewRating.EASY || rating == ReviewRating.GOOD -> MascotAnimationState.CORRECT
                else -> MascotAnimationState.THINKING
            },
            source = "review_rate_${rating.name}"
        )
        allDueCards = allDueCards.filterNot { it.id == card.id }
        _uiState.update { state ->
            state.copy(
                totalDueCount = allDueCards.size,
                currentIndex = state.currentIndex + 1,
                isRevealed = false,
                reviewedCount = state.reviewedCount + 1,
                xpEarned = state.xpEarned + rating.xpReward
            )
        }
        container.appScope.launch {
            withContext(NonCancellable) {
                if (shouldRecordJourney) {
                    container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId!!, 100)
                }
                container.reviewRepository.submitRating(
                    wordEntryId = card.id,
                    rating = rating,
                    reviewedAtMs = System.currentTimeMillis()
                )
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
            ReviewViewModel(container, useCustomFilter, initialCefr, journeyNodeId, replayPreviousSet) as T
    }
}
