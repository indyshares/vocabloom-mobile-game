package com.example.data.repository

import android.content.Context
import android.util.JsonReader
import androidx.room.withTransaction
import com.example.data.local.ActivityRewardTrackerEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ClaimedLevelRewardEntity
import com.example.data.local.EconomyAndCosmeticDao
import com.example.data.local.EquippedCosmeticEntity
import com.example.data.local.OwnedCosmeticEntity
import com.example.data.local.PlayerProgressDao
import com.example.data.local.RewardLedgerEntity
import com.example.data.local.SettingsDataStore
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.model.AssetProductionStatus
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CharacterLoadoutSnapshot
import com.example.domain.model.CosmeticCategory
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CosmeticRarity
import com.example.domain.model.EquipConflictResolution
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.LevelMilestoneReward
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.RewardGrantOutcome
import com.example.domain.model.RewardLedgerRecord
import com.example.domain.model.ShopPurchaseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.util.UUID

/**
 * Enforces idempotency, cooldowns, repetition diminishing returns, daily Bangkok coin cap (250),
 * and append-only reward ledger entries.
 */
class RewardValidationService(
    private val economyDao: EconomyAndCosmeticDao
) {
    suspend fun validateAndRecordRegularActivity(
        eventId: String,
        activityType: String,
        sourceId: String,
        baseXp: Int,
        baseCoins: Int,
        nowMs: Long = System.currentTimeMillis()
    ): RewardGrantOutcome {
        if (economyDao.hasLedgerEvent(eventId)) {
            val today = RewardConfig.currentBangkokDate(nowMs)
            val earned = economyDao.getDailyRegularCoinsEarned(today)
            return RewardGrantOutcome(
                granted = false,
                xpAwarded = 0,
                coinsAwarded = 0,
                status = "REJECTED_DUPLICATE",
                reasonTh = "ข้ามรางวัลซ้ำ (Idempotent)",
                reasonEn = "Duplicate reward event skipped",
                dailyCoinsEarnedToday = earned,
                dailyCoinLimit = RewardConfig.REGULAR_DAILY_COIN_CAP
            )
        }

        val today = RewardConfig.currentBangkokDate(nowMs)
        val trackerKey = "${today}_${activityType}_${sourceId}"
        val existingTracker = economyDao.getActivityTracker(trackerKey)
        val dailyCoinsSoFar = economyDao.getDailyRegularCoinsEarned(today)

        val cooldownBlocked = existingTracker != null &&
            RewardConfig.isSameWordCooldownActive(existingTracker.lastAwardedAtMs, nowMs)

        val (xpAwarded, coinsAwarded, status, reasonTh, reasonEn) = when {
            cooldownBlocked -> {
                val xp = (baseXp / 3).coerceAtLeast(1)
                Quintuple(
                    xp,
                    0,
                    "APPROVED",
                    "ฝึกซ้ำภายใน 5 นาที (รับ XP ฝึกฝน งดเหรียญซ้ำ)",
                    "Repeated within 5m cooldown (practice XP only)"
                )
            }
            else -> {
                val repeatCount = existingTracker?.completionCount ?: 0
                val scaledXp = RewardConfig.applyDiminishing(baseXp, repeatCount)
                val scaledCoins = RewardConfig.applyDiminishing(baseCoins, repeatCount)
                val cappedCoins = RewardConfig.clampRegularDailyCoins(scaledCoins, dailyCoinsSoFar)
                val statusStr = if (scaledCoins > 0 && cappedCoins == 0) "CAPPED" else "APPROVED"
                val rTh = when {
                    repeatCount >= 3 -> "ทำซ้ำครบเกณฑ์วันนี้แล้ว"
                    cappedCoins < scaledCoins -> "ถึงเพดานเหรียญรายวัน ${RewardConfig.REGULAR_DAILY_COIN_CAP} เหรียญแล้ว"
                    repeatCount > 0 -> "รางวัลลดหลั่นจากการทบทวนซ้ำวันนี้"
                    else -> "ได้รับรางวัลสำเร็จ"
                }
                val rEn = when {
                    repeatCount >= 3 -> "Daily repetition limit reached for item"
                    cappedCoins < scaledCoins -> "Daily regular coin limit (${RewardConfig.REGULAR_DAILY_COIN_CAP}) reached"
                    repeatCount > 0 -> "Diminished repeat reward"
                    else -> "Reward approved"
                }
                Quintuple(scaledXp, cappedCoins, statusStr, rTh, rEn)
            }
        }

        economyDao.upsertActivityTracker(
            ActivityRewardTrackerEntity(
                trackerKey = trackerKey,
                sourceId = sourceId,
                activityType = activityType,
                completionCount = (existingTracker?.completionCount ?: 0) + 1,
                lastAwardedAtMs = nowMs
            )
        )

        economyDao.insertLedgerEntry(
            RewardLedgerEntity(
                eventId = eventId,
                eventType = activityType,
                activityType = activityType,
                sourceId = sourceId,
                xpDelta = xpAwarded,
                coinDelta = coinsAwarded,
                timestampMs = nowMs,
                validationStatus = status,
                reason = reasonTh,
                syncStatus = "LOCAL",
                bangkokDate = today
            )
        )

        return RewardGrantOutcome(
            granted = xpAwarded > 0 || coinsAwarded > 0,
            xpAwarded = xpAwarded,
            coinsAwarded = coinsAwarded,
            status = status,
            reasonTh = reasonTh,
            reasonEn = reasonEn,
            dailyCoinsEarnedToday = dailyCoinsSoFar + coinsAwarded,
            dailyCoinLimit = RewardConfig.REGULAR_DAILY_COIN_CAP
        )
    }

    suspend fun recordBonusOrSpendEvent(
        eventId: String = UUID.randomUUID().toString(),
        eventType: String,
        activityType: String,
        sourceId: String,
        xpDelta: Int,
        coinDelta: Int,
        reason: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val today = RewardConfig.currentBangkokDate(nowMs)
        economyDao.insertLedgerEntry(
            RewardLedgerEntity(
                eventId = eventId,
                eventType = eventType,
                activityType = activityType,
                sourceId = sourceId,
                xpDelta = xpDelta,
                coinDelta = coinDelta,
                timestampMs = nowMs,
                validationStatus = "APPROVED",
                reason = reason,
                syncStatus = "LOCAL",
                bangkokDate = today
            )
        )
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}

/**
 * Loads the 1,200-item Cosmetic Catalog, handles Shop purchases in DB transactions,
 * Mascot equipment loadouts, poses, rank titles, and Level 1-100 milestone claims.
 */
class EconomyAndCosmeticRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val progressDao: PlayerProgressDao,
    private val economyDao: EconomyAndCosmeticDao,
    private val settingsStore: SettingsDataStore
) {
    private val validationService = RewardValidationService(economyDao)

    private val _catalog = MutableStateFlow<List<CosmeticItem>>(emptyList())
    val catalog: StateFlow<List<CosmeticItem>> = _catalog.asStateFlow()

    suspend fun ensureCatalogAndStartersLoaded() = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) {
            _catalog.value = loadCosmeticCatalogStreaming()
        }
        val items = _catalog.value
        val existingOwned = economyDao.getOwnedCosmeticsOnce()
        val existingIds = existingOwned.map { it.itemId }.toSet()
        val starters = items.filter { it.priceCoins == 0 || it.acquisitionMethod == "STARTER_FREE" }
        val missingStarters = starters.filter { it.itemId !in existingIds }
        val now = System.currentTimeMillis()
        if (existingOwned.isEmpty() && items.isNotEmpty()) {
            db.withTransaction {
                economyDao.upsertOwnedCosmetics(
                    starters.map {
                        OwnedCosmeticEntity(
                            itemId = it.itemId,
                            acquiredAtMs = now,
                            acquisitionSource = "STARTER_FREE",
                            purchasePriceCoins = 0,
                            transactionId = "starter_${it.itemId}"
                        )
                    }
                )
                val defaults = defaultStarterLoadoutItems(items).map {
                    EquippedCosmeticEntity(slot = it.slot.name, itemId = it.itemId, equippedAtMs = now)
                }
                if (defaults.isNotEmpty()) {
                    economyDao.upsertEquippedCosmetics(defaults)
                }
            }
        } else if (missingStarters.isNotEmpty()) {
            economyDao.upsertOwnedCosmetics(
                missingStarters.map {
                    OwnedCosmeticEntity(
                        itemId = it.itemId,
                        acquiredAtMs = now,
                        acquisitionSource = "STARTER_FREE",
                        purchasePriceCoins = 0,
                        transactionId = "starter_${it.itemId}"
                    )
                }
            )
        }
    }

    private fun defaultStarterLoadoutItems(items: List<CosmeticItem>): List<CosmeticItem> {
        val byId = items.associateBy { it.itemId }
        val starters = items.filter { it.priceCoins == 0 || it.acquisitionMethod == "STARTER_FREE" }
        val defaultLeaf = byId[CharacterIdentity.DEFAULT_HEADWEAR_ID]
            ?: starters.firstOrNull { it.slot == EquipmentSlot.HEADWEAR }
        val defaultNeck = byId[CharacterIdentity.DEFAULT_NECK_ID]
            ?: starters.firstOrNull { it.slot == EquipmentSlot.NECK }
        val defaultBack = byId[CharacterIdentity.DEFAULT_BACK_ID]
            ?: starters.firstOrNull { it.slot == EquipmentSlot.BACK }
        val defaultBg = starters.firstOrNull { it.slot == EquipmentSlot.PROFILE_BACKGROUND }
        val defaultTheme = starters.firstOrNull { it.slot == EquipmentSlot.FLASHCARD_THEME }
        // Starter owl wears iconic crown sprout leaf, coral scarf & explorer backpack — each independently removable
        return listOfNotNull(defaultLeaf, defaultNeck, defaultBack, defaultBg, defaultTheme)
    }

    fun observeOwnedItemIds(): Flow<Set<String>> =
        economyDao.observeOwnedCosmetics().map { list -> list.map { it.itemId }.toSet() }

    fun observeEquippedBySlot(): Flow<Map<EquipmentSlot, String>> =
        economyDao.observeEquippedCosmetics().map { list ->
            buildMap {
                list.forEach { entity ->
                    EquipmentSlot.fromRawOrNull(entity.slot)?.let { slot ->
                        put(slot, entity.itemId)
                    }
                }
            }
        }

    fun observeClaimedMilestoneLevels(): Flow<Set<Int>> =
        economyDao.observeClaimedLevelRewards().map { list -> list.map { it.level }.toSet() }

    fun observeRewardLedger(): Flow<List<RewardLedgerRecord>> =
        economyDao.observeRewardLedger().map { list ->
            list.map { e ->
                RewardLedgerRecord(
                    eventId = e.eventId,
                    eventType = e.eventType,
                    activityType = e.activityType,
                    sourceId = e.sourceId,
                    xpDelta = e.xpDelta,
                    coinDelta = e.coinDelta,
                    timestampMs = e.timestampMs,
                    validationStatus = e.validationStatus,
                    reason = e.reason,
                    syncStatus = e.syncStatus,
                    bangkokDate = e.bangkokDate
                )
            }
        }

    suspend fun getDailyRegularCoinsEarnedToday(): Int =
        economyDao.getDailyRegularCoinsEarned(RewardConfig.currentBangkokDate())

    suspend fun purchaseCosmetic(itemId: String): ShopPurchaseResult = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) {
            _catalog.value = loadCosmeticCatalogStreaming()
        }
        val item = _catalog.value.firstOrNull { it.itemId == itemId }
            ?: return@withContext ShopPurchaseResult.Failure("ไม่พบไอเทมนี้ในร้านค้า", "Item not found in catalog")

        var result: ShopPurchaseResult = ShopPurchaseResult.Failure("ไม่สามารถดำเนินการได้", "Unable to purchase")
        db.withTransaction {
            val profile = progressDao.getProfileOnce()
                ?: run {
                    result = ShopPurchaseResult.Failure("ไม่พบโปรไฟล์ผู้เล่น", "Player profile missing")
                    return@withTransaction
                }
            if (economyDao.isCosmeticOwned(itemId)) {
                result = ShopPurchaseResult.Failure("คุณเป็นเจ้าของไอเทมนี้อยู่แล้ว", "You already own this item")
                return@withTransaction
            }
            if (profile.level < item.unlockLevel) {
                result = ShopPurchaseResult.Failure(
                    "ต้องมีเลเวล ${item.unlockLevel} ขึ้นไป (ปัจจุบัน Lv.${profile.level})",
                    "Requires Level ${item.unlockLevel} (current: Lv.${profile.level})"
                )
                return@withTransaction
            }
            if (profile.coins < item.priceCoins) {
                result = ShopPurchaseResult.Failure(
                    "เหรียญไม่พอ (ต้องการ ${item.priceCoins} เหรียญ)",
                    "Insufficient coins (requires ${item.priceCoins})"
                )
                return@withTransaction
            }

            val txId = UUID.randomUUID().toString()
            val newBalance = (profile.coins - item.priceCoins).coerceAtLeast(0)
            progressDao.upsertProfile(profile.copy(coins = newBalance))
            economyDao.insertOwnedCosmetic(
                OwnedCosmeticEntity(
                    itemId = item.itemId,
                    acquiredAtMs = System.currentTimeMillis(),
                    acquisitionSource = "SHOP",
                    purchasePriceCoins = item.priceCoins,
                    transactionId = txId
                )
            )
            validationService.recordBonusOrSpendEvent(
                eventId = txId,
                eventType = "SHOP_PURCHASE",
                activityType = "SHOP_PURCHASE",
                sourceId = item.itemId,
                xpDelta = 0,
                coinDelta = -item.priceCoins,
                reason = "ซื้อ ${item.nameTh}"
            )
            result = ShopPurchaseResult.Success(item, newBalance)
        }
        result
    }

    suspend fun equipCosmeticWithResolution(item: CosmeticItem): EquipConflictResolution? = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) _catalog.value = loadCosmeticCatalogStreaming()
        val owned = economyDao.isCosmeticOwned(item.itemId) || item.priceCoins == 0
        if (!owned) return@withContext null

        val byId = _catalog.value.associateBy { it.itemId }
        val currentMap = buildMap<EquipmentSlot, CosmeticItem> {
            economyDao.getEquippedCosmeticsOnce().forEach { e ->
                val slot = EquipmentSlot.fromRawOrNull(e.slot) ?: return@forEach
                byId[e.itemId]?.let { put(slot, it) }
            }
        }
        val resolution = EquipmentCompatibilityService.equipWithCompatibility(currentMap, item)
        val now = System.currentTimeMillis()

        db.withTransaction {
            if (!economyDao.isCosmeticOwned(item.itemId)) {
                economyDao.insertOwnedCosmetic(
                    OwnedCosmeticEntity(
                        itemId = item.itemId,
                        acquiredAtMs = now,
                        acquisitionSource = "STARTER_FREE",
                        purchasePriceCoins = 0,
                        transactionId = "starter_${item.itemId}"
                    )
                )
            }
            resolution.autoUnequippedSlots.forEach { conflictingSlot ->
                economyDao.unequipSlot(conflictingSlot.name)
            }
            economyDao.upsertEquippedCosmetic(
                EquippedCosmeticEntity(
                    slot = item.slot.name,
                    itemId = item.itemId,
                    equippedAtMs = now
                )
            )
        }
        if (item.slot == EquipmentSlot.SOUND_PACK) {
            settingsStore.setActiveSoundPackId(item.itemId)
        }
        resolution
    }

    suspend fun equipCosmetic(item: CosmeticItem): Boolean =
        equipCosmeticWithResolution(item) != null

    suspend fun unequipSlot(slot: EquipmentSlot) = withContext(Dispatchers.IO) {
        economyDao.unequipSlot(slot.name)
        if (slot == EquipmentSlot.SOUND_PACK) {
            settingsStore.setActiveSoundPackId("pack_default")
        }
    }

    suspend fun saveLoadoutSnapshot(
        equipped: Map<EquipmentSlot, CosmeticItem>,
        pose: MascotAnimationState
    ): Boolean = withContext(Dispatchers.IO) {
        val ownedIds = economyDao.getOwnedCosmeticsOnce().map { it.itemId }.toSet()
        val validItems = equipped.filterValues { item ->
            item.itemId in ownedIds || item.priceCoins == 0
        }
        val now = System.currentTimeMillis()
        db.withTransaction {
            validItems.values.forEach { item ->
                if (!economyDao.isCosmeticOwned(item.itemId)) {
                    economyDao.insertOwnedCosmetic(
                        OwnedCosmeticEntity(
                            itemId = item.itemId,
                            acquiredAtMs = now,
                            acquisitionSource = "STARTER_FREE",
                            purchasePriceCoins = 0,
                            transactionId = "starter_${item.itemId}"
                        )
                    )
                }
            }
            economyDao.clearEquippedCosmetics()
            if (validItems.isNotEmpty()) {
                economyDao.upsertEquippedCosmetics(
                    validItems.map { (slot, item) ->
                        EquippedCosmeticEntity(slot.name, item.itemId, now)
                    }
                )
            }
            val profile = progressDao.getProfileOnce()
            if (profile != null) {
                progressDao.upsertProfile(profile.copy(activeMascotPose = pose.name))
            }
        }
        val soundPack = validItems[EquipmentSlot.SOUND_PACK]?.itemId ?: "pack_default"
        settingsStore.setActiveSoundPackId(soundPack)
        true
    }

    suspend fun restoreLoadoutSnapshot(snapshot: CharacterLoadoutSnapshot): Boolean =
        saveLoadoutSnapshot(snapshot.equippedBySlot, snapshot.activePose)

    suspend fun resetLoadoutToDefault() = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) _catalog.value = loadCosmeticCatalogStreaming()
        economyDao.clearEquippedCosmetics()
        val starters = defaultStarterLoadoutItems(_catalog.value)
        val now = System.currentTimeMillis()
        if (starters.isNotEmpty()) {
            economyDao.upsertEquippedCosmetics(
                starters.map { EquippedCosmeticEntity(it.slot.name, it.itemId, now) }
            )
        }
        progressDao.getProfileOnce()?.let { profile ->
            progressDao.upsertProfile(profile.copy(activeMascotPose = MascotAnimationState.IDLE.name))
        }
        settingsStore.setActiveSoundPackId("pack_default")
    }

    suspend fun randomizeOwnedLoadout() = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) _catalog.value = loadCosmeticCatalogStreaming()
        val ownedIds = economyDao.getOwnedCosmeticsOnce().map { it.itemId }.toSet()
        val ownedItems = _catalog.value.filter { it.itemId in ownedIds }
        val now = System.currentTimeMillis()
        var current = emptyMap<EquipmentSlot, CosmeticItem>()
        ownedItems.groupBy { it.slot }.values.forEach { list ->
            val choice = list.randomOrNull()
            if (choice != null) {
                current = EquipmentCompatibilityService.equipWithCompatibility(current, choice).equippedSlotsAfter
            }
        }
        db.withTransaction {
            economyDao.clearEquippedCosmetics()
            economyDao.upsertEquippedCosmetics(
                current.map { (slot, item) -> EquippedCosmeticEntity(slot.name, item.itemId, now) }
            )
        }
    }

    suspend fun setActiveMascotPose(pose: String) = withContext(Dispatchers.IO) {
        val profile = progressDao.getProfileOnce() ?: return@withContext
        progressDao.upsertProfile(profile.copy(activeMascotPose = pose))
    }

    suspend fun equipPlayerTitle(titleId: String) = withContext(Dispatchers.IO) {
        val profile = progressDao.getProfileOnce() ?: return@withContext
        progressDao.upsertProfile(profile.copy(equippedTitleId = titleId))
    }

    suspend fun claimLevelMilestone(level: Int): LevelMilestoneReward? = withContext(Dispatchers.IO) {
        if (_catalog.value.isEmpty()) _catalog.value = loadCosmeticCatalogStreaming()
        val milestone = GamificationEngine.buildLevelMilestones().firstOrNull { it.level == level }
            ?: return@withContext null

        var claimed: LevelMilestoneReward? = null
        db.withTransaction {
            val profile = progressDao.getProfileOnce() ?: return@withTransaction
            if (profile.level < level) return@withTransaction
            val existing = economyDao.getClaimedLevelRewardsOnce().any { it.level == level }
            if (existing) return@withTransaction

            val inserted = economyDao.insertClaimedLevelReward(
                ClaimedLevelRewardEntity(
                    level = level,
                    claimedAtMs = System.currentTimeMillis(),
                    coinDelta = milestone.freeCoinBonus,
                    cosmeticItemId = milestone.freeCosmeticItemId,
                    titleId = milestone.titleUnlockedEn
                )
            )
            if (inserted <= 0L) return@withTransaction

            val newCoins = profile.coins + milestone.freeCoinBonus
            progressDao.upsertProfile(profile.copy(coins = newCoins))

            milestone.freeCosmeticItemId?.let { cosId ->
                if (!economyDao.isCosmeticOwned(cosId)) {
                    economyDao.insertOwnedCosmetic(
                        OwnedCosmeticEntity(
                            itemId = cosId,
                            acquiredAtMs = System.currentTimeMillis(),
                            acquisitionSource = "LEVEL_MILESTONE",
                            purchasePriceCoins = 0,
                            transactionId = "milestone_$level"
                        )
                    )
                }
            }

            validationService.recordBonusOrSpendEvent(
                eventId = "level_milestone_$level",
                eventType = "LEVEL_MILESTONE",
                activityType = "LEVEL_MILESTONE",
                sourceId = "level_$level",
                xpDelta = 0,
                coinDelta = milestone.freeCoinBonus,
                reason = "รางวัลปลดล็อกเลเวล $level (${milestone.rank.titleTh})"
            )
            claimed = milestone.copy(isClaimed = true)
        }
        claimed
    }

    fun getCatalogSnapshot(): List<CosmeticItem> {
        if (_catalog.value.isEmpty()) {
            _catalog.value = loadCosmeticCatalogStreaming()
        }
        return _catalog.value
    }

    private fun loadCosmeticCatalogStreaming(): List<CosmeticItem> {
        val result = ArrayList<CosmeticItem>(1200)
        runCatching {
            context.assets.open("source_game/cosmetics/cosmetic_catalog_1200.json").use { stream ->
                JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.beginObject()
                    while (reader.hasNext()) {
                        if (reader.nextName() == "items") {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                result += readCosmeticItem(reader)
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endObject()
                }
            }
        }
        return result
    }

    private fun readCosmeticItem(reader: JsonReader): CosmeticItem {
        var itemId = ""
        var nameTh = ""
        var nameEn = ""
        var category = CosmeticCategory.OUTFIT
        var slot = EquipmentSlot.OUTFIT
        var descTh = ""
        var descEn = ""
        var theme = ""
        var rarity = CosmeticRarity.COMMON
        var priceCoins = 0
        var unlockLevel = 1
        var assetRef = ""
        var previewAsset = ""
        var animRef = ""
        var audioRef = "ui_equip"
        var animType = "NONE"
        var animDuration = 800
        var acqMethod = "SHOP"
        var releaseVersion = "2.2.0"
        var availState = "AVAILABLE"
        var moduleId = "source_game_cosmetics"
        var accentHex = "#FF7442"
        var secondaryHex = "#FFE3D5"
        var subCategory = ""
        var isMascotEquipment: Boolean? = null
        var productionStatus = AssetProductionStatus.GENERATION_PENDING
        var zOrder = 60
        var attachmentAnchor = "body_anchor"
        val compatibilityTags = mutableListOf<String>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "item_id" -> itemId = reader.nextString()
                "name_th" -> nameTh = reader.nextString()
                "name_en" -> nameEn = reader.nextString()
                "category" -> category = CosmeticCategory.fromKey(reader.nextString())
                "slot" -> slot = EquipmentSlot.fromRaw(reader.nextString())
                "description_th" -> descTh = reader.nextString()
                "description_en" -> descEn = reader.nextString()
                "theme" -> theme = reader.nextString()
                "rarity" -> rarity = CosmeticRarity.fromRaw(reader.nextString())
                "price_coins" -> priceCoins = reader.nextInt()
                "unlock_level" -> unlockLevel = reader.nextInt()
                "asset_reference" -> assetRef = reader.nextString()
                "preview_asset" -> previewAsset = reader.nextString()
                "animation_reference" -> animRef = reader.nextString()
                "audio_reference" -> audioRef = reader.nextString()
                "animation_type" -> animType = reader.nextString()
                "animation_duration_ms" -> animDuration = reader.nextInt()
                "acquisition_method" -> acqMethod = reader.nextString()
                "release_version" -> releaseVersion = reader.nextString()
                "availability_state" -> availState = reader.nextString()
                "module_id" -> moduleId = reader.nextString()
                "accent_hex" -> accentHex = reader.nextString()
                "secondary_hex" -> secondaryHex = reader.nextString()
                "sub_category" -> subCategory = reader.nextString()
                "is_mascot_equipment" -> isMascotEquipment = reader.nextBoolean()
                "production_status" -> productionStatus = AssetProductionStatus.fromRaw(reader.nextString())
                "z_order" -> zOrder = reader.nextInt()
                "attachment_anchor" -> attachmentAnchor = reader.nextString()
                "compatibility_tags" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        compatibilityTags += reader.nextString()
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return CosmeticItem(
            itemId = itemId,
            nameTh = nameTh,
            nameEn = nameEn,
            category = category,
            slot = slot,
            descriptionTh = descTh,
            descriptionEn = descEn,
            theme = theme,
            rarity = rarity,
            priceCoins = priceCoins,
            unlockLevel = unlockLevel,
            assetReference = assetRef,
            previewAsset = previewAsset,
            animationReference = animRef,
            audioReference = audioRef,
            animationType = animType,
            animationDurationMs = animDuration,
            acquisitionMethod = acqMethod,
            releaseVersion = releaseVersion,
            availabilityState = availState,
            moduleId = moduleId,
            accentHex = accentHex,
            secondaryHex = secondaryHex,
            subCategory = subCategory,
            isMascotEquipment = isMascotEquipment ?: slot.isMascotWearable,
            productionStatus = productionStatus,
            zOrder = zOrder,
            attachmentAnchor = attachmentAnchor,
            compatibilityTags = compatibilityTags
        )
    }
}
