package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceGameDao {
    @Query("SELECT * FROM installed_source_packages ORDER BY moduleId ASC")
    fun observeInstalledPackages(): Flow<List<InstalledSourcePackageEntity>>

    @Query("SELECT * FROM installed_source_packages ORDER BY moduleId ASC")
    suspend fun getInstalledPackagesOnce(): List<InstalledSourcePackageEntity>

    @Query("SELECT * FROM installed_source_packages WHERE moduleId = :moduleId LIMIT 1")
    suspend fun getPackage(moduleId: String): InstalledSourcePackageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(pkg: InstalledSourcePackageEntity)

    @Query("DELETE FROM installed_source_packages WHERE moduleId = :moduleId")
    suspend fun deletePackage(moduleId: String)

    @Query("SELECT * FROM content_update_history ORDER BY timestampMs DESC LIMIT 100")
    fun observeUpdateHistory(): Flow<List<ContentUpdateHistoryEntity>>

    @Query("SELECT * FROM content_update_history ORDER BY timestampMs DESC LIMIT 100")
    suspend fun getUpdateHistoryOnce(): List<ContentUpdateHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdateHistory(entry: ContentUpdateHistoryEntity)

    @Query("SELECT * FROM installed_assets ORDER BY moduleId ASC, assetId ASC")
    fun observeInstalledAssets(): Flow<List<InstalledAssetEntity>>

    @Query("SELECT * FROM installed_assets WHERE moduleId = :moduleId")
    suspend fun getAssetsForModule(moduleId: String): List<InstalledAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<InstalledAssetEntity>)

    @Query("DELETE FROM installed_assets WHERE moduleId = :moduleId")
    suspend fun deleteAssetsForModule(moduleId: String)

    @Transaction
    suspend fun activateSourceModule(
        pkg: InstalledSourcePackageEntity,
        assets: List<InstalledAssetEntity>,
        history: ContentUpdateHistoryEntity
    ) {
        upsertPackage(pkg)
        deleteAssetsForModule(pkg.moduleId)
        if (assets.isNotEmpty()) {
            assets.chunked(250).forEach { upsertAssets(it) }
        }
        insertUpdateHistory(history)
    }
}

@Dao
interface EconomyAndCosmeticDao {
    @Query("SELECT * FROM reward_ledger ORDER BY timestampMs DESC LIMIT 120")
    fun observeRewardLedger(): Flow<List<RewardLedgerEntity>>

    @Query("SELECT * FROM reward_ledger ORDER BY timestampMs DESC")
    suspend fun getAllLedgerOnce(): List<RewardLedgerEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM reward_ledger WHERE eventId = :eventId)")
    suspend fun hasLedgerEvent(eventId: String): Boolean

    @Query(
        "SELECT COALESCE(SUM(coinDelta), 0) FROM reward_ledger " +
            "WHERE bangkokDate = :bangkokDate AND coinDelta > 0 AND validationStatus = 'APPROVED' " +
            "AND activityType IN ('FLASHCARD_LEARN', 'SRS_REVIEW', 'QUIZ_ANSWER', 'PRONUNCIATION')"
    )
    suspend fun getDailyRegularCoinsEarned(bangkokDate: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLedgerEntry(entry: RewardLedgerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLedgerEntries(entries: List<RewardLedgerEntity>)

    @Query("DELETE FROM reward_ledger")
    suspend fun clearLedger()

    @Query("SELECT * FROM owned_cosmetics ORDER BY acquiredAtMs DESC")
    fun observeOwnedCosmetics(): Flow<List<OwnedCosmeticEntity>>

    @Query("SELECT * FROM owned_cosmetics")
    suspend fun getOwnedCosmeticsOnce(): List<OwnedCosmeticEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM owned_cosmetics WHERE itemId = :itemId)")
    suspend fun isCosmeticOwned(itemId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnedCosmetic(item: OwnedCosmeticEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnedCosmetics(items: List<OwnedCosmeticEntity>)

    @Query("DELETE FROM owned_cosmetics")
    suspend fun clearOwnedCosmetics()

    @Query("SELECT * FROM equipped_cosmetics")
    fun observeEquippedCosmetics(): Flow<List<EquippedCosmeticEntity>>

    @Query("SELECT * FROM equipped_cosmetics")
    suspend fun getEquippedCosmeticsOnce(): List<EquippedCosmeticEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEquippedCosmetic(equipped: EquippedCosmeticEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEquippedCosmetics(equipped: List<EquippedCosmeticEntity>)

    @Query("DELETE FROM equipped_cosmetics WHERE slot = :slot")
    suspend fun unequipSlot(slot: String)

    @Query("DELETE FROM equipped_cosmetics")
    suspend fun clearEquippedCosmetics()

    @Query("SELECT * FROM claimed_level_rewards ORDER BY level ASC")
    fun observeClaimedLevelRewards(): Flow<List<ClaimedLevelRewardEntity>>

    @Query("SELECT * FROM claimed_level_rewards")
    suspend fun getClaimedLevelRewardsOnce(): List<ClaimedLevelRewardEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClaimedLevelReward(reward: ClaimedLevelRewardEntity): Long

    @Query("DELETE FROM claimed_level_rewards")
    suspend fun clearClaimedLevelRewards()

    @Query("SELECT * FROM activity_reward_tracker WHERE trackerKey = :key LIMIT 1")
    suspend fun getActivityTracker(key: String): ActivityRewardTrackerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityTracker(tracker: ActivityRewardTrackerEntity)

    @Query("SELECT * FROM player_mission_history ORDER BY cycleDate DESC, claimedAtMs DESC LIMIT 100")
    fun observeMissionHistory(): Flow<List<PlayerMissionHistoryEntity>>

    @Query("SELECT * FROM player_mission_history WHERE cycleDate = :cycleDate")
    suspend fun getMissionsForCycle(cycleDate: String): List<PlayerMissionHistoryEntity>

    @Query("SELECT * FROM player_mission_history ORDER BY cycleDate DESC LIMIT 40")
    suspend fun getRecentMissionsOnce(): List<PlayerMissionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissionHistory(entries: List<PlayerMissionHistoryEntity>)

    @Query("DELETE FROM player_mission_history")
    suspend fun clearMissionHistory()
}
