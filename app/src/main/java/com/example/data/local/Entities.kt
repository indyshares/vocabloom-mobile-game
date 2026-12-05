package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "word_entries",
    indices = [
        Index(value = ["headwordId"]),
        Index(value = ["normalizedLemma"]),
        Index(value = ["partOfSpeech"])
    ]
)
data class LocalWordEntryEntity(
    @PrimaryKey val wordEntryId: String,
    val headwordId: String,
    val lemma: String,
    val normalizedLemma: String,
    val partOfSpeech: String,
    val variantLabel: String?,
    val ukIpa: String?,
    val usIpa: String?,
    val thaiPronunciation: String?,
    val syllableText: String?,
    val syllableCount: Int?,
    val primaryStressIndex: Int?,
    val secondaryStressIndex: Int?,
    val datasetRevision: Int,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "meanings",
    foreignKeys = [
        ForeignKey(
            entity = LocalWordEntryEntity::class,
            parentColumns = ["wordEntryId"],
            childColumns = ["wordEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["wordEntryId"])]
)
data class LocalMeaningEntity(
    @PrimaryKey val id: String,
    val wordEntryId: String,
    val languageCode: String,
    val definition: String,
    val senseOrder: Int,
    val usageLabel: String?
)

@Entity(
    tableName = "examples",
    foreignKeys = [
        ForeignKey(
            entity = LocalWordEntryEntity::class,
            parentColumns = ["wordEntryId"],
            childColumns = ["wordEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["wordEntryId"])]
)
data class LocalExampleEntity(
    @PrimaryKey val id: String,
    val wordEntryId: String,
    val sentence: String,
    val translation: String?,
    val highlightedTermsPipe: String, // pipe-separated highlighted terms
    val exampleOrder: Int,
    val sourceName: String?
)

@Entity(
    tableName = "pronunciations",
    foreignKeys = [
        ForeignKey(
            entity = LocalWordEntryEntity::class,
            parentColumns = ["wordEntryId"],
            childColumns = ["wordEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["wordEntryId"])]
)
data class LocalPronunciationEntity(
    @PrimaryKey val id: String,
    val wordEntryId: String,
    val accent: String,
    val remoteAudioPath: String,
    val localAudioPath: String?,
    val audioFormat: String,
    val durationMs: Int?,
    val speakerOrSource: String?,
    val isAvailable: Boolean = true
)

@Entity(
    tableName = "word_classifications",
    foreignKeys = [
        ForeignKey(
            entity = LocalWordEntryEntity::class,
            parentColumns = ["wordEntryId"],
            childColumns = ["wordEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["wordEntryId"]), Index(value = ["scheme", "value"])]
)
data class LocalClassificationEntity(
    @PrimaryKey val id: String,
    val wordEntryId: String,
    val scheme: String,
    val value: String,
    val verificationStatus: String,
    val sourceName: String?,
    val licenseName: String?,
    val notes: String?
)

data class WordEntryWithRelations(
    @Embedded val entry: LocalWordEntryEntity,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val meanings: List<LocalMeaningEntity>,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val examples: List<LocalExampleEntity>,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val pronunciations: List<LocalPronunciationEntity>,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val classifications: List<LocalClassificationEntity>,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val reviewState: ReviewStateEntity?,
    @Relation(parentColumn = "wordEntryId", entityColumn = "wordEntryId")
    val favorite: FavoriteEntity?
)

// --- Local-Only Player Progress Tables (Never synced to Supabase) ---

@Entity(
    tableName = "review_states",
    indices = [Index(value = ["dueAtMs"])]
)
data class ReviewStateEntity(
    @PrimaryKey val wordEntryId: String,
    val dueAtMs: Long,
    val intervalDays: Double,
    val easeFactor: Double,
    val repetitions: Int,
    val lapses: Int,
    val lastReviewedAtMs: Long?,
    val lastRating: String?,
    val updatedAtMs: Long
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val createdAtMs: Long,
    val totalXp: Int,
    val level: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val lastActiveDate: String?,
    val dailyGoalCards: Int,
    val coins: Int = 0,
    val lastDailyRewardDate: String? = null,
    val equippedTitleId: String? = null,
    val activeMascotPose: String = "HAPPY"
)

@Entity(
    tableName = "progress_events",
    indices = [Index(value = ["createdAtMs"])]
)
data class ProgressEventEntity(
    @PrimaryKey val id: String,
    val eventType: String,
    val xpDelta: Int,
    val wordEntryId: String?,
    val createdAtMs: Long
)

@Entity(tableName = "quest_progress", primaryKeys = ["questId", "cycleDate"])
data class QuestProgressEntity(
    val questId: String,
    val cycleDate: String,
    val title: String,
    val description: String,
    val targetCount: Int,
    val currentCount: Int,
    val xpReward: Int,
    val isClaimed: Boolean,
    val coinReward: Int = 15
)

@Entity(tableName = "unlocked_achievements")
data class UnlockedAchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtMs: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val wordEntryId: String,
    val createdAtMs: Long
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val createdAtMs: Long
)

@Entity(
    tableName = "collection_items",
    primaryKeys = ["collectionId", "wordEntryId"],
    indices = [Index(value = ["wordEntryId"])]
)
data class CollectionItemEntity(
    val collectionId: String,
    val wordEntryId: String,
    val addedAtMs: Long
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val activityDate: String,
    val studyDurationMs: Long,
    val entriesReviewed: Int,
    val quizCorrect: Int,
    val quizTotal: Int,
    val xpEarned: Int
)

@Entity(tableName = "installed_dataset")
data class InstalledDatasetEntity(
    @PrimaryKey val id: String = "active",
    val version: String,
    val schemaVersion: Int,
    val checksumSha256: String,
    val packageSizeBytes: Long,
    val installedAtMs: Long,
    val releaseNotesJoined: String,
    val entryCount: Int,
    val isBundledStarter: Boolean,
    val releaseId: String? = null,
    val contentRevision: Long = 0L
)

// --- Room v4: Source Game Delivery, Audio/Asset Registry & Economy/Cosmetics ---

@Entity(tableName = "installed_source_packages")
data class InstalledSourcePackageEntity(
    @PrimaryKey val moduleId: String,
    val version: String,
    val previousVersion: String?,
    val activeDirPath: String,
    val previousDirPath: String?,
    val checksumSha256: String,
    val packageSizeBytes: Long,
    val installedAtMs: Long,
    val isOptional: Boolean,
    val newAudioCount: Int,
    val updatedAudioCount: Int,
    val newAnimationCount: Int,
    val updatedAnimationCount: Int,
    val manifestJson: String,
    val releaseSeq: Long = 0L
)

@Entity(
    tableName = "content_update_history",
    indices = [Index(value = ["timestampMs"])]
)
data class ContentUpdateHistoryEntity(
    @PrimaryKey val id: String,
    val targetType: String, // "VOCABULARY" | "SOURCE_GAME"
    val packageId: String,
    val fromVersion: String,
    val toVersion: String,
    val newAudioCount: Int,
    val updatedAudioCount: Int,
    val newAnimationCount: Int,
    val updatedAnimationCount: Int,
    val releaseNotes: String,
    val status: String, // "INSTALLED" | "ROLLED_BACK" | "FAILED" | "REMOVED"
    val timestampMs: Long
)

@Entity(
    tableName = "installed_assets",
    indices = [Index(value = ["moduleId"]), Index(value = ["assetType"])]
)
data class InstalledAssetEntity(
    @PrimaryKey val assetId: String,
    val moduleId: String,
    val assetType: String,
    val category: String,
    val relativePath: String,
    val fileHash: String,
    val licenseId: String,
    val sizeBytes: Long,
    val isPresentOnDisk: Boolean,
    val isBundledFallback: Boolean
)

@Entity(
    tableName = "reward_ledger",
    indices = [Index(value = ["bangkokDate"]), Index(value = ["timestampMs"])]
)
data class RewardLedgerEntity(
    @PrimaryKey val eventId: String,
    val eventType: String,
    val activityType: String,
    val sourceId: String,
    val xpDelta: Int,
    val coinDelta: Int,
    val timestampMs: Long,
    val validationStatus: String,
    val reason: String,
    val syncStatus: String,
    val bangkokDate: String
)

@Entity(tableName = "owned_cosmetics")
data class OwnedCosmeticEntity(
    @PrimaryKey val itemId: String,
    val acquiredAtMs: Long,
    val acquisitionSource: String,
    val purchasePriceCoins: Int,
    val transactionId: String
)

@Entity(tableName = "equipped_cosmetics")
data class EquippedCosmeticEntity(
    @PrimaryKey val slot: String,
    val itemId: String,
    val equippedAtMs: Long
)

@Entity(tableName = "claimed_level_rewards")
data class ClaimedLevelRewardEntity(
    @PrimaryKey val level: Int,
    val claimedAtMs: Long,
    val coinDelta: Int,
    val cosmeticItemId: String?,
    val titleId: String?
)

@Entity(tableName = "activity_reward_tracker")
data class ActivityRewardTrackerEntity(
    @PrimaryKey val trackerKey: String, // "${bangkokDate}|${activityType}|${sourceId}"
    val sourceId: String,
    val activityType: String,
    val completionCount: Int,
    val lastAwardedAtMs: Long
)

@Entity(
    tableName = "player_mission_history",
    indices = [Index(value = ["cycleDate"])]
)
data class PlayerMissionHistoryEntity(
    @PrimaryKey val missionRecordId: String,
    val templateId: String,
    val cycleDate: String,
    val titleTh: String,
    val titleEn: String,
    val difficulty: String,
    val category: String,
    val targetCount: Int,
    val completedCount: Int,
    val xpReward: Int,
    val coinReward: Int,
    val claimedAtMs: Long?
)

// --- Room v6: Learning Journey Path Nodes & Monthly Challenge Badges ---

@Entity(
    tableName = "learning_journey_node_progress",
    indices = [
        Index(value = ["unitCefr"]),
        Index(value = ["courseTrackId"])
    ]
)
data class LearningJourneyNodeProgressEntity(
    @PrimaryKey val nodeId: String,
    val unitCefr: String,
    val nodeIndex: Int,
    val status: String, // LOCKED | AVAILABLE | COMPLETED | MASTERED
    val starsEarned: Int = 0,
    val bestScorePercent: Int = 0,
    val completionsCount: Int = 0,
    val chestClaimed: Boolean = false,
    val updatedAtMs: Long = 0L,
    val courseTrackId: String = "core_cefr"
)

@Entity(
    tableName = "monthly_badge_progress",
    indices = [Index(value = ["year"])]
)
data class MonthlyBadgeProgressEntity(
    @PrimaryKey val badgeId: String, // e.g. "2026-12"
    val year: Int,
    val month: Int,
    val xpProgress: Int = 0,
    val xpTarget: Int = 600,
    val lessonsCompleted: Int = 0,
    val lessonsTarget: Int = 12,
    val isUnlocked: Boolean = false,
    val unlockedAtMs: Long? = null
)
