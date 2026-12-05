package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LearningJourneyNodeProgressEntity
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.MascotReactionBus
import com.example.domain.model.Accent
import com.example.domain.model.Achievement
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.ClassificationScheme
import com.example.domain.model.ContinueLearningState
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CourseTrackSummary
import com.example.domain.model.DailyRewardStatus
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.InstalledDataset
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.LevelInfo
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotAudioEvent
import com.example.domain.model.MascotMood
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.PersonalStats
import com.example.domain.model.PlayerProfile
import com.example.domain.model.PlayerRank
import com.example.domain.model.QuestProgress
import com.example.domain.model.VerificationStatus
import com.example.domain.model.VocabCourseCatalog
import com.example.domain.model.VocabCourseTrack
import com.example.domain.model.WordEntry
import com.example.domain.model.WordbookCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val activeCourseTrack: VocabCourseTrack = VocabCourseCatalog.findById(null),
    val courseTrackSummaries: List<CourseTrackSummary> = emptyList(),
    val modeSessionSnapshots: Map<String, ModeSessionSnapshot> = emptyMap(),
    val isLoaded: Boolean = false
)

private data class HomeUiMeta(
    val rewardPopup: Pair<Int, Int>?,
    val levelUp: Int?,
    val celebrated: Boolean,
    val snapshots: Map<String, ModeSessionSnapshot>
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
            runCatching {
                val (_, savedFilter) = container.settingsRepository.savedCustomPlayConfig.first()
                container.customPlayFilter.value = savedFilter
            }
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
        container.datasetRepository.hasUpdateAvailable,
        container.database.playerProgressDao().observeJourneyNodeProgress()
    ) { values ->
        values
    }

    private val uiEventFlow = combine(
        rewardPopupFlow,
        levelUpFlow,
        justCelebratedFlow,
        container.settingsRepository.modeSessionSnapshots
    ) { rewardPopup, levelUp, celebrated, snapshots ->
        HomeUiMeta(rewardPopup, levelUp, celebrated, snapshots)
    }

    val homeState: StateFlow<HomeUiState> = combine(
        coreProgressCombine,
        container.economyAndCosmeticRepository.catalog,
        container.economyAndCosmeticRepository.observeEquippedBySlot(),
        uiEventFlow
    ) { values, catalog, equippedIds, uiEvents ->
        val rewardPopup = uiEvents.rewardPopup
        val levelUp = uiEvents.levelUp
        val celebrated = uiEvents.celebrated
        val settings = values[0] as AppSettings
        val profile = values[1] as PlayerProfile
        val dueCount = values[2] as Int
        @Suppress("UNCHECKED_CAST")
        val words = values[3] as List<WordEntry>
        @Suppress("UNCHECKED_CAST")
        val quests = values[4] as List<QuestProgress>
        val dataset = values[5] as InstalledDataset?
        val stats = values[6] as PersonalStats
        @Suppress("UNCHECKED_CAST")
        val achievements = values[7] as List<Achievement>
        val dailyReward = values[8] as DailyRewardStatus
        val continueState = values[9] as ContinueLearningState
        val hasUpdate = values[10] as Boolean
        @Suppress("UNCHECKED_CAST")
        val journeyRows = values[11] as List<LearningJourneyNodeProgressEntity>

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

        // Single-pass aggregation across active words for O(1) track summary construction
        val entryIdsByScheme = HashMap<ClassificationScheme, HashSet<String>>()
        val learnedIdsByScheme = HashMap<ClassificationScheme, HashSet<String>>()
        val cefrsByScheme = HashMap<ClassificationScheme, HashSet<String>>()
        var allLearnedCount = 0
        for (w in words) {
            val isLearned = w.reviewState != null
            if (isLearned) allLearnedCount++
            val cefr = w.cefrLevel?.uppercase()
            for (cls in w.classifications) {
                if (cls.verificationStatus == VerificationStatus.VERIFIED && cls.scheme != ClassificationScheme.CEFR) {
                    entryIdsByScheme.getOrPut(cls.scheme) { HashSet() }.add(w.id)
                    if (isLearned) {
                        learnedIdsByScheme.getOrPut(cls.scheme) { HashSet() }.add(w.id)
                    }
                    if (!cefr.isNullOrBlank()) {
                        cefrsByScheme.getOrPut(cls.scheme) { HashSet() }.add(cefr)
                    }
                }
            }
        }
        val rowsByTrack = journeyRows.groupBy { row ->
            row.courseTrackId.ifBlank { GamificationEngine.trackIdFromJourneyNodeId(row.nodeId) }
        }
        val trackSummaries = VocabCourseCatalog.allTracks.map { track ->
            val wordCount: Int
            val learnedCount: Int
            val trackCefrs: Set<String>?
            if (track.wordbookId == null) {
                wordCount = words.size
                learnedCount = allLearnedCount
                trackCefrs = null
            } else {
                val schemes = WordbookCatalog.findById(track.wordbookId)?.schemes
                    ?: setOf(ClassificationScheme.fromCode(track.wordbookId))
                if (schemes.size == 1) {
                    val sc = schemes.first()
                    wordCount = entryIdsByScheme[sc]?.size ?: 0
                    learnedCount = learnedIdsByScheme[sc]?.size ?: 0
                    trackCefrs = cefrsByScheme[sc]
                } else {
                    val wordUnion = HashSet<String>()
                    val learnedUnion = HashSet<String>()
                    val cefrUnion = HashSet<String>()
                    for (sc in schemes) {
                        entryIdsByScheme[sc]?.let { wordUnion.addAll(it) }
                        learnedIdsByScheme[sc]?.let { learnedUnion.addAll(it) }
                        cefrsByScheme[sc]?.let { cefrUnion.addAll(it) }
                    }
                    wordCount = wordUnion.size
                    learnedCount = learnedUnion.size
                    trackCefrs = cefrUnion
                }
            }
            val orderedIds = GamificationEngine.orderedJourneyNodeIds(track.id, trackCefrs)
            val totalPlayable = orderedIds.count { !GamificationEngine.baseJourneyNodeId(it).endsWith("_chest") }
            val trackRows = rowsByTrack[track.id].orEmpty()
            val completedNodes = trackRows.count { row ->
                !GamificationEngine.baseJourneyNodeId(row.nodeId).endsWith("_chest") &&
                    (row.status == JourneyNodeStatus.COMPLETED.name || row.status == JourneyNodeStatus.MASTERED.name)
            }.coerceAtMost(totalPlayable)
            val starsEarned = trackRows
                .filter { !GamificationEngine.baseJourneyNodeId(it.nodeId).endsWith("_chest") }
                .sumOf { it.starsEarned.coerceIn(0, 3) }
            CourseTrackSummary(
                track = track,
                totalWords = wordCount,
                learnedWords = learnedCount,
                completedNodes = completedNodes,
                totalNodes = totalPlayable,
                starsEarned = starsEarned,
                starsTotal = totalPlayable * 3
            )
        }
        val activeTrack = VocabCourseCatalog.findById(settings.activeCourseTrackId)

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
            activeCourseTrack = activeTrack,
            courseTrackSummaries = trackSummaries,
            modeSessionSnapshots = uiEvents.snapshots,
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

    fun selectCourseTrack(trackId: String) {
        viewModelScope.launch {
            container.settingsRepository.setActiveCourseTrackId(trackId)
        }
    }

    fun setSrsTargetRetention(retention: Float) {
        viewModelScope.launch {
            container.settingsRepository.setSrsTargetRetention(retention)
        }
    }

    fun completeOnboarding(
        preferredAccent: Accent,
        dailyGoal: Int,
        courseTrackId: String = VocabCourseCatalog.DEFAULT_TRACK_ID
    ) {
        viewModelScope.launch {
            container.settingsRepository.setActiveCourseTrackId(courseTrackId)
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
