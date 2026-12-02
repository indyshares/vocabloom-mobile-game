package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.SoundAcademyDao
import com.example.data.local.SoundContentVersionEntity
import com.example.data.local.UserSoundAchievementEntity
import com.example.data.local.UserSoundAttemptEntity
import com.example.data.local.UserSoundProgressEntity
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.model.ProgressEventType
import com.example.domain.model.SoundCourse
import com.example.domain.model.SoundExercise
import com.example.domain.model.SoundLesson
import com.example.domain.model.SoundModule
import com.example.domain.model.UserSoundLessonProgress
import com.example.domain.repository.GamificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

data class LessonCompletionOutcome(
    val lessonXpAwarded: Int,
    val lessonCoinsAwarded: Int,
    val moduleBonusXpAwarded: Int,
    val moduleBonusCoinsAwarded: Int,
    val masteryBonusXpAwarded: Int,
    val masteryBonusCoinsAwarded: Int,
    val moduleJustCompleted: Boolean
)

class SoundAcademyRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val soundAcademyDao: SoundAcademyDao,
    private val gamificationRepository: GamificationRepository
) {
    @Volatile
    private var cachedCourse: SoundCourse? = null

    suspend fun getCourse(): SoundCourse = withContext(Dispatchers.IO) {
        cachedCourse?.let { return@withContext it }
        val loaded = SoundAcademyCurriculumLoader.loadCourse(context)
        cachedCourse = loaded
        loaded
    }

    fun invalidateCourseCache() {
        cachedCourse = null
    }

    fun observeLessonProgress(): Flow<Map<String, UserSoundLessonProgress>> =
        soundAcademyDao.observeAllLessonProgress().map { rows ->
            rows.associate { e ->
                e.lessonId to UserSoundLessonProgress(
                    lessonId = e.lessonId,
                    moduleId = e.moduleId,
                    isCompleted = e.isCompleted,
                    bestScorePercent = e.bestScorePercent,
                    xpClaimed = e.xpClaimed,
                    lastStepIndex = e.lastStepIndex,
                    attemptsCount = e.attemptsCount,
                    completedAtMs = e.completedAtMs
                )
            }
        }

    fun observeContentVersions(): Flow<List<SoundContentVersionEntity>> =
        soundAcademyDao.observeContentVersions()

    suspend fun saveLastStep(lessonId: String, moduleId: String, stepIndex: Int) {
        val existing = soundAcademyDao.getLessonProgressOnce(lessonId)
        soundAcademyDao.upsertLessonProgress(
            UserSoundProgressEntity(
                lessonId = lessonId,
                moduleId = moduleId,
                isCompleted = existing?.isCompleted ?: false,
                bestScorePercent = existing?.bestScorePercent ?: 0,
                xpClaimed = existing?.xpClaimed ?: 0,
                lastStepIndex = stepIndex,
                attemptsCount = existing?.attemptsCount ?: 0,
                completedAtMs = existing?.completedAtMs
            )
        )
    }

    suspend fun recordExerciseAttempt(
        exercise: SoundExercise,
        isCorrect: Boolean,
        selectedIds: List<String>
    ): Boolean {
        val now = System.currentTimeMillis()
        val selectedJson = JSONArray().apply {
            selectedIds.forEach { put(it) }
        }.toString()

        soundAcademyDao.insertAttempt(
            UserSoundAttemptEntity(
                attemptId = "sa_att_${UUID.randomUUID()}",
                exerciseId = exercise.exerciseId,
                lessonId = exercise.lessonId,
                exerciseType = exercise.type.name,
                isCorrect = isCorrect,
                selectedJson = selectedJson,
                createdAtMs = now
            )
        )

        if (!isCorrect) return false

        return gamificationRepository.recordSoundAcademyMilestone(
            eventId = "sa_ex_${exercise.exerciseId}",
            eventType = ProgressEventType.SOUND_ACADEMY_EXERCISE,
            sourceId = exercise.exerciseId,
            xpDelta = RewardConfig.XP_SOUND_EXERCISE_PASS,
            coinDelta = RewardConfig.COIN_SOUND_EXERCISE_PASS,
            reason = "Sound Academy: ผ่านแบบฝึกหัด ${exercise.exerciseId}"
        )
    }

    suspend fun completeLesson(
        module: SoundModule,
        lesson: SoundLesson,
        scorePercent: Int,
        lastStepIndex: Int
    ): LessonCompletionOutcome {
        val now = System.currentTimeMillis()
        var moduleCompleteNow = false
        val lessonXp = lesson.xpReward.takeIf { it > 0 } ?: RewardConfig.XP_SOUND_LESSON_COMPLETE

        db.withTransaction {
            val existing = soundAcademyDao.getLessonProgressOnce(lesson.lessonId)
            val newXpClaimed = if (existing?.isCompleted == true) existing.xpClaimed else lessonXp
            soundAcademyDao.upsertLessonProgress(
                UserSoundProgressEntity(
                    lessonId = lesson.lessonId,
                    moduleId = module.moduleId,
                    isCompleted = true,
                    bestScorePercent = maxOf(existing?.bestScorePercent ?: 0, scorePercent.coerceIn(0, 100)),
                    xpClaimed = newXpClaimed,
                    lastStepIndex = lastStepIndex,
                    attemptsCount = (existing?.attemptsCount ?: 0) + 1,
                    completedAtMs = existing?.completedAtMs ?: now
                )
            )
            val completedIdsInModule = soundAcademyDao.getAllLessonProgressOnce()
                .filter { it.moduleId == module.moduleId && it.isCompleted }
                .map { it.lessonId }
                .toSet()
            moduleCompleteNow = module.lessons.isNotEmpty() &&
                module.lessons.all { it.lessonId in completedIdsInModule }
        }

        val lessonAwarded = gamificationRepository.recordSoundAcademyMilestone(
            eventId = "sa_lesson_${lesson.lessonId}",
            eventType = ProgressEventType.SOUND_ACADEMY_LESSON,
            sourceId = lesson.lessonId,
            xpDelta = lessonXp,
            coinDelta = RewardConfig.COIN_SOUND_LESSON_COMPLETE,
            reason = "Sound Academy: จบบทเรียน ${lesson.titleEn}"
        )

        var modAwarded = false
        val modXp = module.completionXpBonus.takeIf { it > 0 } ?: RewardConfig.XP_SOUND_MODULE_COMPLETE
        if (moduleCompleteNow) {
            modAwarded = gamificationRepository.recordSoundAcademyMilestone(
                eventId = "sa_module_${module.moduleId}",
                eventType = ProgressEventType.SOUND_ACADEMY_MODULE,
                sourceId = module.moduleId,
                xpDelta = modXp,
                coinDelta = RewardConfig.COIN_SOUND_MODULE_COMPLETE,
                reason = "Sound Academy: จบโมดูล ${module.titleEn}"
            )
        }

        var masteryAwarded = false
        if (moduleCompleteNow && module.moduleId == "sa_mod_10_mastery" && scorePercent >= 70) {
            masteryAwarded = gamificationRepository.recordSoundAcademyMilestone(
                eventId = "sa_mastery_${module.moduleId}",
                eventType = ProgressEventType.SOUND_ACADEMY_MASTERY,
                sourceId = module.moduleId,
                xpDelta = RewardConfig.XP_SOUND_FINAL_ASSESSMENT,
                coinDelta = RewardConfig.COIN_SOUND_FINAL_ASSESSMENT,
                reason = "Sound Academy: ผ่านแบบทดสอบวัดระดับเชี่ยวชาญ"
            )
        }

        syncSoundAchievementsMirror(now)

        return LessonCompletionOutcome(
            lessonXpAwarded = if (lessonAwarded) lessonXp else 0,
            lessonCoinsAwarded = if (lessonAwarded) RewardConfig.COIN_SOUND_LESSON_COMPLETE else 0,
            moduleBonusXpAwarded = if (modAwarded) modXp else 0,
            moduleBonusCoinsAwarded = if (modAwarded) RewardConfig.COIN_SOUND_MODULE_COMPLETE else 0,
            masteryBonusXpAwarded = if (masteryAwarded) RewardConfig.XP_SOUND_FINAL_ASSESSMENT else 0,
            masteryBonusCoinsAwarded = if (masteryAwarded) RewardConfig.COIN_SOUND_FINAL_ASSESSMENT else 0,
            moduleJustCompleted = modAwarded
        )
    }

    private suspend fun syncSoundAchievementsMirror(nowMs: Long) {
        val unlockedMain = db.playerProgressDao().getUnlockedAchievementsOnce()
            .filter { it.achievementId.startsWith("sa_") }
        if (unlockedMain.isNotEmpty()) {
            soundAcademyDao.unlockSoundAchievements(
                unlockedMain.map {
                    UserSoundAchievementEntity(
                        achievementId = it.achievementId,
                        unlockedAtMs = it.unlockedAtMs,
                        xpRewarded = 0
                    )
                }
            )
        }
        if (soundAcademyDao.getContentVersionOnce("sound_academy_core") == null) {
            soundAcademyDao.upsertContentVersion(
                SoundContentVersionEntity(
                    packageId = "sound_academy_core",
                    version = "2.2.0",
                    installedAtMs = nowMs,
                    checksumSha256 = "bundled-sound-academy-v2.2.0",
                    assetCount = 12
                )
            )
        }
    }
}
