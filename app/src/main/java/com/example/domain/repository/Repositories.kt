package com.example.domain.repository

import android.net.Uri
import com.example.domain.model.Accent
import com.example.domain.model.Achievement
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.BackupValidationResult
import com.example.domain.model.CollectionGroup
import com.example.domain.model.ContinueLearningState
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.DailyRewardStatus
import com.example.domain.model.DatasetManifest
import com.example.domain.model.InstalledDataset
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.PersonalStats
import com.example.domain.model.PlayerProfile
import com.example.domain.model.QuestProgress
import com.example.domain.model.RestoreResult
import com.example.domain.model.RestoreStrategy
import com.example.domain.model.ReviewRating
import com.example.domain.model.SessionFilter
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.MotionQuality
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateCheckState
import com.example.domain.model.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface VocabularyRepository {
    fun observeWordEntries(query: String? = null): Flow<List<WordEntry>>
    suspend fun getWordEntry(id: String): WordEntry?
    suspend fun getWordEntriesByIds(ids: List<String>): List<WordEntry>
    suspend fun getJourneyUnitCohortEntries(trackId: String, cefr: String, unitSize: Int = 10): List<WordEntry>
    suspend fun getLeechWordEntries(trackId: String, limit: Int = 10): List<WordEntry>
    suspend fun getUpcomingReviewEntries(trackId: String, nowMs: Long, limit: Int = 10): List<WordEntry>
    suspend fun getSessionWordEntries(filter: SessionFilter): List<WordEntry>
    suspend fun getAllActiveEntries(): List<WordEntry>
    suspend fun toggleFavorite(wordEntryId: String): Boolean
}

interface ReviewRepository {
    fun observeDueReviews(nowMs: Long): Flow<List<WordEntry>>
    fun observeDueCount(nowMs: Long): Flow<Int>
    suspend fun submitRating(wordEntryId: String, rating: ReviewRating, reviewedAtMs: Long)
}

interface GamificationRepository {
    fun observePlayerProfile(): Flow<PlayerProfile>
    fun observeDailyQuests(): Flow<List<QuestProgress>>
    fun observeAchievements(): Flow<List<Achievement>>
    fun observePersonalStats(): Flow<PersonalStats>
    fun observeDailyRewardStatus(): Flow<DailyRewardStatus>
    suspend fun ensureLocalProfile()
    suspend fun recordFlashcardPick(wordEntryId: String)
    suspend fun recordQuizAnswer(wordEntryId: String, isCorrect: Boolean)
    suspend fun recordQuizSessionComplete(correctCount: Int, totalCount: Int, durationMs: Long)
    suspend fun recordPronunciationPractice(wordEntryId: String)
    suspend fun recordSoundAcademyMilestone(
        eventId: String,
        eventType: com.example.domain.model.ProgressEventType,
        sourceId: String,
        xpDelta: Int,
        coinDelta: Int,
        reason: String
    ): Boolean
    suspend fun claimQuestReward(questId: String): Pair<Int, Int> // (xp, coins)
    suspend fun claimDailyReward(): Pair<Int, Int> // (xp, coins)
    suspend fun recordJourneyNodeCompletion(nodeId: String, scorePercent: Int = 100): Pair<Int, Int> // (xp, coins)
    suspend fun claimJourneyChest(nodeId: String): Pair<Int, Int> // (xp, coins)
}

interface CollectionRepository {
    fun observeCollections(): Flow<List<CollectionGroup>>
    suspend fun createCollection(name: String, emoji: String, description: String): String
    suspend fun deleteCollection(collectionId: String)
    suspend fun addWordToCollection(collectionId: String, wordEntryId: String)
    suspend fun removeWordFromCollection(collectionId: String, wordEntryId: String)
}

interface DatasetRepository {
    val updateState: StateFlow<UpdateCheckState>
    val hasUpdateAvailable: StateFlow<Boolean>
    fun observeInstalledDataset(): Flow<InstalledDataset?>
    suspend fun ensureStarterDatasetInstalled()
    suspend fun checkForUpdatesOnLaunchIfNeeded(isNetworkAvailable: Boolean)
    suspend fun checkForUpdates(): UpdateCheckState
    suspend fun downloadAndInstallUpdate(manifest: DatasetManifest)
    suspend fun syncFromLiveTables()
    suspend fun getStorageUsageBytes(): Pair<Long, Long> // (databaseBytes, cachedMediaBytes)
    suspend fun clearDownloadedMediaCache(): Long
}

interface BackupRepository {
    suspend fun exportBackup(destination: Uri): Result<String>
    suspend fun validateBackup(source: Uri): BackupValidationResult
    suspend fun restoreBackup(source: Uri, strategy: RestoreStrategy): RestoreResult
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    val continueLearning: Flow<ContinueLearningState>
    val modeSessionSnapshots: Flow<Map<String, ModeSessionSnapshot>>
    val savedCustomPlayConfig: Flow<Pair<CustomPlayMode, SessionFilter>>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setPreferredAccent(accent: Accent)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setAutoPlayPronunciation(enabled: Boolean)
    suspend fun setSpeechRate(rate: Float)
    suspend fun setAutoCheckUpdates(enabled: Boolean)
    suspend fun setAutoDownloadUpdates(enabled: Boolean)
    suspend fun setWifiOnlyDownloads(enabled: Boolean)
    suspend fun setAllowMobileDataUpdates(enabled: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setDailyGoalCards(goal: Int)
    suspend fun setDeviceStoragePermission(granted: Boolean, treeUri: String? = null)
    suspend fun setMuteAllAudio(muted: Boolean)
    suspend fun setBgmEnabled(enabled: Boolean)
    suspend fun setUiSfxEnabled(enabled: Boolean)
    suspend fun setGameplaySfxEnabled(enabled: Boolean)
    suspend fun setMascotAudioEnabled(enabled: Boolean)
    suspend fun setAmbientAudioEnabled(enabled: Boolean)
    suspend fun setMasterVolume(volume: Float)
    suspend fun setBgmVolume(volume: Float)
    suspend fun setUiSfxVolume(volume: Float)
    suspend fun setGameplaySfxVolume(volume: Float)
    suspend fun setMascotAudioVolume(volume: Float)
    suspend fun setAmbientVolume(volume: Float)
    suspend fun setActiveAmbientSound(sound: AmbientSoundId)
    suspend fun setActiveSoundPackId(packId: String)
    suspend fun setMotionQuality(quality: MotionQuality)
    suspend fun setGraphicsProfileMode(mode: GraphicsProfileMode)
    suspend fun setLastUpdateCheckMs(timestampMs: Long)
    suspend fun setActiveCourseTrackId(trackId: String)
    suspend fun setSrsTargetRetention(retention: Float)
    suspend fun recordContinueLearning(modeRoute: String, wordbookId: String?, lastWordLemma: String?)
    suspend fun saveModeSessionSnapshot(snapshot: ModeSessionSnapshot)
    suspend fun getModeSessionSnapshotOnce(trackId: String, modeId: String): ModeSessionSnapshot?
    suspend fun clearModeSessionSnapshots()
    suspend fun saveCustomPlayConfig(mode: CustomPlayMode, filter: SessionFilter)
}
