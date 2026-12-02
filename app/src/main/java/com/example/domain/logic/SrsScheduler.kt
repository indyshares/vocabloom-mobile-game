package com.example.domain.logic

import com.example.domain.model.ReviewRating
import com.example.domain.model.ReviewState
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Pure Kotlin spaced-repetition scheduler (SM-2 adapted for casual mobile flashcards).
 * Handles first-time reviews, lapses, overdue boosts, and minimum ease clamping.
 */
object SrsScheduler {
    private const val MIN_EASE_FACTOR = 1.3
    private const val DEFAULT_EASE_FACTOR = 2.5
    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MS = 86_400_000L

    fun scheduleNext(
        wordEntryId: String,
        current: ReviewState?,
        rating: ReviewRating,
        nowMs: Long
    ): ReviewState {
        val prevEase = current?.easeFactor ?: DEFAULT_EASE_FACTOR
        val prevReps = current?.repetitions ?: 0
        val prevLapses = current?.lapses ?: 0
        val prevInterval = current?.intervalDays ?: 0.0

        // Calculate overdue bonus if card was reviewed meaningfully past due date
        val overdueDays = if (current != null && nowMs > current.dueAtMs && prevInterval >= 1.0) {
            (nowMs - current.dueAtMs).toDouble() / ONE_DAY_MS.toDouble()
        } else {
            0.0
        }
        val effectivePrevInterval = prevInterval + (overdueDays * 0.25)

        val (newIntervalDays, newEase, newReps, newLapses, delayMs) = when (rating) {
            ReviewRating.AGAIN -> {
                val nextEase = max(MIN_EASE_FACTOR, prevEase - 0.20)
                ScheduleTuple(
                    intervalDays = 0.0,
                    easeFactor = nextEase,
                    repetitions = 0,
                    lapses = if (current != null) prevLapses + 1 else 1,
                    delayMs = 10 * ONE_MINUTE_MS
                )
            }
            ReviewRating.HARD -> {
                val nextEase = max(MIN_EASE_FACTOR, prevEase - 0.15)
                val interval = when {
                    prevReps == 0 -> 0.5 // 12 hours
                    else -> max(1.0, effectivePrevInterval * 1.2)
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = nextEase,
                    repetitions = prevReps + 1,
                    lapses = prevLapses,
                    delayMs = (interval * ONE_DAY_MS).roundToLong()
                )
            }
            ReviewRating.GOOD -> {
                val interval = when (prevReps) {
                    0 -> 1.0
                    1 -> 3.0
                    else -> max(2.0, effectivePrevInterval * prevEase)
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = prevEase,
                    repetitions = prevReps + 1,
                    lapses = prevLapses,
                    delayMs = (interval * ONE_DAY_MS).roundToLong()
                )
            }
            ReviewRating.EASY -> {
                val nextEase = (prevEase + 0.15).coerceAtMost(3.2)
                val interval = when (prevReps) {
                    0 -> 4.0
                    1 -> 6.0
                    else -> max(4.0, effectivePrevInterval * nextEase * 1.3)
                }
                ScheduleTuple(
                    intervalDays = interval,
                    easeFactor = nextEase,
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
            easeFactor = newEase,
            repetitions = newReps,
            lapses = newLapses,
            lastReviewedAtMs = nowMs,
            lastRating = rating,
            updatedAtMs = nowMs
        )
    }

    fun previewIntervalLabel(current: ReviewState?, rating: ReviewRating): String {
        val simulated = scheduleNext(
            wordEntryId = current?.wordEntryId ?: "",
            current = current,
            rating = rating,
            nowMs = 0L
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
