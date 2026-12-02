package com.example.domain.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Centralized VOCABLOOM Economy Constants & Anti-Farming Policy.
 * Keeps XP & Coin payouts consistent, auditable, and strictly balanced around Asia/Bangkok day resets.
 */
object RewardConfig {
    val BANGKOK_ZONE: ZoneId = ZoneId.of("Asia/Bangkok")

    // Regular gameplay daily Coin cap (missions, achievements, daily check-in, and level milestones sit outside this regular pool or are clearly tracked)
    const val REGULAR_DAILY_COIN_CAP = 250

    // Base XP & Coin table
    const val XP_FLASHCARD_LEARN = 10
    const val COIN_FLASHCARD_LEARN = 2

    const val XP_SRS_AGAIN = 5
    const val XP_SRS_HARD = 10
    const val XP_SRS_GOOD = 15
    const val XP_SRS_EASY = 20
    const val COIN_SRS_REVIEW = 3

    const val XP_QUIZ_CORRECT = 12
    const val XP_QUIZ_INCORRECT = 3
    const val COIN_QUIZ_CORRECT = 3

    const val XP_QUIZ_SESSION_COMPLETE = 15
    const val XP_QUIZ_SESSION_PERFECT_BONUS = 25
    const val COIN_QUIZ_SESSION_COMPLETE = 5
    const val COIN_QUIZ_SESSION_PERFECT = 15

    const val XP_PRONUNCIATION = 12
    const val COIN_PRONUNCIATION = 3

    // Sound Academy configurable rewards
    const val XP_SOUND_EXERCISE_PASS = 10
    const val COIN_SOUND_EXERCISE_PASS = 2
    const val XP_SOUND_LESSON_COMPLETE = 20
    const val COIN_SOUND_LESSON_COMPLETE = 5
    const val XP_SOUND_MODULE_COMPLETE = 50
    const val COIN_SOUND_MODULE_COMPLETE = 15
    const val XP_SOUND_FINAL_ASSESSMENT = 100
    const val COIN_SOUND_FINAL_ASSESSMENT = 30

    // Minimum repeat window before re-awarding full reward on the exact same item
    const val SAME_WORD_COOLDOWN_MS = 5 * 60 * 1000L

    fun currentBangkokDate(nowMs: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(nowMs).atZone(BANGKOK_ZONE).toLocalDate().toString()

    fun previousBangkokDate(nowMs: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(nowMs).atZone(BANGKOK_ZONE).toLocalDate().minusDays(1).toString()

    fun isSameWordCooldownActive(lastAwardedAtMs: Long, nowMs: Long): Boolean =
        lastAwardedAtMs > 0L && (nowMs - lastAwardedAtMs) < SAME_WORD_COOLDOWN_MS

    /**
     * Repetition diminishing returns on the exact same word/activity within a Bangkok day:
     * 1st completion -> 100%
     * 2nd completion -> 50%
     * 3rd completion -> 20%
     * 4th+ completion -> 0%
     */
    fun repetitionMultiplier(previousCountToday: Int): Float = when {
        previousCountToday <= 0 -> 1.0f
        previousCountToday == 1 -> 0.5f
        previousCountToday == 2 -> 0.2f
        else -> 0.0f
    }

    fun applyDiminishing(baseAmount: Int, previousCountToday: Int): Int {
        if (baseAmount <= 0) return 0
        val mult = repetitionMultiplier(previousCountToday)
        if (mult <= 0f) return 0
        val scaled = kotlin.math.round(baseAmount * mult).toInt()
        return scaled.coerceAtLeast(1)
    }

    fun clampRegularDailyCoins(
        proposedCoins: Int,
        alreadyEarnedToday: Int,
        cap: Int = REGULAR_DAILY_COIN_CAP
    ): Int {
        if (proposedCoins <= 0) return 0
        val remaining = (cap - alreadyEarnedToday).coerceAtLeast(0)
        return proposedCoins.coerceAtMost(remaining)
    }
}
