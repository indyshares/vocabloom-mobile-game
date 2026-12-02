package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.model.Achievement
import com.example.domain.model.LevelInfo
import com.example.domain.model.PersonalStats
import com.example.domain.model.PlayerProfile
import com.example.domain.model.QuestProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProgressUiState(
    val profile: PlayerProfile? = null,
    val levelInfo: LevelInfo = GamificationEngine.computeLevelInfo(0),
    val quests: List<QuestProgress> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val stats: PersonalStats? = null
)

class ProgressViewModel(
    private val container: AppContainer
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        container.gamificationRepository.observePlayerProfile(),
        container.gamificationRepository.observeDailyQuests(),
        container.gamificationRepository.observeAchievements(),
        container.gamificationRepository.observePersonalStats()
    ) { profile, quests, achievements, stats ->
        ProgressUiState(
            profile = profile,
            levelInfo = GamificationEngine.computeLevelInfo(profile.totalXp),
            quests = quests,
            achievements = achievements,
            stats = stats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgressUiState())

    fun claimQuest(questId: String) {
        viewModelScope.launch {
            container.gamificationRepository.claimQuestReward(questId)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProgressViewModel(container) as T
    }
}
