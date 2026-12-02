package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "user_sound_progress",
    indices = [Index(value = ["moduleId"])]
)
data class UserSoundProgressEntity(
    @PrimaryKey val lessonId: String,
    val moduleId: String,
    val isCompleted: Boolean,
    val bestScorePercent: Int,
    val xpClaimed: Int,
    val lastStepIndex: Int,
    val attemptsCount: Int,
    val completedAtMs: Long?
)

@Entity(
    tableName = "user_sound_attempts",
    indices = [
        Index(value = ["lessonId"]),
        Index(value = ["exerciseId"])
    ]
)
data class UserSoundAttemptEntity(
    @PrimaryKey val attemptId: String,
    val exerciseId: String,
    val lessonId: String,
    val exerciseType: String,
    val isCorrect: Boolean,
    val selectedJson: String,
    val createdAtMs: Long
)

@Entity(tableName = "user_sound_achievements")
data class UserSoundAchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtMs: Long,
    val xpRewarded: Int
)

@Entity(tableName = "sound_content_version")
data class SoundContentVersionEntity(
    @PrimaryKey val packageId: String,
    val version: String,
    val installedAtMs: Long,
    val checksumSha256: String,
    val assetCount: Int
)

@Dao
interface SoundAcademyDao {
    @Query("SELECT * FROM user_sound_progress ORDER BY lessonId ASC")
    fun observeAllLessonProgress(): Flow<List<UserSoundProgressEntity>>

    @Query("SELECT * FROM user_sound_progress ORDER BY lessonId ASC")
    suspend fun getAllLessonProgressOnce(): List<UserSoundProgressEntity>

    @Query("SELECT * FROM user_sound_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getLessonProgressOnce(lessonId: String): UserSoundProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: UserSoundProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: UserSoundAttemptEntity)

    @Query("SELECT * FROM user_sound_attempts WHERE lessonId = :lessonId ORDER BY createdAtMs DESC")
    suspend fun getAttemptsForLessonOnce(lessonId: String): List<UserSoundAttemptEntity>

    @Query("SELECT COUNT(DISTINCT exerciseId) FROM user_sound_attempts WHERE isCorrect = 1")
    suspend fun countPassedDistinctExercisesOnce(): Int

    @Query("SELECT * FROM user_sound_achievements")
    fun observeSoundAchievements(): Flow<List<UserSoundAchievementEntity>>

    @Query("SELECT * FROM user_sound_achievements")
    suspend fun getSoundAchievementsOnce(): List<UserSoundAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockSoundAchievements(items: List<UserSoundAchievementEntity>)

    @Query("SELECT * FROM sound_content_version ORDER BY packageId ASC")
    fun observeContentVersions(): Flow<List<SoundContentVersionEntity>>

    @Query("SELECT * FROM sound_content_version WHERE packageId = :packageId LIMIT 1")
    suspend fun getContentVersionOnce(packageId: String): SoundContentVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentVersion(version: SoundContentVersionEntity)
}
