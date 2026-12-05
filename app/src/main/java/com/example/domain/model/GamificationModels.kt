package com.example.domain.model

data class PlayerProfile(
    val id: String,
    val displayName: String,
    val createdAtMs: Long,
    val totalXp: Int,
    val level: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val lastActiveDate: String?, // ISO-8601 yyyy-MM-dd in local time
    val dailyGoalCards: Int,
    val coins: Int = 0,
    val lastDailyRewardDate: String? = null,
    val equippedTitleId: String? = null,
    val activeMascotPose: String = "HAPPY"
)

enum class MascotMood {
    HAPPY,
    CELEBRATING,
    SLEEPY
}

data class ContinueLearningState(
    val modeRoute: String = "flashcards",
    val wordbookId: String? = null,
    val lastWordLemma: String? = null,
    val lastTimestampMs: Long = 0L
)

data class ModeSessionSnapshot(
    val modeId: String,
    val courseTrackId: String,
    val wordEntryIds: List<String>,
    val previewWords: List<String> = emptyList(),
    val lastScorePercent: Int? = null,
    val customModeName: String? = null,
    val updatedAtMs: Long = 0L
)

data class DailyRewardStatus(
    val todayDate: String,
    val isClaimedToday: Boolean,
    val currentDayCycle: Int,
    val xpReward: Int,
    val coinReward: Int
)

data class LearningJourneyRealm(
    val cefrLevel: String,
    val nameEn: String,
    val nameTh: String,
    val totalWords: Int,
    val learnedWords: Int,
    val quizAccuracyPercent: Int,
    val isUnlocked: Boolean,
    val isMastered: Boolean
) {
    val progressFraction: Float
        get() = if (totalWords > 0) (learnedWords.toFloat() / totalWords.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class JourneyNodeType {
    VOCAB_INTRO,
    FLASHCARDS,
    QUIZ,
    PRONUNCIATION,
    SRS_REVIEW,
    BOSS_CHALLENGE,
    TREASURE_CHEST
}

enum class JourneyNodeStatus {
    LOCKED,
    AVAILABLE,
    COMPLETED,
    MASTERED
}

data class JourneyPathNode(
    val nodeId: String,
    val unitCefr: String,
    val nodeIndex: Int,
    val titleEn: String,
    val titleTh: String,
    val subtitleEn: String,
    val subtitleTh: String,
    val type: JourneyNodeType,
    val status: JourneyNodeStatus,
    val starsEarned: Int = 0,
    val bestScorePercent: Int = 0,
    val completionsCount: Int = 0,
    val chestClaimed: Boolean = false,
    val chestCoinReward: Int = 40,
    val chestXpReward: Int = 35,
    val targetRoute: String = "flashcards"
)

data class JourneyUnitSection(
    val cefrLevel: String,
    val sectionNumber: Int,
    val unitNumber: Int,
    val titleEn: String,
    val titleTh: String,
    val subtitleEn: String,
    val subtitleTh: String,
    val guidebookSummaryTh: String,
    val guidebookSummaryEn: String,
    val keyWordHints: List<String>,
    val accentColorHex: Long,
    val nodes: List<JourneyPathNode>,
    val totalWords: Int,
    val learnedWords: Int,
    val starsEarned: Int,
    val starsTotal: Int,
    val isUnlocked: Boolean,
    val courseTrackId: String = VocabCourseCatalog.DEFAULT_TRACK_ID
)

data class CourseTrackSummary(
    val track: VocabCourseTrack,
    val totalWords: Int,
    val learnedWords: Int,
    val completedNodes: Int,
    val totalNodes: Int,
    val starsEarned: Int,
    val starsTotal: Int
)

data class MonthlyBadge(
    val badgeId: String,
    val year: Int,
    val month: Int,
    val titleEn: String,
    val titleTh: String,
    val themeColorHex: Long,
    val xpProgress: Int,
    val xpTarget: Int,
    val lessonsCompleted: Int,
    val lessonsTarget: Int,
    val isUnlocked: Boolean,
    val unlockedAtMs: Long? = null
) {
    val progressFraction: Float
        get() {
            val xpFrac = if (xpTarget > 0) xpProgress.toFloat() / xpTarget.toFloat() else 0f
            val lessonFrac = if (lessonsTarget > 0) lessonsCompleted.toFloat() / lessonsTarget.toFloat() else 0f
            return maxOf(xpFrac, lessonFrac).coerceIn(0f, 1f)
        }
}

data class LevelInfo(
    val level: Int,
    val title: String,
    val currentLevelXp: Int,
    val nextLevelRequiredXp: Int,
    val progressFraction: Float
)

enum class ProgressEventType(val baseXp: Int) {
    FLASHCARD_PICK_LEARN(10),
    SRS_REVIEW(15),
    QUIZ_CORRECT(12),
    QUIZ_COMPLETE(25),
    PRONUNCIATION_PRACTICE(12),
    QUEST_CLAIM(40),
    DAILY_REWARD(25),
    SOUND_ACADEMY_EXERCISE(10),
    SOUND_ACADEMY_LESSON(20),
    SOUND_ACADEMY_MODULE(50),
    SOUND_ACADEMY_MASTERY(100)
}

data class ProgressEvent(
    val id: String,
    val eventType: ProgressEventType,
    val xpDelta: Int,
    val wordEntryId: String?,
    val createdAtMs: Long
)

enum class QuestDifficulty(val labelEn: String, val labelTh: String) {
    EASY("Easy", "ง่าย"),
    MEDIUM("Medium", "กลาง"),
    HARD("Hard", "ท้าทาย")
}

data class QuestProgress(
    val questId: String,
    val cycleDate: String,
    val title: String,
    val description: String,
    val targetCount: Int,
    val currentCount: Int,
    val xpReward: Int,
    val coinReward: Int = 15,
    val difficulty: QuestDifficulty = QuestDifficulty.MEDIUM,
    val isClaimed: Boolean
) {
    val isCompleted: Boolean get() = currentCount >= targetCount
    val canClaim: Boolean get() = isCompleted && !isClaimed
}

enum class AchievementCategory(val labelEn: String, val labelTh: String) {
    VOCABULARY("Vocabulary", "คลังคำศัพท์"),
    QUIZ("Quiz", "ควิซทดสอบ"),
    STREAK("Streak", "ความต่อเนื่อง"),
    PRONUNCIATION("Speaking", "ฝึกออกเสียง"),
    SRS("SRS Memory", "ทบทวนจำระยะยาว"),
    WORDBOOKS("Wordbooks", "สมุดคำศัพท์"),
    CEFR("CEFR Realms", "ระดับ CEFR"),
    GRAMMAR("Part of Speech", "ชนิดของคำ"),
    COLLECTION("Collection", "สะสมคำโปรด"),
    LEVEL_COINS("Level & Coins", "เลเวลและเหรียญ"),
    SOUND_ACADEMY("Sound Academy", "Sound Academy สัทศาสตร์")
}

enum class AchievementTier(val level: Int, val labelEn: String, val labelTh: String) {
    BRONZE(1, "Bronze", "ทองแดง"),
    SILVER(2, "Silver", "เงิน"),
    GOLD(3, "Gold", "ทอง"),
    EMERALD(4, "Emerald", "มรกต"),
    SAPPHIRE(5, "Sapphire", "ไพลิน"),
    MYTHIC(6, "Mythic", "ตำนาน")
}

enum class EmblemShape {
    SHIELD,
    HEXAGON,
    CIRCLE,
    DIAMOND,
    STAR_BURST,
    CROWN_CREST,
    ROSETTE,
    BANNER
}

data class Achievement(
    val id: String,
    val title: String,
    val titleTh: String = title,
    val description: String,
    val descriptionTh: String = description,
    val badgeIcon: String,
    val category: AchievementCategory = AchievementCategory.VOCABULARY,
    val tier: AchievementTier = AchievementTier.BRONZE,
    val emblemShape: EmblemShape = EmblemShape.CIRCLE,
    val emblemSeed: Int = 0,
    val progressCurrent: Int = 0,
    val progressTarget: Int = 1,
    val isUnlocked: Boolean,
    val unlockedAtMs: Long? = null
) {
    val progressFraction: Float
        get() = if (progressTarget > 0) (progressCurrent.toFloat() / progressTarget.toFloat()).coerceIn(0f, 1f) else 0f
}

data class CollectionGroup(
    val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val wordEntryIds: List<String>,
    val createdAtMs: Long
)

data class DailyActivity(
    val activityDate: String, // yyyy-MM-dd
    val studyDurationMs: Long,
    val entriesReviewed: Int,
    val quizCorrect: Int,
    val quizTotal: Int,
    val xpEarned: Int
)

data class PersonalStats(
    val totalWordsInstalled: Int,
    val learnedWordsCount: Int,
    val dueReviewsCount: Int,
    val favoritesCount: Int,
    val totalReviewsCompleted: Int,
    val quizAccuracyPercent: Int,
    val cefrBreakdown: Map<String, Pair<Int, Int>>, // level -> (learned, total)
    val recentSevenDays: List<DailyActivity>,
    val recentXpHistory: List<ProgressEvent> = emptyList(),
    val activeDates: Set<String> = emptySet(),
    val journeys: List<LearningJourneyRealm> = emptyList(),
    val todayLearnedCount: Int = 0,
    val journeyUnits: List<JourneyUnitSection> = emptyList(),
    val monthlyBadges: List<MonthlyBadge> = emptyList()
)
