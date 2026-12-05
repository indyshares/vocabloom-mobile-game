package com.example.domain.logic

import com.example.domain.model.ReviewRating
import com.example.domain.model.ReviewState
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * FSRS-inspired DSR (Difficulty, Stability, Retrievability) spaced-repetition scheduler.
 *
 * Preserves existing [ReviewState] storage fields (`intervalDays` maps to Stability S at R=0.90,
 * `easeFactor` maps cleanly to Difficulty D in [1.0..10.0]) while preventing SM-2 "Ease Hell"
 * and supporting configurable target retention (0.85 / 0.90 / 0.95).
 */
object SrsScheduler {
    private const val MIN_EASE_FACTOR = 1.3
    private const val MAX_EASE_FACTOR = 3.2
    private const val DEFAULT_EASE_FACTOR = 2.5
    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MS = 86_400_000L

    // FSRS power-law forgetting curve constants: R(t, S) = (1 + FSRS_FACTOR * t / S) ^ FSRS_DECAY
    private const val FSRS_DECAY = -0.5
    private const val FSRS_FACTOR = 19.0 / 81.0
    const val DEFAULT_TARGET_RETENTION = 0.90

    /**
     * Maps stored easeFactor [1.3..3.2] to FSRS difficulty D [1.0..10.0] (higher = harder).
     */
    fun difficultyFromState(current: ReviewState?): Double {
        val ease = (current?.easeFactor ?: DEFAULT_EASE_FACTOR).coerceIn(MIN_EASE_FACTOR, MAX_EASE_FACTOR)
        val norm = (MAX_EASE_FACTOR - ease) / (MAX_EASE_FACTOR - MIN_EASE_FACTOR) // 0.0 (easiest) .. 1.0 (hardest)
        return (1.0 + norm * 9.0).coerceIn(1.0, 10.0)
    }

    private fun easeFromDifficulty(difficulty: Double): Double {
        val clampedD = difficulty.coerceIn(1.0, 10.0)
        val norm = (clampedD - 1.0) / 9.0
        return (MAX_EASE_FACTOR - norm * (MAX_EASE_FACTOR - MIN_EASE_FACTOR))
            .coerceIn(MIN_EASE_FACTOR, MAX_EASE_FACTOR)
    }

    /**
     * Estimates recall probability R(t, S) in [0.0..1.0] at [nowMs].
     */
    fun computeRetrievability(current: ReviewState?, nowMs: Long): Double {
        if (current == null) return 0.0
        val stability = max(0.5, current.intervalDays)
        val lastMs = current.lastReviewedAtMs ?: (current.dueAtMs - (stability * ONE_DAY_MS).roundToLong())
        val elapsedDays = max(0.0, (nowMs - lastMs).toDouble() / ONE_DAY_MS.toDouble())
        return (1.0 + FSRS_FACTOR * (elapsedDays / stability)).pow(FSRS_DECAY).coerceIn(0.01, 1.0)
    }

    fun retrievabilityPercent(current: ReviewState?, nowMs: Long): Int =
        (computeRetrievability(current, nowMs) * 100.0).roundToInt().coerceIn(1, 100)

    /**
     * Computes optimal next review interval in days for target retention [desiredRetention].
     */
    private fun intervalForRetention(stabilityDays: Double, desiredRetention: Double): Double {
        val r = desiredRetention.coerceIn(0.75, 0.97)
        val scaled = (stabilityDays / FSRS_FACTOR) * (r.pow(1.0 / FSRS_DECAY) - 1.0)
        return max(1.0, scaled)
    }

    fun scheduleNext(
        wordEntryId: String,
        current: ReviewState?,
        rating: ReviewRating,
        nowMs: Long,
        targetRetention: Double = DEFAULT_TARGET_RETENTION
    ): ReviewState {
        val prevEase = current?.easeFactor ?: DEFAULT_EASE_FACTOR
        val prevReps = current?.repetitions ?: 0
        val prevLapses = current?.lapses ?: 0
        val prevInterval = current?.intervalDays ?: 0.0
        val prevDifficulty = difficultyFromState(current)

        val overdueDays = if (current != null && nowMs > current.dueAtMs && prevInterval >= 1.0) {
            (nowMs - current.dueAtMs).toDouble() / ONE_DAY_MS.toDouble()
        } else {
            0.0
        }
        val effectivePrevStability = max(0.5, prevInterval + (overdueDays * 0.25))
        val retrievability = if (current != null) computeRetrievability(current, nowMs) else 0.90

        // FSRS mean-reverting difficulty update (prevents permanent SM-2 "Ease Hell")
        val ratingGrade = when (rating) {
            ReviewRating.AGAIN -> 1.0
            ReviewRating.HARD -> 2.0
            ReviewRating.GOOD -> 3.0
            ReviewRating.EASY -> 4.0
        }
        val rawNextD = prevDifficulty - 0.55 * (ratingGrade - 3.0)
        val dampedD = 0.85 * rawNextD + 0.15 * 4.5 // gentle mean reversion toward neutral D=4.5
        val newEase = when (rating) {
            ReviewRating.AGAIN -> max(MIN_EASE_FACTOR, minOf(prevEase - 0.15, easeFromDifficulty(dampedD)))
            ReviewRating.HARD -> max(MIN_EASE_FACTOR, easeFromDifficulty(dampedD))
            ReviewRating.GOOD -> easeFromDifficulty(dampedD).coerceAtLeast(1.85) // prevents Ease Hell floor trap
            ReviewRating.EASY -> maxOf(prevEase + 0.12, easeFromDifficulty(dampedD)).coerceAtMost(MAX_EASE_FACTOR)
        }

        // DSR Stability growth factor: higher when difficulty is lower and memory was nearly forgotten (desirable difficulty)
        val dsMultiplier = (1.0 + exp(-0.18 * (dampedD - 1.0)) * (1.0 + 1.8 * (1.0 - retrievability)))
            .coerceIn(1.35, 3.6)

        val retentionScale = if (kotlin.math.abs(targetRetention - DEFAULT_TARGET_RETENTION) < 0.005) {
            1.0
        } else {
            (ln(targetRetention.coerceIn(0.75, 0.97)) / ln(DEFAULT_TARGET_RETENTION)).coerceIn(0.55, 1.55)
        }

        val (newIntervalDays, finalEase, newReps, newLapses, delayMs) = when (rating) {
            ReviewRating.AGAIN -> {
                ScheduleTuple(
                    intervalDays = 0.0,
                    easeFactor = newEase,
                    repetitions = 0,
                    lapses = if (current != null) prevLapses + 1 else 1,
                    delayMs = 10 * ONE_MINUTE_MS
                )
            }
            ReviewRating.HARD -> {
                val interval = when {
                    prevReps == 0 -> 0.5 // 12 hours
                    else -> max(1.0, (effectivePrevStability * 1.25 * retentionScale))
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = newEase,
                    repetitions = prevReps + 1,
                    lapses = prevLapses,
                    delayMs = (interval * ONE_DAY_MS).roundToLong()
                )
            }
            ReviewRating.GOOD -> {
                val interval = when (prevReps) {
                    0 -> max(1.0, (1.0 * retentionScale).let { if (retentionScale == 1.0) 1.0 else it })
                    1 -> max(1.5, (3.0 * retentionScale).let { if (retentionScale == 1.0) 3.0 else it })
                    else -> {
                        val nextS = effectivePrevStability * max(1.6, dsMultiplier * (newEase / DEFAULT_EASE_FACTOR))
                        intervalForRetention(nextS, targetRetention)
                    }
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = newEase,
                    repetitions = prevReps + 1,
                    lapses = prevLapses,
                    delayMs = (interval * ONE_DAY_MS).roundToLong()
                )
            }
            ReviewRating.EASY -> {
                val interval = when (prevReps) {
                    0 -> max(2.0, 4.0 * retentionScale)
                    1 -> max(3.0, 6.0 * retentionScale)
                    else -> {
                        val nextS = effectivePrevStability * max(2.2, dsMultiplier * 1.35)
                        intervalForRetention(nextS, targetRetention)
                    }
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = newEase,
                    repetitions = prevReps + 1,
                    lapses = prevLapses,
                    delayMs = (interval * ONE_DAY_MS).roundToLong()
                )
            }
        }

        return ReviewState(
            wordEntryId = wordEntryId,
            dueAtMs = nowMs + delayMs,
            intervalDays = newIntervalDays,
            easeFactor = finalEase,
            repetitions = newReps,
            lapses = newLapses,
            lastReviewedAtMs = nowMs,
            lastRating = rating,
            updatedAtMs = nowMs
        )
    }

    fun previewIntervalLabel(
        current: ReviewState?,
        rating: ReviewRating,
        targetRetention: Double = DEFAULT_TARGET_RETENTION
    ): String {
        val simulated = scheduleNext(
            wordEntryId = current?.wordEntryId ?: "",
            current = current,
            rating = rating,
            nowMs = 0L,
            targetRetention = targetRetention
        )
        val ms = simulated.dueAtMs
        return when {
            ms < 60 * ONE_MINUTE_MS -> "${(ms / ONE_MINUTE_MS).coerceAtLeast(1)}m"
            ms < ONE_DAY_MS -> "${(ms / (60 * ONE_MINUTE_MS)).coerceAtLeast(1)}h"
            else -> {
                val days = (ms.toDouble() / ONE_DAY_MS).roundToLong().coerceAtLeast(1)
                "${days}d"
            }
        }
    }

    private data class ScheduleTuple(
        val intervalDays: Double,
        val easeFactor: Double,
        val repetitions: Int,
        val lapses: Int,
        val delayMs: Long
    )
}
