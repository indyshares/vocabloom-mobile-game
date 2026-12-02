package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerMissionHistoryEntity
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.AssetReadinessItem
import com.example.domain.model.AudioAssetMetadata
import com.example.domain.model.CharacterLoadoutSnapshot
import com.example.domain.model.ContentUpdateHistoryEntry
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.InstalledSourcePackage
import com.example.domain.model.LevelInfo
import com.example.domain.model.LevelMilestoneReward
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotAssetAuditSummary
import com.example.domain.model.MascotAudioEvent
import com.example.domain.model.PlayerProfile
import com.example.domain.model.PlayerRank
import com.example.domain.model.QuestProgress
import com.example.domain.model.RewardLedgerRecord
import com.example.domain.model.ShopPurchaseResult
import com.example.domain.model.UiSfxEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GamificationAndContentUiState(
    val settings: AppSettings = AppSettings(),
    val profile: PlayerProfile? = null,
    val levelInfo: LevelInfo = GamificationEngine.computeLevelInfo(0),
    val playerRank: PlayerRank = PlayerRank.SPROUT_LEARNER,
    val catalog: List<CosmeticItem> = emptyList(),
    val ownedItemIds: Set<String> = emptySet(),
    val equippedBySlot: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    val levelMilestones: List<LevelMilestoneReward> = emptyList(),
    val quests: List<QuestProgress> = emptyList(),
    val missionHistory: List<PlayerMissionHistoryEntity> = emptyList(),
    val rewardLedger: List<RewardLedgerRecord> = emptyList(),
    val dailyCoinsEarnedToday: Int = 0,
    val audioCreditsCatalog: List<AudioAssetMetadata> = emptyList(),
    val updateHistory: List<ContentUpdateHistoryEntry> = emptyList(),
    val installedPackages: List<InstalledSourcePackage> = emptyList(),
    val assetReadinessList: List<AssetReadinessItem> = emptyList(),
    val mascotAuditSummary: MascotAssetAuditSummary? = null,
    val sourceGameStorageBytes: Long = 0L,
    val feedbackMessage: String? = null
)

class GamificationAndContentViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val feedbackFlow = MutableStateFlow<String?>(null)
    private val assetReadinessFlow = MutableStateFlow<List<AssetReadinessItem>>(emptyList())
    private val mascotAuditFlow = MutableStateFlow<MascotAssetAuditSummary?>(null)
    private val sourceStorageFlow = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            container.sourceGamePackageManager.ensureCorePackageRegistered()
            container.economyAndCosmeticRepository.ensureCatalogAndStartersLoaded()
            refreshAssetDiagnostics()
        }
    }

    private val baseEconomyFlow = combine(
        container.settingsRepository.settings,
        container.gamificationRepository.observePlayerProfile(),
        container.economyAndCosmeticRepository.catalog,
        container.economyAndCosmeticRepository.observeOwnedItemIds(),
        container.economyAndCosmeticRepository.observeEquippedBySlot(),
        container.economyAndCosmeticRepository.observeClaimedMilestoneLevels()
    ) { values: Array<Any?> ->
        values
    }

    private val missionsAndLedgerFlow = combine(
        container.gamificationRepository.observeDailyQuests(),
        container.database.economyAndCosmeticDao().observeMissionHistory(),
        container.economyAndCosmeticRepository.observeRewardLedger(),
        container.gameAudioManager.verifiedCatalog,
        container.sourceGamePackageManager.observeUpdateHistory(),
        container.sourceGamePackageManager.observeInstalledPackages()
    ) { values: Array<Any?> ->
        values
    }

    val uiState: StateFlow<GamificationAndContentUiState> = combine(
        baseEconomyFlow,
        missionsAndLedgerFlow,
        assetReadinessFlow,
        mascotAuditFlow,
        sourceStorageFlow,
        feedbackFlow
    ) { values: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val econ = values[0] as Array<Any?>
        @Suppress("UNCHECKED_CAST")
        val missions = values[1] as Array<Any?>
        @Suppress("UNCHECKED_CAST")
        val readiness = values[2] as List<AssetReadinessItem>
        val mascotAudit = values[3] as MascotAssetAuditSummary?
        val storageBytes = values[4] as Long
        val feedback = values[5] as String?
        val settings = econ[0] as AppSettings
        val profile = econ[1] as PlayerProfile
        @Suppress("UNCHECKED_CAST")
        val catalog = econ[2] as List<CosmeticItem>
        @Suppress("UNCHECKED_CAST")
        val ownedIds = econ[3] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val equippedIds = econ[4] as Map<EquipmentSlot, String>
        @Suppress("UNCHECKED_CAST")
        val claimedLevels = econ[5] as Set<Int>

        @Suppress("UNCHECKED_CAST")
        val quests = missions[0] as List<QuestProgress>
        @Suppress("UNCHECKED_CAST")
        val missionHistory = missions[1] as List<PlayerMissionHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val ledger = missions[2] as List<RewardLedgerRecord>
        @Suppress("UNCHECKED_CAST")
        val audioCatalog = missions[3] as List<AudioAssetMetadata>
        @Suppress("UNCHECKED_CAST")
        val updateHistory = missions[4] as List<ContentUpdateHistoryEntry>
        @Suppress("UNCHECKED_CAST")
        val installedPackages = missions[5] as List<InstalledSourcePackage>

        val byId = catalog.associateBy { it.itemId }
        val equippedMap = equippedIds.mapNotNull { (slot, id) ->
            byId[id]?.let { slot to it }
        }.toMap()

        val levelInfo = GamificationEngine.computeLevelInfo(profile.totalXp)
        val todayBangkok = RewardConfig.currentBangkokDate()
        val earnedToday = ledger.filter {
            it.bangkokDate == todayBangkok &&
                it.coinDelta > 0 &&
                it.validationStatus == "APPROVED" &&
                it.activityType in setOf("FLASHCARD_LEARN", "SRS_REVIEW", "QUIZ_ANSWER", "PRONUNCIATION")
        }.sumOf { it.coinDelta }

        GamificationAndContentUiState(
            settings = settings,
            profile = profile,
            levelInfo = levelInfo,
            playerRank = PlayerRank.forLevel(levelInfo.level),
            catalog = catalog,
            ownedItemIds = ownedIds,
            equippedBySlot = equippedMap,
            levelMilestones = GamificationEngine.buildLevelMilestones(claimedLevels),
            quests = quests,
            missionHistory = missionHistory,
            rewardLedger = ledger,
            dailyCoinsEarnedToday = earnedToday,
            audioCreditsCatalog = audioCatalog,
            updateHistory = updateHistory,
            installedPackages = installedPackages,
            assetReadinessList = readiness,
            mascotAuditSummary = mascotAudit,
            sourceGameStorageBytes = storageBytes,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GamificationAndContentUiState())

    fun refreshAssetDiagnostics() {
        viewModelScope.launch {
            val catalog = container.economyAndCosmeticRepository.getCatalogSnapshot()
            val pkgs = container.database.sourceGameDao().getInstalledPackagesOnce().map {
                InstalledSourcePackage(
                    moduleId = it.moduleId,
                    version = it.version,
                    previousVersion = it.previousVersion,
                    activeDirPath = it.activeDirPath,
                    previousDirPath = it.previousDirPath,
                    checksumSha256 = it.checksumSha256,
                    packageSizeBytes = it.packageSizeBytes,
                    installedAtMs = it.installedAtMs,
                    isOptional = it.isOptional,
                    newAudioCount = it.newAudioCount,
                    updatedAudioCount = it.updatedAudioCount,
                    newAnimationCount = it.newAnimationCount,
                    updatedAnimationCount = it.updatedAnimationCount
                )
            }
            assetReadinessFlow.value = container.sourceGamePackageManager.buildAssetReadinessList(catalog, pkgs)
            mascotAuditFlow.value = container.characterAssetRepository.buildAuditSummary(catalog)
            sourceStorageFlow.value = container.sourceGamePackageManager.getSourceGameStorageBytes()
        }
    }

    fun purchaseCosmetic(item: CosmeticItem, autoEquip: Boolean = true) {
        viewModelScope.launch {
            when (val res = container.economyAndCosmeticRepository.purchaseCosmetic(item.itemId)) {
                is ShopPurchaseResult.Success -> {
                    container.gameAudioManager.playUiSfx(UiSfxEvent.PURCHASE_SUCCESS)
                    if (autoEquip) {
                        container.economyAndCosmeticRepository.equipCosmetic(res.item)
                    }
                    feedbackFlow.value = "ซื้อ ${res.item.nameTh} สำเร็จ! (คงเหลือ ${res.newBalance} เหรียญ)"
                }
                is ShopPurchaseResult.Failure -> {
                    container.gameAudioManager.playUiSfx(UiSfxEvent.PURCHASE_INSUFFICIENT)
                    feedbackFlow.value = res.reasonTh
                }
            }
        }
    }

    fun equipCosmetic(item: CosmeticItem) {
        viewModelScope.launch {
            val resolution = container.economyAndCosmeticRepository.equipCosmeticWithResolution(item)
            if (resolution != null) {
                container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
                container.gameAudioManager.playMascotAudio(MascotAudioEvent.OUTFIT_CHANGE)
                val msg = if (uiState.value.settings.language == AppLanguage.THAI) {
                    resolution.messageTh
                } else {
                    resolution.messageEn
                }
                if (!msg.isNullOrBlank()) {
                    feedbackFlow.value = msg
                }
            }
        }
    }

    fun unequipSlot(slot: EquipmentSlot) {
        viewModelScope.launch {
            container.economyAndCosmeticRepository.unequipSlot(slot)
            container.gameAudioManager.playUiSfx(UiSfxEvent.UNEQUIP_ITEM)
        }
    }

    fun saveMascotLoadout(
        draftEquipped: Map<EquipmentSlot, CosmeticItem>,
        draftPose: MascotAnimationState
    ) {
        viewModelScope.launch {
            val ok = container.economyAndCosmeticRepository.saveLoadoutSnapshot(draftEquipped, draftPose)
            if (ok) {
                container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
                container.gameAudioManager.playMascotAudio(MascotAudioEvent.HAPPY)
                feedbackFlow.value = if (uiState.value.settings.language == AppLanguage.THAI) {
                    "บันทึกชุดและท่าทางมาสคอตเรียบร้อยแล้ว"
                } else {
                    "Saved mascot outfit and pose"
                }
            }
        }
    }

    fun restoreMascotSnapshot(snapshot: CharacterLoadoutSnapshot) {
        viewModelScope.launch {
            val ok = container.economyAndCosmeticRepository.restoreLoadoutSnapshot(snapshot)
            if (ok) {
                container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
                feedbackFlow.value = if (uiState.value.settings.language == AppLanguage.THAI) {
                    "คืนค่าการแต่งตัวก่อนหน้าแล้ว"
                } else {
                    "Restored previous mascot appearance"
                }
            }
        }
    }

    fun resetLoadout() {
        viewModelScope.launch {
            container.economyAndCosmeticRepository.resetLoadoutToDefault()
            container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
            feedbackFlow.value = if (uiState.value.settings.language == AppLanguage.THAI) {
                "รีเซ็ตชุดมาสคอตเป็นค่าเริ่มต้นแล้ว"
            } else {
                "Reset mascot appearance to default"
            }
        }
    }

    fun randomizeLoadout() {
        viewModelScope.launch {
            container.economyAndCosmeticRepository.randomizeOwnedLoadout()
            container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
            container.gameAudioManager.playMascotAudio(MascotAudioEvent.HAPPY)
            feedbackFlow.value = if (uiState.value.settings.language == AppLanguage.THAI) {
                "สุ่มแต่งตัวมาสคอตเรียบร้อยแล้ว!"
            } else {
                "Randomized owned mascot loadout!"
            }
        }
    }

    fun setMascotPose(pose: String) {
        viewModelScope.launch {
            container.economyAndCosmeticRepository.setActiveMascotPose(pose)
            container.gameAudioManager.playMascotAudio(MascotAudioEvent.TAP_REACTION)
        }
    }

    fun equipTitle(titleId: String) {
        viewModelScope.launch {
            container.economyAndCosmeticRepository.equipPlayerTitle(titleId)
            container.gameAudioManager.playUiSfx(UiSfxEvent.EQUIP_ITEM)
            feedbackFlow.value = "เปลี่ยนฉายาเป็น $titleId แล้ว"
        }
    }

    fun claimLevelMilestone(level: Int) {
        viewModelScope.launch {
            val claimed = container.economyAndCosmeticRepository.claimLevelMilestone(level)
            if (claimed != null) {
                container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.LEVEL_UP)
                feedbackFlow.value = "รับรางวัลเลเวล $level (+${claimed.freeCoinBonus} เหรียญ) แล้ว!"
            }
        }
    }

    fun claimQuest(questId: String) {
        viewModelScope.launch {
            val (xp, coins) = container.gamificationRepository.claimQuestReward(questId)
            if (xp > 0 || coins > 0) {
                container.gameAudioManager.playGameplaySfx(GameplaySfxEvent.MISSION_COMPLETE)
                feedbackFlow.value = "รับรางวัลภารกิจแล้ว (+$xp XP, +$coins เหรียญ)"
            }
        }
    }

    fun previewCosmeticSound(assetId: String) {
        container.gameAudioManager.previewCosmeticSound(assetId)
    }

    fun playMascotGreeting() {
        container.gameAudioManager.playMascotAudio(MascotAudioEvent.GREETING)
    }

    fun rollbackPackage(moduleId: String) {
        viewModelScope.launch {
            val res = container.sourceGamePackageManager.rollbackModule(moduleId)
            refreshAssetDiagnostics()
            feedbackFlow.value = res.fold(
                onSuccess = { "ย้อนกลับ ${it.moduleId} เป็น v${it.version} สำเร็จ" },
                onFailure = { it.message ?: "ไม่สามารถย้อนกลับเวอร์ชันได้" }
            )
        }
    }

    fun dismissFeedback() {
        feedbackFlow.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GamificationAndContentViewModel(container) as T
    }
}
