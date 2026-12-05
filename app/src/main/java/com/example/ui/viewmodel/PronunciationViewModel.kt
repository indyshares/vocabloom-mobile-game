package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlaybackState
import com.example.data.audio.TtsEngineMetadata
import com.example.data.speech.SpeechCaptureState
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.PhoneticPronunciationScorer
import com.example.domain.logic.PronunciationCheckResult
import com.example.domain.model.Accent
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PronunciationUiState(
    val entries: List<WordEntry> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAccent: Accent = Accent.US,
    val slowMode: Boolean = false,
    val practicedIds: Set<String> = emptySet(),
    val xpEarned: Int = 0,
    val activeFilter: SessionFilter = SessionFilter(),
    val checkResult: PronunciationCheckResult? = null,
    val micPermissionDenied: Boolean = false,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false,
    val showFilterSheet: Boolean = false,
    val isReplayingSnapshot: Boolean = false
) {
    val currentEntry: WordEntry? get() = entries.getOrNull(currentIndex)
}

class PronunciationViewModel(
    private val container: AppContainer,
    private val useCustomFilter: Boolean = false,
    private val initialCefr: String? = null,
    private val journeyNodeId: String? = null,
    private val replayPreviousSet: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(PronunciationUiState())
    val uiState: StateFlow<PronunciationUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<AudioPlaybackState> = container.pronunciationPlayer.playbackState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioPlaybackState.Idle)

    val ttsEngineMeta: StateFlow<TtsEngineMetadata> = container.pronunciationPlayer.engineMetadata
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TtsEngineMetadata())

    val captureState: StateFlow<SpeechCaptureState> = container.speechRecognizer.captureState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SpeechCaptureState.Idle)

    val voskModelInstalled: StateFlow<Boolean> = container.speechRecognizer.voskModelInstalled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var allEntries: List<WordEntry> = emptyList()
    private var journeyRecorded: Boolean = false
    private val isJourneySession: Boolean = !journeyNodeId.isNullOrBlank()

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
                    sessionSize = if (isJourneySession) 5 else 40
                )
            }
            val modeId = if (useCustomFilter) "custom_play" else "pronunciation"
            val (loadedAll, filtered, replayed) = withContext(Dispatchers.Default) {
                val sortedAll = container.vocabularyRepository.getAllActiveEntries()
                    .sortedWith(compareBy<WordEntry> { it.syllableCount ?: 1 }.thenBy { it.lemma.lowercase() })

                var pool: List<WordEntry> = emptyList()
                var didReplay = false
                if (replayPreviousSet && !isJourneySession) {
                    val snap = container.settingsRepository.getModeSessionSnapshotOnce(trackId, modeId)
                    if (snap != null && snap.wordEntryIds.isNotEmpty()) {
                        pool = container.vocabularyRepository.getWordEntriesByIds(snap.wordEntryIds)
                        didReplay = pool.isNotEmpty()
                    }
                }
                if (pool.isEmpty() && isJourneySession && initialCefr != null) {
                    pool = container.vocabularyRepository.getJourneyUnitCohortEntries(
                        trackId = trackId,
                        cefr = initialCefr,
                        unitSize = 5
                    )
                }
                if (pool.isEmpty()) {
                    pool = applyFilterToPool(sortedAll, initialFilter)
                }
                Triple(sortedAll, pool, didReplay)
            }
            allEntries = loadedAll
            if (!isJourneySession && filtered.isNotEmpty()) {
                container.settingsRepository.saveModeSessionSnapshot(
                    ModeSessionSnapshot(
                        modeId = modeId,
                        courseTrackId = trackId,
                        wordEntryIds = filtered.take(15).map { it.id },
                        previewWords = filtered.take(4).map { it.lemma },
                        lastScorePercent = null,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update {
                it.copy(
                    entries = filtered,
                    selectedAccent = settings.preferredAccent,
                    activeFilter = initialFilter,
                    isLoading = false,
                    isComplete = false,
                    isReplayingSnapshot = replayed
                )
            }
        }

        viewModelScope.launch {
            container.speechRecognizer.captureState.collectLatest { st ->
                if (st is SpeechCaptureState.Captured) {
                    val state = _uiState.value
                    val entry = state.currentEntry ?: return@collectLatest
                    val result = PhoneticPronunciationScorer.evaluate(
                        targetWord = entry.lemma,
                        targetIpa = entry.ipaFor(state.selectedAccent),
                        spokenHypotheses = st.hypotheses,
                        engineUsed = st.engineLabel
                    )
                    val isNewPractice = result.scorePercent >= 65 && entry.id !in state.practicedIds
                    container.gameAudioManager.playGameplaySfx(
                        if (result.scorePercent >= 65) GameplaySfxEvent.PRONUNCIATION_PASS
                        else GameplaySfxEvent.PRONUNCIATION_RETRY
                    )
                    MascotReactionBus.emit(
                        state = when {
                            result.scorePercent >= 85 -> MascotAnimationState.SURPRISE
                            result.scorePercent >= 65 -> MascotAnimationState.CORRECT
                            else -> MascotAnimationState.THINKING
                        },
                        source = "pronunciation_check"
                    )
                    if (isNewPractice) {
                        container.gamificationRepository.recordPronunciationPractice(entry.id)
                    }
                    _uiState.update {
                        it.copy(
                            checkResult = result,
                            practicedIds = if (isNewPractice) it.practicedIds + entry.id else it.practicedIds,
                            xpEarned = if (isNewPractice) it.xpEarned + 15 else it.xpEarned
                        )
                    }
                }
            }
        }
    }

    fun selectWordbook(wordbookId: String?) {
        val next = _uiState.value.activeFilter.copy(
            oxfordOnly = wordbookId == "oxford",
            wordbooks = wordbookId?.let { setOf(it) } ?: emptySet()
        )
        updateFilter(next)
    }

    fun selectCefr(cefr: String?) {
        val next = _uiState.value.activeFilter.copy(
            cefrLevel = cefr,
            cefrLevels = cefr?.let { setOf(it) } ?: emptySet()
        )
        updateFilter(next)
    }

    fun selectPos(pos: PartOfSpeech?) {
        val next = _uiState.value.activeFilter.copy(
            partOfSpeech = pos,
            partsOfSpeech = pos?.let { setOf(it) } ?: emptySet()
        )
        updateFilter(next)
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
        updateFilter(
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
        updateFilter(SessionFilter(sessionSize = 40))
    }

    private fun updateFilter(filter: SessionFilter) {
        container.pronunciationPlayer.stop()
        container.speechRecognizer.resetState()
        if (_uiState.value.isLoading) {
            _uiState.update { it.copy(activeFilter = filter, checkResult = null) }
            return
        }
        val filtered = applyFilterToPool(allEntries, filter)
        _uiState.update {
            it.copy(
                entries = filtered,
                currentIndex = 0,
                activeFilter = filter,
                checkResult = null
            )
        }
    }

    private fun applyFilterToPool(pool: List<WordEntry>, filter: SessionFilter): List<WordEntry> {
        val cefrFilter = filter.effectiveCefrLevels
        val posFilter = filter.effectivePartsOfSpeech
        val bookFilter = filter.effectiveWordbooks
        var matched = pool.filter { entry ->
            val matchCefr = cefrFilter.isEmpty() ||
                (entry.cefrLevel != null && cefrFilter.any { it.equals(entry.cefrLevel, ignoreCase = true) })
            val matchPos = posFilter.isEmpty() || entry.partOfSpeech in posFilter
            val matchBook = bookFilter.isEmpty() || bookFilter.any { entry.matchesWordbook(it) }
            val matchFav = !filter.favoritesOnly || entry.isFavorite
            matchCefr && matchPos && matchBook && matchFav
        }
        if (matched.isEmpty() && isJourneySession && filter.hasAnyFilter) {
            if (bookFilter.isNotEmpty()) {
                matched = pool.filter { entry -> bookFilter.any { entry.matchesWordbook(it) } }
            }
            if (matched.isEmpty() && cefrFilter.isNotEmpty()) {
                matched = pool.filter { entry ->
                    entry.cefrLevel != null && cefrFilter.any { it.equals(entry.cefrLevel, ignoreCase = true) }
                }
            }
            if (matched.isEmpty()) matched = pool
        }
        return if (useCustomFilter || isJourneySession) {
            matched.take(filter.sessionSize.coerceAtLeast(1))
        } else {
            matched
        }
    }

    fun selectAccent(accent: Accent) {
        _uiState.update { it.copy(selectedAccent = accent) }
        playCurrent(accent)
    }

    fun toggleSlowMode() {
        _uiState.update { it.copy(slowMode = !it.slowMode) }
    }

    fun switchTtsEngine(enginePackage: String) {
        container.pronunciationPlayer.switchTtsEngine(enginePackage)
    }

    fun playCurrent(accent: Accent = _uiState.value.selectedAccent) {
        val entry = _uiState.value.currentEntry ?: return
        val rate = if (_uiState.value.slowMode) 0.72f else 1.0f
        container.pronunciationPlayer.play(
            wordEntryId = entry.id,
            textToSpeak = entry.lemma,
            accent = accent,
            variant = entry.pronunciationFor(accent),
            speechRate = rate
        )
    }

    fun playExampleSentence() {
        val entry = _uiState.value.currentEntry ?: return
        val sentence = entry.examples.firstOrNull()?.sentence ?: return
        val accent = _uiState.value.selectedAccent
        val rate = if (_uiState.value.slowMode) 0.78f else 0.98f
        container.pronunciationPlayer.play(
            wordEntryId = entry.id,
            textToSpeak = sentence,
            accent = accent,
            variant = null,
            speechRate = rate
        )
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(micPermissionDenied = !granted) }
        if (granted) {
            startPronunciationCheck()
        }
    }

    fun startPronunciationCheck() {
        container.pronunciationPlayer.stop()
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.PRONUNCIATION_START)
        _uiState.update { it.copy(checkResult = null, micPermissionDenied = false) }
        viewModelScope.launch {
            container.speechRecognizer.startListening(_uiState.value.selectedAccent)
        }
    }

    fun stopPronunciationCheck() {
        container.speechRecognizer.stopListening()
    }

    fun downloadVoskModel() {
        viewModelScope.launch {
            container.speechRecognizer.downloadVoskOfflineModel()
        }
    }

    fun replaySession() {
        journeyRecorded = false
        container.pronunciationPlayer.stop()
        container.speechRecognizer.resetState()
        _uiState.update {
            it.copy(
                currentIndex = 0,
                isComplete = false,
                checkResult = null,
                isReplayingSnapshot = true
            )
        }
    }

    fun startNewSession() {
        journeyRecorded = false
        container.pronunciationPlayer.stop()
        container.speechRecognizer.resetState()
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            val filter = _uiState.value.activeFilter
            val prevIds = _uiState.value.entries.take(15).map { it.id }.toSet()
            val pool = applyFilterToPool(allEntries, filter)
            val fresh = pool.filterNot { it.id in prevIds }.ifEmpty { pool }
            val modeId = if (useCustomFilter) "custom_play" else "pronunciation"
            if (!isJourneySession && fresh.isNotEmpty()) {
                container.settingsRepository.saveModeSessionSnapshot(
                    ModeSessionSnapshot(
                        modeId = modeId,
                        courseTrackId = settings.activeCourseTrackId,
                        wordEntryIds = fresh.take(15).map { it.id },
                        previewWords = fresh.take(4).map { it.lemma },
                        lastScorePercent = null,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update {
                it.copy(
                    entries = fresh,
                    currentIndex = 0,
                    isComplete = false,
                    checkResult = null,
                    isReplayingSnapshot = false
                )
            }
        }
    }

    fun markPracticedAndNext() {
        val state = _uiState.value
        val entry = state.currentEntry ?: return
        val isNewPractice = entry.id !in state.practicedIds
        container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.PRONUNCIATION_PASS)
        val hasMore = state.currentIndex + 1 < state.entries.size
        val finishingJourney = !hasMore && isJourneySession
        MascotReactionBus.emit(
            state = if (finishingJourney) MascotAnimationState.CELEBRATE else MascotAnimationState.HAPPY,
            source = if (finishingJourney) "pronunciation_complete" else "pronunciation_next"
        )
        val shouldRecordJourney = finishingJourney && !journeyRecorded
        if (shouldRecordJourney) {
            journeyRecorded = true
        }
        container.appScope.launch {
            withContext(NonCancellable) {
                if (isNewPractice) {
                    container.gamificationRepository.recordPronunciationPractice(entry.id)
                }
                if (shouldRecordJourney) {
                    container.gamificationRepository.recordJourneyNodeCompletion(journeyNodeId!!, 100)
                }
            }
        }
        container.pronunciationPlayer.stop()
        container.speechRecognizer.resetState()
        _uiState.update {
            if (finishingJourney) {
                it.copy(
                    practicedIds = it.practicedIds + entry.id,
                    xpEarned = if (isNewPractice) it.xpEarned + 12 else it.xpEarned,
                    checkResult = null,
                    isComplete = true
                )
            } else {
                it.copy(
                    practicedIds = it.practicedIds + entry.id,
                    xpEarned = if (isNewPractice) it.xpEarned + 12 else it.xpEarned,
                    checkResult = null,
                    currentIndex = if (it.currentIndex + 1 < it.entries.size) it.currentIndex + 1 else 0
                )
            }
        }
    }

    fun previous() {
        container.pronunciationPlayer.stop()
        container.speechRecognizer.resetState()
        _uiState.update {
            if (it.currentIndex > 0) it.copy(currentIndex = it.currentIndex - 1, checkResult = null) else it
        }
    }

    override fun onCleared() {
        super.onCleared()
        container.pronunciationPlayer.stop()
        container.speechRecognizer.stopListening()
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
            PronunciationViewModel(container, useCustomFilter, initialCefr, journeyNodeId, replayPreviousSet) as T
    }
}
