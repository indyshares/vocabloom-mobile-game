package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
import com.example.domain.model.Accent
import com.example.domain.model.Achievement
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.ContinueLearningState
import com.example.domain.model.CosmeticItem
import com.example.domain.model.DailyRewardStatus
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.InstalledDataset
import com.example.domain.model.LevelInfo
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotAudioEvent
import com.example.domain.model.MascotMood
import com.example.domain.model.PersonalStats
import com.example.domain.model.PlayerProfile
import com.example.domain.model.PlayerRank
import com.example.domain.model.QuestProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val profile: PlayerProfile? = null,
    val levelInfo: LevelInfo = GamificationEngine.computeLevelInfo(0),
    val playerRank: PlayerRank = PlayerRank.SPROUT_LEARNER,
    val equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    val dueReviewCount: Int = 0,
    val totalWordsCount: Int = 0,
    val quests: List<QuestProgress> = emptyList(),
    val installedDataset: InstalledDataset? = null,
    val personalStats: PersonalStats? = null,
    val achievements: List<Achievement> = emptyList(),
    val dailyRewardStatus: DailyRewardStatus? = null,
    val continueLearning: ContinueLearningState = ContinueLearningState(),
    val hasUpdateAvailable: Boolean = false,
    val mascotMood: MascotMood = MascotMood.HAPPY,
    val recentRewardPopup: Pair<Int, Int>? = null, // xp, coins
    val levelUpCelebrationLevel: Int? = null,
    val activeJourneyNodeId: String? = null,
    val isLoaded: Boolean = false
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val rewardPopupFlow = MutableStateFlow<Pair<Int, Int>?>(null)
    private val levelUpFlow = MutableStateFlow<Int?>(null)
    private val justCelebratedFlow = MutableStateFlow(false)
    private var lastObservedLevel: Int? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            container.datasetRepository.ensureStarterDatasetInstalled()
            container.gamificationRepository.ensureLocalProfile()
            container.sourceGamePackageManager.ensureCorePackageRegistered()
            container.economyAndCosmeticRepository.ensureCatalogAndStartersLoaded()
            // Check updates strictly once per app open when online
            val online = container.isNetworkAvailable()
            container.datasetRepository.checkForUpdatesOnLaunchIfNeeded(online)
            if (online) {
                runCatching { container.sourceGamePackageManager.refreshRemoteCatalog() }
            }
        }
    }

    private val coreProgressCombine = combine(
        container.settingsRepository.settings,
        container.gamificationRepository.observePlayerProfile(),
        container.reviewRepository.observeDueCount(System.currentTimeMillis()),
        container.vocabularyRepository.observeWordEntries(),
        container.gamificationRepository.observeDailyQuests(),
        container.datasetRepository.observeInstalledDataset(),
        container.gamificationRepository.observePersonalStats(),
        container.gamificationRepository.observeAchievements(),
        container.gamificationRepository.observeDailyRewardStatus(),
        container.settingsRepository.continueLearning,
        container.datasetRepository.hasUpdateAvailable
    ) { values ->
        values
    }

    private val uiEventFlow = combine(
        rewardPopupFlow,
        levelUpFlow,
        justCelebratedFlow
    ) { rewardPopup, levelUp, celebrated ->
        Triple(rewardPopup, levelUp, celebrated)
    }

    val homeState: StateFlow<HomeUiState> = combine(
        coreProgressCombine,
        container.economyAndCosmeticRepository.catalog,
        container.economyAndCosmeticRepository.observeEquippedBySlot(),
        uiEventFlow
    ) { values, catalog, equippedIds, uiEvents ->
        val (rewardPopup, levelUp, celebrated) = uiEvents
        val settings = values[0] as AppSettings
        val profile = values[1] as PlayerProfile
        val dueCount = values[2] as Int
        @Suppress("UNCHECKED_CAST")
        val words = values[3] as List<*>
        @Suppress("UNCHECKED_CAST")
        val quests = values[4] as List<QuestProgress>
        val dataset = values[5] as InstalledDataset?
        val stats = values[6] as PersonalStats
        @Suppress("UNCHECKED_CAST")
        val achievements = values[7] as List<Achievement>
        val dailyReward = values[8] as DailyRewardStatus
        val continueState = values[9] as ContinueLearningState
        val hasUpdate = values[10] as Boolean

        val levelInfo = GamificationEngine.computeLevelInfo(profile.totalXp)
        val prevLevel = lastObservedLevel
        if (prevLevel != null && levelInfo.level > prevLevel) {
            levelUpFlow.value = levelInfo.level
            justCelebratedFlow.value = true
            container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.LEVEL_UP)
            MascotReactionBus.emit(MascotAnimationState.LEVEL_UP, "main_level_up")
        }
        lastObservedLevel = levelInfo.level

        val mood = GamificationEngine.computeMascotMood(
            currentStreak = profile.currentStreak,
            todayActivityCount = stats.todayLearnedCount,
            justCelebrated = celebrated || levelUp != null
        )

        val byId = catalog.associateBy { it.itemId }
        val equippedMap = equippedIds.mapNotNull { (slot, id) ->
            byId[id]?.let { slot to it }
        }.toMap()

        HomeUiState(
            settings = settings,
            profile = profile,
            levelInfo = levelInfo,
            playerRank = PlayerRank.forLevel(levelInfo.level),
            equippedCosmetics = equippedMap,
            dueReviewCount = dueCount,
            totalWordsCount = words.size,
            quests = quests,
            installedDataset = dataset,
            personalStats = stats,
            achievements = achievements,
            dailyRewardStatus = dailyReward,
            continueLearning = continueState,
            hasUpdateAvailable = hasUpdate,
            mascotMood = mood,
            recentRewardPopup = rewardPopup,
            levelUpCelebrationLevel = levelUp,
            activeJourneyNodeId = GamificationEngine.findActiveJourneyNodeId(stats.journeyUnits),
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.settingsRepository.setLanguage(language)
        }
    }

    fun completeOnboarding(preferredAccent: Accent, dailyGoal: Int) {
        viewModelScope.launch {
            container.settingsRepository.setPreferredAccent(preferredAccent)
            container.settingsRepository.setDailyGoalCards(dailyGoal)
            container.settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun claimQuest(questId: String) {
        viewModelScope.launch {
            val (xp, coins) = container.gamificationRepository.claimQuestReward(questId)
            if (xp > 0 || coins > 0) {
                justCelebratedFlow.value = true
                rewardPopupFlow.value = xp to coins
                container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.MISSION_COMPLETE)
                MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "main_quest_claim")
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val (xp, coins) = container.gamificationRepository.claimDailyReward()
            if (xp > 0 || coins > 0) {
                justCelebratedFlow.value = true
                rewardPopupFlow.value = xp to coins
                container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.DAILY_REWARD_CLAIM)
                MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "main_daily_reward")
            }
        }
    }

    fun claimJourneyChest(nodeId: String) {
        viewModelScope.launch {
            val (xp, coins) = container.gamificationRepository.claimJourneyChest(nodeId)
            if (xp > 0 || coins > 0) {
                justCelebratedFlow.value = true
                rewardPopupFlow.value = xp to coins
                container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.DAILY_REWARD_CLAIM)
                MascotReactionBus.emit(MascotAnimationState.CELEBRATE, "journey_chest_claim")
            }
        }
    }

    fun recordJourneyNodeCompletion(nodeId: String, scorePercent: Int = 100) {
        viewModelScope.launch {
            container.gamificationRepository.recordJourneyNodeCompletion(nodeId, scorePercent)
        }
    }

    fun playMascotTapReaction() {
        container.gameAudioManager.playMascotAudio(MascotAudioEvent.TAP_REACTION)
    }

    fun dismissRewardPopup() {
        rewardPopupFlow.value = null
        justCelebratedFlow.value = false
    }

    fun dismissLevelUp() {
        levelUpFlow.value = null
        justCelebratedFlow.value = false
    }

    fun recordContinueActivity(modeRoute: String, wordbookId: String? = null, lastLemma: String? = null) {
        viewModelScope.launch {
            container.settingsRepository.recordContinueLearning(modeRoute, wordbookId, lastLemma)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(container) as T
    }
}
