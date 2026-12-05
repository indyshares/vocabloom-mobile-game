package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyDao {
    @Transaction
    @Query("SELECT * FROM word_entries WHERE isArchived = 0 ORDER BY normalizedLemma ASC, partOfSpeech ASC")
    fun observeAllActiveWordEntries(): Flow<List<WordEntryWithRelations>>

    @Transaction
    @Query(
        "SELECT * FROM word_entries WHERE isArchived = 0 AND " +
            "(normalizedLemma LIKE '%' || :query || '%' OR lemma LIKE '%' || :query || '%') " +
            "ORDER BY normalizedLemma ASC, partOfSpeech ASC"
    )
    fun searchActiveWordEntries(query: String): Flow<List<WordEntryWithRelations>>

    @Transaction
    @Query("SELECT * FROM word_entries WHERE isArchived = 0 ORDER BY normalizedLemma ASC, partOfSpeech ASC")
    suspend fun getAllActiveWordEntriesOnce(): List<WordEntryWithRelations>

    @Transaction
    @Query("SELECT * FROM word_entries WHERE wordEntryId = :wordEntryId LIMIT 1")
    suspend fun getWordEntryById(wordEntryId: String): WordEntryWithRelations?

    @Query("SELECT wordEntryId FROM word_entries WHERE isArchived = 0")
    suspend fun getAllActiveWordEntryIds(): List<String>

    @Query("SELECT COUNT(*) FROM word_entries WHERE isArchived = 0")
    suspend fun getActiveEntryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordEntries(entries: List<LocalWordEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeanings(meanings: List<LocalMeaningEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamples(examples: List<LocalExampleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPronunciations(pronunciations: List<LocalPronunciationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassifications(classifications: List<LocalClassificationEntity>)

    @Query("DELETE FROM meanings WHERE wordEntryId IN (:wordEntryIds)")
    suspend fun deleteMeaningsForEntries(wordEntryIds: List<String>)

    @Query("DELETE FROM examples WHERE wordEntryId IN (:wordEntryIds)")
    suspend fun deleteExamplesForEntries(wordEntryIds: List<String>)

    @Query("DELETE FROM pronunciations WHERE wordEntryId IN (:wordEntryIds)")
    suspend fun deletePronunciationsForEntries(wordEntryIds: List<String>)

    @Query("DELETE FROM word_classifications WHERE wordEntryId IN (:wordEntryIds)")
    suspend fun deleteClassificationsForEntries(wordEntryIds: List<String>)

    @Query("UPDATE word_entries SET isArchived = 1 WHERE wordEntryId NOT IN (:activeIds)")
    suspend fun archiveEntriesNotIn(activeIds: List<String>)

    /**
     * Transactional staging activation:
     * Updates/inserts vocabulary content while preserving ReviewStateEntity, FavoriteEntity,
     * CollectionItemEntity, and archiving removed words instead of deleting player history.
     */
    @Transaction
    suspend fun activateDatasetPackage(
        entries: List<LocalWordEntryEntity>,
        meanings: List<LocalMeaningEntity>,
        examples: List<LocalExampleEntity>,
        pronunciations: List<LocalPronunciationEntity>,
        classifications: List<LocalClassificationEntity>,
        installedDataset: InstalledDatasetEntity,
        datasetDao: DatasetDao
    ) {
        val incomingIds = entries.map { it.wordEntryId }
        if (incomingIds.isNotEmpty()) {
            // Chunk to stay comfortably below SQLite bind parameter limit
            incomingIds.chunked(200).forEach { chunk ->
                deleteMeaningsForEntries(chunk)
                deleteExamplesForEntries(chunk)
                deletePronunciationsForEntries(chunk)
                deleteClassificationsForEntries(chunk)
            }
            upsertWordEntries(entries)
            upsertMeanings(meanings)
            upsertExamples(examples)
            upsertPronunciations(pronunciations)
            upsertClassifications(classifications)
            archiveEntriesNotIn(incomingIds)
        }
        datasetDao.upsertInstalledDataset(installedDataset)
    }
}

@Dao
interface ReviewDao {
    @Transaction
    @Query(
        "SELECT we.* FROM word_entries we " +
            "INNER JOIN review_states rs ON we.wordEntryId = rs.wordEntryId " +
            "WHERE we.isArchived = 0 AND rs.dueAtMs <= :nowMs " +
            "ORDER BY rs.dueAtMs ASC"
    )
    fun observeDueWordEntries(nowMs: Long): Flow<List<WordEntryWithRelations>>

    @Query(
        "SELECT COUNT(*) FROM review_states rs " +
            "INNER JOIN word_entries we ON we.wordEntryId = rs.wordEntryId " +
            "WHERE we.isArchived = 0 AND rs.dueAtMs <= :nowMs"
    )
    fun observeDueCount(nowMs: Long): Flow<Int>

    @Query("SELECT * FROM review_states WHERE wordEntryId = :wordEntryId LIMIT 1")
    suspend fun getReviewState(wordEntryId: String): ReviewStateEntity?

    @Query("SELECT * FROM review_states")
    suspend fun getAllReviewStates(): List<ReviewStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewState(state: ReviewStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewStates(states: List<ReviewStateEntity>)

    @Query("DELETE FROM review_states")
    suspend fun clearAllReviewStates()
}

@Dao
interface PlayerProgressDao {
    @Query("SELECT * FROM player_profile WHERE id = 'local_player' LIMIT 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 'local_player' LIMIT 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressEvent(event: ProgressEventEntity)

    @Query("SELECT * FROM progress_events ORDER BY createdAtMs DESC LIMIT 40")
    fun observeRecentProgressEvents(): Flow<List<ProgressEventEntity>>

    @Query("SELECT * FROM progress_events")
    suspend fun getAllProgressEventsOnce(): List<ProgressEventEntity>

    @Query("SELECT COUNT(*) FROM progress_events WHERE eventType = 'FLASHCARD_PICK_LEARN'")
    suspend fun countFlashcardPickEvents(): Int

    @Query("SELECT * FROM quest_progress WHERE cycleDate = :cycleDate ORDER BY questId ASC")
    fun observeQuestsForDate(cycleDate: String): Flow<List<QuestProgressEntity>>

    @Query("SELECT * FROM quest_progress WHERE cycleDate = :cycleDate")
    suspend fun getQuestsForDateOnce(cycleDate: String): List<QuestProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuests(quests: List<QuestProgressEntity>)

    @Query("SELECT * FROM quest_progress")
    suspend fun getAllQuestsOnce(): List<QuestProgressEntity>

    @Query("DELETE FROM quest_progress")
    suspend fun clearAllQuests()

    @Query("SELECT * FROM unlocked_achievements")
    fun observeUnlockedAchievements(): Flow<List<UnlockedAchievementEntity>>

    @Query("SELECT * FROM unlocked_achievements")
    suspend fun getUnlockedAchievementsOnce(): List<UnlockedAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAchievements(achievements: List<UnlockedAchievementEntity>)

    @Query("DELETE FROM unlocked_achievements")
    suspend fun clearAllAchievements()

    @Query("SELECT * FROM daily_activity ORDER BY activityDate DESC LIMIT 60")
    fun observeRecentDailyActivity(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE activityDate = :date LIMIT 1")
    suspend fun getDailyActivityOnce(date: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activity")
    suspend fun getAllDailyActivityOnce(): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivities(activities: List<DailyActivityEntity>)

    @Query("DELETE FROM daily_activity")
    suspend fun clearAllDailyActivity()

    // --- Journey Path Nodes ---
    @Query("SELECT * FROM learning_journey_node_progress ORDER BY unitCefr ASC, nodeIndex ASC")
    fun observeJourneyNodeProgress(): Flow<List<LearningJourneyNodeProgressEntity>>

    @Query("SELECT * FROM learning_journey_node_progress WHERE courseTrackId = :courseTrackId ORDER BY unitCefr ASC, nodeIndex ASC")
    fun observeJourneyNodeProgressForTrack(courseTrackId: String): Flow<List<LearningJourneyNodeProgressEntity>>

    @Query("SELECT * FROM learning_journey_node_progress ORDER BY unitCefr ASC, nodeIndex ASC")
    suspend fun getJourneyNodeProgressOnce(): List<LearningJourneyNodeProgressEntity>

    @Query("SELECT * FROM learning_journey_node_progress WHERE courseTrackId = :courseTrackId ORDER BY unitCefr ASC, nodeIndex ASC")
    suspend fun getJourneyNodeProgressForTrackOnce(courseTrackId: String): List<LearningJourneyNodeProgressEntity>

    @Query("SELECT * FROM learning_journey_node_progress WHERE nodeId = :nodeId LIMIT 1")
    suspend fun getJourneyNodeOnce(nodeId: String): LearningJourneyNodeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJourneyNodeProgress(node: LearningJourneyNodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJourneyNodes(nodes: List<LearningJourneyNodeProgressEntity>)

    @Query("DELETE FROM learning_journey_node_progress")
    suspend fun clearAllJourneyNodes()

    // --- Monthly Badges ---
    @Query("SELECT * FROM monthly_badge_progress WHERE year = :year ORDER BY month ASC")
    fun observeMonthlyBadges(year: Int): Flow<List<MonthlyBadgeProgressEntity>>

    @Query("SELECT * FROM monthly_badge_progress WHERE badgeId = :badgeId LIMIT 1")
    suspend fun getMonthlyBadgeOnce(badgeId: String): MonthlyBadgeProgressEntity?

    @Query("SELECT * FROM monthly_badge_progress ORDER BY year ASC, month ASC")
    suspend fun getMonthlyBadgesOnce(): List<MonthlyBadgeProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyBadge(badge: MonthlyBadgeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyBadges(badges: List<MonthlyBadgeProgressEntity>)

    @Query("DELETE FROM monthly_badge_progress")
    suspend fun clearAllMonthlyBadges()
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM favorites")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getFavoritesOnce(): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE wordEntryId = :wordEntryId)")
    suspend fun isFavorite(wordEntryId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE wordEntryId = :wordEntryId")
    suspend fun deleteFavorite(wordEntryId: String)

    @Query("DELETE FROM favorites")
    suspend fun clearAllFavorites()

    @Query("SELECT * FROM collections ORDER BY createdAtMs DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections")
    suspend fun getCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collection_items")
    fun observeAllCollectionItems(): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items")
    suspend fun getAllCollectionItemsOnce(): List<CollectionItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(collection: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollections(collections: List<CollectionEntity>)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: String)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId")
    suspend fun deleteItemsForCollection(collectionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionItem(item: CollectionItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionItems(items: List<CollectionItemEntity>)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND wordEntryId = :wordEntryId")
    suspend fun removeCollectionItem(collectionId: String, wordEntryId: String)

    @Query("DELETE FROM collection_items")
    suspend fun clearAllCollectionItems()

    @Query("DELETE FROM collections")
    suspend fun clearAllCollections()
}

@Dao
interface DatasetDao {
    @Query("SELECT * FROM installed_dataset WHERE id = 'active' LIMIT 1")
    fun observeInstalledDataset(): Flow<InstalledDatasetEntity?>

    @Query("SELECT * FROM installed_dataset WHERE id = 'active' LIMIT 1")
    suspend fun getInstalledDatasetOnce(): InstalledDatasetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstalledDataset(dataset: InstalledDatasetEntity)
}
