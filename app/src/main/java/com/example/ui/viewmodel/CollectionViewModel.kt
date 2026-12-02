package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.CollectionGroup
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.WordEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollectionUiState(
    val searchQuery: String = "",
    val selectedPos: PartOfSpeech? = null,
    val selectedCefr: String? = null,
    val selectedWordbook: String? = null,
    val favoritesOnly: Boolean = false,
    val selectedCollectionId: String? = null,
    val words: List<WordEntry> = emptyList(),
    val collections: List<CollectionGroup> = emptyList(),
    val inspectedWord: WordEntry? = null
)

class CollectionViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(FilterCriteria())
    private val inspectedWordIdFlow = MutableStateFlow<String?>(null)

    private data class FilterCriteria(
        val pos: PartOfSpeech? = null,
        val cefr: String? = null,
        val wordbook: String? = null,
        val favoritesOnly: Boolean = false,
        val collectionId: String? = null
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchedWordsFlow = queryFlow.flatMapLatest { q ->
        container.vocabularyRepository.observeWordEntries(q)
    }

    val uiState: StateFlow<CollectionUiState> = combine(
        queryFlow,
        filterFlow,
        searchedWordsFlow,
        container.collectionRepository.observeCollections(),
        inspectedWordIdFlow
    ) { query, filter, allWords, collections, inspectedId ->
        val collectionWordSet = filter.collectionId?.let { cid ->
            collections.firstOrNull { it.id == cid }?.wordEntryIds?.toSet()
        }
        val filtered = allWords.filter { entry ->
            val matchPos = filter.pos == null || entry.partOfSpeech == filter.pos
            val matchCefr = filter.cefr == null || entry.cefrLevel.equals(filter.cefr, ignoreCase = true)
            val matchBook = filter.wordbook == null || entry.matchesWordbook(filter.wordbook)
            val matchFav = !filter.favoritesOnly || entry.isFavorite
            val matchCol = collectionWordSet == null || entry.id in collectionWordSet
            matchPos && matchCefr && matchBook && matchFav && matchCol
        }
        val inspected = inspectedId?.let { id -> allWords.firstOrNull { it.id == id } }
        CollectionUiState(
            searchQuery = query,
            selectedPos = filter.pos,
            selectedCefr = filter.cefr,
            selectedWordbook = filter.wordbook,
            favoritesOnly = filter.favoritesOnly,
            selectedCollectionId = filter.collectionId,
            words = filtered,
            collections = collections,
            inspectedWord = inspected
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionUiState())

    fun setSearchQuery(query: String) {
        queryFlow.value = query
    }

    fun setPosFilter(pos: PartOfSpeech?) {
        filterFlow.update { it.copy(pos = if (it.pos == pos) null else pos) }
    }

    fun setCefrFilter(cefr: String?) {
        filterFlow.update { it.copy(cefr = if (it.cefr == cefr) null else cefr) }
    }

    fun setWordbookFilter(wordbookId: String?) {
        filterFlow.update { it.copy(wordbook = if (it.wordbook == wordbookId) null else wordbookId) }
    }

    fun toggleFavoritesOnly() {
        filterFlow.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun selectCollection(collectionId: String?) {
        filterFlow.update {
            it.copy(collectionId = if (it.collectionId == collectionId) null else collectionId)
        }
    }

    fun inspectWord(wordEntryId: String?) {
        inspectedWordIdFlow.value = wordEntryId
    }

    fun toggleFavorite(wordEntryId: String) {
        viewModelScope.launch {
            container.vocabularyRepository.toggleFavorite(wordEntryId)
        }
    }

    fun createCollection(name: String, emoji: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.collectionRepository.createCollection(name, emoji, description)
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            if (filterFlow.value.collectionId == collectionId) {
                filterFlow.update { it.copy(collectionId = null) }
            }
            container.collectionRepository.deleteCollection(collectionId)
        }
    }

    fun toggleWordInCollection(collectionId: String, wordEntryId: String, currentlyIn: Boolean) {
        viewModelScope.launch {
            if (currentlyIn) {
                container.collectionRepository.removeWordFromCollection(collectionId, wordEntryId)
            } else {
                container.collectionRepository.addWordToCollection(collectionId, wordEntryId)
            }
        }
    }

    fun speakWord(entry: WordEntry) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationPlayer.play(
                wordEntryId = entry.id,
                textToSpeak = entry.lemma,
                accent = settings.preferredAccent,
                variant = entry.pronunciationFor(settings.preferredAccent),
                speechRate = settings.speechRate
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CollectionViewModel(container) as T
    }
}
