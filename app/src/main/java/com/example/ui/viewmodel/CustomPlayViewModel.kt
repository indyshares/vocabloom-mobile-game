package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.SessionFilter
import com.example.domain.model.WordbookCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class CustomPlayUiState(
    val selectedMode: CustomPlayMode = CustomPlayMode.FLASHCARDS,
    val filter: SessionFilter = SessionFilter(sessionSize = 10),
    val totalActiveEntries: Int = 0,
    val matchingCount: Int = 0,
    val wordbookCounts: Map<String, Int> = emptyMap(),
    val cefrCounts: Map<String, Int> = emptyMap(),
    val posCounts: Map<PartOfSpeech, Int> = emptyMap()
)

class CustomPlayViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val modeFlow = MutableStateFlow(CustomPlayMode.FLASHCARDS)
    private val filterFlow = MutableStateFlow(container.customPlayFilter.value)

    val uiState: StateFlow<CustomPlayUiState> = combine(
        modeFlow,
        filterFlow,
        container.vocabularyRepository.observeWordEntries()
    ) { mode, filter, allEntries ->
        val cefrFilter = filter.effectiveCefrLevels
        val posFilter = filter.effectivePartsOfSpeech
        val bookFilter = filter.effectiveWordbooks

        val matching = allEntries.count { entry ->
            val matchCefr = cefrFilter.isEmpty() ||
                (entry.cefrLevel != null && cefrFilter.any { it.equals(entry.cefrLevel, ignoreCase = true) })
            val matchPos = posFilter.isEmpty() || entry.partOfSpeech in posFilter
            val matchBook = bookFilter.isEmpty() || bookFilter.any { entry.matchesWordbook(it) }
            val matchFav = !filter.favoritesOnly || entry.isFavorite
            matchCefr && matchPos && matchBook && matchFav
        }

        val bookCounts = WordbookCatalog.allWordbooks.associate { book ->
            book.id to allEntries.count { it.matchesWordbook(book.id) }
        }
        val cefrCounts = WordbookCatalog.cefrLevels.associateWith { lvl ->
            allEntries.count { it.cefrLevel.equals(lvl, ignoreCase = true) }
        }
        val posCounts = PartOfSpeech.entries.associateWith { pos ->
            allEntries.count { it.partOfSpeech == pos }
        }

        CustomPlayUiState(
            selectedMode = mode,
            filter = filter,
            totalActiveEntries = allEntries.size,
            matchingCount = matching,
            wordbookCounts = bookCounts,
            cefrCounts = cefrCounts,
            posCounts = posCounts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomPlayUiState())

    fun selectMode(mode: CustomPlayMode) {
        modeFlow.value = mode
    }

    fun toggleWordbook(wordbookId: String) {
        filterFlow.update { current ->
            val next = current.effectiveWordbooks.toMutableSet()
            if (wordbookId in next) next.remove(wordbookId) else next.add(wordbookId)
            current.copy(wordbooks = next, oxfordOnly = false)
        }
    }

    fun clearWordbooks() {
        filterFlow.update { it.copy(wordbooks = emptySet(), oxfordOnly = false) }
    }

    fun toggleCefr(level: String) {
        filterFlow.update { current ->
            val next = current.effectiveCefrLevels.toMutableSet()
            if (level in next) next.remove(level) else next.add(level)
            current.copy(cefrLevels = next, cefrLevel = null)
        }
    }

    fun clearCefr() {
        filterFlow.update { it.copy(cefrLevels = emptySet(), cefrLevel = null) }
    }

    fun togglePos(pos: PartOfSpeech) {
        filterFlow.update { current ->
            val next = current.effectivePartsOfSpeech.toMutableSet()
            if (pos in next) next.remove(pos) else next.add(pos)
            current.copy(partsOfSpeech = next, partOfSpeech = null)
        }
    }

    fun clearPos() {
        filterFlow.update { it.copy(partsOfSpeech = emptySet(), partOfSpeech = null) }
    }

    fun toggleFavoritesOnly() {
        filterFlow.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleUnlearnedFirst() {
        filterFlow.update { it.copy(unlearnedFirst = !it.unlearnedFirst) }
    }

    fun setSessionSize(size: Int) {
        filterFlow.update { it.copy(sessionSize = size) }
    }

    fun resetAll() {
        filterFlow.value = SessionFilter(sessionSize = 10)
    }

    fun commitFilterForPlay(): CustomPlayMode {
        container.customPlayFilter.value = filterFlow.value
        return modeFlow.value
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CustomPlayViewModel(container) as T
    }
}
