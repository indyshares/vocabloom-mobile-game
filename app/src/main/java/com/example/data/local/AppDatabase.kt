package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LocalWordEntryEntity::class,
        LocalMeaningEntity::class,
        LocalExampleEntity::class,
        LocalPronunciationEntity::class,
        LocalClassificationEntity::class,
        ReviewStateEntity::class,
        PlayerProfileEntity::class,
        ProgressEventEntity::class,
        QuestProgressEntity::class,
        UnlockedAchievementEntity::class,
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionItemEntity::class,
        DailyActivityEntity::class,
        InstalledDatasetEntity::class,
        InstalledSourcePackageEntity::class,
        ContentUpdateHistoryEntity::class,
        InstalledAssetEntity::class,
        RewardLedgerEntity::class,
        OwnedCosmeticEntity::class,
        EquippedCosmeticEntity::class,
        ClaimedLevelRewardEntity::class,
        ActivityRewardTrackerEntity::class,
        PlayerMissionHistoryEntity::class,
        UserSoundProgressEntity::class,
        UserSoundAttemptEntity::class,
        UserSoundAchievementEntity::class,
        SoundContentVersionEntity::class,
        LearningJourneyNodeProgressEntity::class,
        MonthlyBadgeProgressEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun reviewDao(): ReviewDao
    abstract fun playerProgressDao(): PlayerProgressDao
    abstract fun collectionDao(): CollectionDao
    abstract fun datasetDao(): DatasetDao
    abstract fun sourceGameDao(): SourceGameDao
    abstract fun economyAndCosmeticDao(): EconomyAndCosmeticDao
    abstract fun soundAcademyDao(): SoundAcademyDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN dailyGoalCards INTEGER NOT NULL DEFAULT 10"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_review_states_dueAtMs ON review_states(dueAtMs)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN coins INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN lastDailyRewardDate TEXT"
                )
                db.execSQL(
                    "ALTER TABLE quest_progress ADD COLUMN coinReward INTEGER NOT NULL DEFAULT 15"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN equippedTitleId TEXT")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN activeMascotPose TEXT NOT NULL DEFAULT 'HAPPY'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `installed_source_packages` (
                        `moduleId` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `previousVersion` TEXT,
                        `activeDirPath` TEXT NOT NULL,
                        `previousDirPath` TEXT,
                        `checksumSha256` TEXT NOT NULL,
                        `packageSizeBytes` INTEGER NOT NULL,
                        `installedAtMs` INTEGER NOT NULL,
                        `isOptional` INTEGER NOT NULL,
                        `newAudioCount` INTEGER NOT NULL,
                        `updatedAudioCount` INTEGER NOT NULL,
                        `newAnimationCount` INTEGER NOT NULL,
                        `updatedAnimationCount` INTEGER NOT NULL,
                        `manifestJson` TEXT NOT NULL,
                        PRIMARY KEY(`moduleId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `content_update_history` (
                        `id` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `packageId` TEXT NOT NULL,
                        `fromVersion` TEXT NOT NULL,
                        `toVersion` TEXT NOT NULL,
                        `newAudioCount` INTEGER NOT NULL,
                        `updatedAudioCount` INTEGER NOT NULL,
                        `newAnimationCount` INTEGER NOT NULL,
                        `updatedAnimationCount` INTEGER NOT NULL,
                        `releaseNotes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_update_history_timestampMs` ON `content_update_history` (`timestampMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `installed_assets` (
                        `assetId` TEXT NOT NULL,
                        `moduleId` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `relativePath` TEXT NOT NULL,
                        `fileHash` TEXT NOT NULL,
                        `licenseId` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `isPresentOnDisk` INTEGER NOT NULL,
                        `isBundledFallback` INTEGER NOT NULL,
                        PRIMARY KEY(`assetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_installed_assets_moduleId` ON `installed_assets` (`moduleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_installed_assets_assetType` ON `installed_assets` (`assetType`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_ledger` (
                        `eventId` TEXT NOT NULL,
                        `eventType` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `sourceId` TEXT NOT NULL,
                        `xpDelta` INTEGER NOT NULL,
                        `coinDelta` INTEGER NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `validationStatus` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `bangkokDate` TEXT NOT NULL,
                        PRIMARY KEY(`eventId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_ledger_bangkokDate` ON `reward_ledger` (`bangkokDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_ledger_timestampMs` ON `reward_ledger` (`timestampMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `owned_cosmetics` (
                        `itemId` TEXT NOT NULL,
                        `acquiredAtMs` INTEGER NOT NULL,
                        `acquisitionSource` TEXT NOT NULL,
                        `purchasePriceCoins` INTEGER NOT NULL,
                        `transactionId` TEXT NOT NULL,
                        PRIMARY KEY(`itemId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `equipped_cosmetics` (
                        `slot` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `equippedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`slot`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `claimed_level_rewards` (
                        `level` INTEGER NOT NULL,
                        `claimedAtMs` INTEGER NOT NULL,
                        `coinDelta` INTEGER NOT NULL,
                        `cosmeticItemId` TEXT,
                        `titleId` TEXT,
                        PRIMARY KEY(`level`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `activity_reward_tracker` (
                        `trackerKey` TEXT NOT NULL,
                        `sourceId` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `completionCount` INTEGER NOT NULL,
                        `lastAwardedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`trackerKey`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `player_mission_history` (
                        `missionRecordId` TEXT NOT NULL,
                        `templateId` TEXT NOT NULL,
                        `cycleDate` TEXT NOT NULL,
                        `titleTh` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `difficulty` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `targetCount` INTEGER NOT NULL,
                        `completedCount` INTEGER NOT NULL,
                        `xpReward` INTEGER NOT NULL,
                        `coinReward` INTEGER NOT NULL,
                        `claimedAtMs` INTEGER,
                        PRIMARY KEY(`missionRecordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_player_mission_history_cycleDate` ON `player_mission_history` (`cycleDate`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_sound_progress` (
                        `lessonId` TEXT NOT NULL,
                        `moduleId` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `bestScorePercent` INTEGER NOT NULL,
                        `xpClaimed` INTEGER NOT NULL,
                        `lastStepIndex` INTEGER NOT NULL,
                        `attemptsCount` INTEGER NOT NULL,
                        `completedAtMs` INTEGER,
                        PRIMARY KEY(`lessonId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_user_sound_progress_moduleId` ON `user_sound_progress` (`moduleId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_sound_attempts` (
                        `attemptId` TEXT NOT NULL,
                        `exerciseId` TEXT NOT NULL,
                        `lessonId` TEXT NOT NULL,
                        `exerciseType` TEXT NOT NULL,
                        `isCorrect` INTEGER NOT NULL,
                        `selectedJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`attemptId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_user_sound_attempts_lessonId` ON `user_sound_attempts` (`lessonId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_user_sound_attempts_exerciseId` ON `user_sound_attempts` (`exerciseId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_sound_achievements` (
                        `achievementId` TEXT NOT NULL,
                        `unlockedAtMs` INTEGER NOT NULL,
                        `xpRewarded` INTEGER NOT NULL,
                        PRIMARY KEY(`achievementId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sound_content_version` (
                        `packageId` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `installedAtMs` INTEGER NOT NULL,
                        `checksumSha256` TEXT NOT NULL,
                        `assetCount` INTEGER NOT NULL,
                        PRIMARY KEY(`packageId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `installed_dataset` ADD COLUMN `releaseId` TEXT")
                db.execSQL("ALTER TABLE `installed_dataset` ADD COLUMN `contentRevision` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `installed_source_packages` ADD COLUMN `releaseSeq` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learning_journey_node_progress` (
                        `nodeId` TEXT NOT NULL,
                        `unitCefr` TEXT NOT NULL,
                        `nodeIndex` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `starsEarned` INTEGER NOT NULL DEFAULT 0,
                        `bestScorePercent` INTEGER NOT NULL DEFAULT 0,
                        `completionsCount` INTEGER NOT NULL DEFAULT 0,
                        `chestClaimed` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtMs` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`nodeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learning_journey_node_progress_unitCefr` ON `learning_journey_node_progress` (`unitCefr`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `monthly_badge_progress` (
                        `badgeId` TEXT NOT NULL,
                        `year` INTEGER NOT NULL,
                        `month` INTEGER NOT NULL,
                        `xpProgress` INTEGER NOT NULL DEFAULT 0,
                        `xpTarget` INTEGER NOT NULL DEFAULT 600,
                        `lessonsCompleted` INTEGER NOT NULL DEFAULT 0,
                        `lessonsTarget` INTEGER NOT NULL DEFAULT 12,
                        `isUnlocked` INTEGER NOT NULL DEFAULT 0,
                        `unlockedAtMs` INTEGER,
                        PRIMARY KEY(`badgeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_monthly_badge_progress_year` ON `monthly_badge_progress` (`year`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `learning_journey_node_progress` ADD COLUMN `courseTrackId` TEXT NOT NULL DEFAULT 'core_cefr'"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learning_journey_node_progress_courseTrackId` ON `learning_journey_node_progress` (`courseTrackId`)"
                )
            }
        }
    }
}
