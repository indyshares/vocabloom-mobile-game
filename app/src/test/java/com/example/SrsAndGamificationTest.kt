package com.example

import com.example.data.local.StarterVocabularyData
import com.example.data.repository.toDomain
import com.example.domain.logic.DatasetValidator
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.QuizGenerator
import com.example.domain.logic.SrsScheduler
import com.example.domain.model.DatasetManifest
import com.example.domain.model.ReviewRating
import com.example.domain.model.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import kotlin.random.Random

class SrsAndGamificationTest {

    @Test
    fun `srs scheduler progresses intervals on good and resets repetitions with lapse on again`() {
        val now = 1_700_000_000_000L
        val firstGood = SrsScheduler.scheduleNext("w1", null, ReviewRating.GOOD, now)
        assertEquals(1.0, firstGood.intervalDays, 0.01)
        assertEquals(1, firstGood.repetitions)
        assertEquals(0, firstGood.lapses)

        val secondGood = SrsScheduler.scheduleNext("w1", firstGood, ReviewRating.GOOD, now + 86_400_000L)
        assertEquals(3.0, secondGood.intervalDays, 0.01)
        assertEquals(2, secondGood.repetitions)

        val lapsed = SrsScheduler.scheduleNext("w1", secondGood, ReviewRating.AGAIN, now + 4 * 86_400_000L)
        assertEquals(0, lapsed.repetitions)
        assertEquals(1, lapsed.lapses)
        assertEquals(0.0, lapsed.intervalDays, 0.01)
        assertTrue(lapsed.easeFactor >= 1.3)
    }

    @Test
    fun `srs scheduler applies overdue bonus cleanly`() {
        val base = 1_700_000_000_000L
        val state = SrsScheduler.scheduleNext("w1", null, ReviewRating.GOOD, base)
        val fourDaysLate = base + 5 * 86_400_000L
        val reviewedLate = SrsScheduler.scheduleNext("w1", state, ReviewRating.HARD, fourDaysLate)
        assertTrue(reviewedLate.intervalDays > 1.2)
    }

    @Test
    fun `fsrs scheduler prevents ease hell, models retrievability decay, and scales by target retention`() {
        var now = 1_700_000_000_000L
        var state = SrsScheduler.scheduleNext("w_fsrs", null, ReviewRating.GOOD, now)
        repeat(4) {
            now += 86_400_000L
            state = SrsScheduler.scheduleNext("w_fsrs", state, ReviewRating.AGAIN, now)
        }
        // Recovering with GOOD must lift easeFactor >= 1.85 instead of trapping at 1.3
        now += 86_400_000L
        val recovered = SrsScheduler.scheduleNext("w_fsrs", state, ReviewRating.GOOD, now)
        assertTrue("Expected FSRS Ease Hell recovery >= 1.85, was ${recovered.easeFactor}", recovered.easeFactor >= 1.85)

        // Retrievability decays over elapsed days
        val freshPct = SrsScheduler.retrievabilityPercent(recovered, now)
        val laterPct = SrsScheduler.retrievabilityPercent(recovered, now + 10 * 86_400_000L)
        assertTrue("Expected recall % to decay ($freshPct -> $laterPct)", laterPct < freshPct)

        // Lower target retention (0.85) yields longer intervals than stricter target retention (0.95)
        val steady = SrsScheduler.scheduleNext("w_ret", null, ReviewRating.GOOD, now)
        val nextAt85 = SrsScheduler.scheduleNext("w_ret", steady, ReviewRating.GOOD, now + 86_400_000L, targetRetention = 0.85)
        val nextAt95 = SrsScheduler.scheduleNext("w_ret", steady, ReviewRating.GOOD, now + 86_400_000L, targetRetention = 0.95)
        assertTrue("0.85 retention interval (${nextAt85.intervalDays}) should exceed 0.95 (${nextAt95.intervalDays})", nextAt85.intervalDays > nextAt95.intervalDays)
    }

    @Test
    fun `gamification engine updates streaks across day boundaries and levels up`() {
        val (s1, l1) = GamificationEngine.updateStreak(0, 0, null, "2026-11-20")
        assertEquals(1, s1)
        assertEquals(1, l1)

        val (s2, l2) = GamificationEngine.updateStreak(s1, l1, "2026-11-20", "2026-11-21")
        assertEquals(2, s2)
        assertEquals(2, l2)

        val (sSame, _) = GamificationEngine.updateStreak(s2, l2, "2026-11-21", "2026-11-21")
        assertEquals(2, sSame)

        val (sBroken, lKept) = GamificationEngine.updateStreak(s2, l2, "2026-11-21", "2026-11-24")
        assertEquals(1, sBroken)
        assertEquals(2, lKept)

        val lvl1 = GamificationEngine.computeLevelInfo(0)
        assertEquals(1, lvl1.level)
        val lvl2 = GamificationEngine.computeLevelInfo(120)
        assertEquals(2, lvl2.level)
    }

    @Test
    fun `quiz generator produces valid multiple choice questions from starter entries`() {
        val bundle = StarterVocabularyData.buildStarterBundle()
        val entries: List<WordEntry> = bundle.entries.take(10).map { e ->
            com.example.data.local.WordEntryWithRelations(
                entry = e,
                meanings = bundle.meanings.filter { it.wordEntryId == e.wordEntryId },
                examples = bundle.examples.filter { it.wordEntryId == e.wordEntryId },
                pronunciations = bundle.pronunciations.filter { it.wordEntryId == e.wordEntryId },
                classifications = bundle.classifications.filter { it.wordEntryId == e.wordEntryId },
                reviewState = null,
                favorite = null
            ).toDomain()
        }
        val questions = QuizGenerator.generateQuestions(entries, questionCount = 6, random = Random(42))
        assertEquals(6, questions.size)
        questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.correctOptionIndex in 0..3)
        }
    }

    @Test
    fun `dataset validator checks semantic versions, compatibility, and sha256`() {
        assertTrue(DatasetValidator.isNewerVersion("1.3.0", "1.0.0"))
        assertFalse(DatasetValidator.isNewerVersion("1.0.0", "1.0.0"))

        val tempFile = File.createTempFile("dataset_test", ".json")
        try {
            val content = "{\"wordEntries\":[]}".toByteArray()
            tempFile.writeBytes(content)
            val expectedHash = MessageDigest.getInstance("SHA-256")
                .digest(content)
                .joinToString("") { "%02x".format(it) }

            val manifest = DatasetManifest(
                datasetVersion = "1.3.0",
                schemaVersion = 1,
                publishedAt = "2026-11-24T00:00:00Z",
                releaseNotes = listOf("Update"),
                packagePath = "datasets/1.3.0/dataset.zip",
                packageSizeBytes = content.size.toLong(),
                sha256 = expectedHash,
                minimumAppVersion = "1.0.0"
            )
            assertTrue(DatasetValidator.isAppCompatible(manifest, "1.0").first)
            assertTrue(DatasetValidator.verifyFileIntegrity(tempFile, expectedHash, content.size.toLong()).first)
            assertFalse(DatasetValidator.verifyFileIntegrity(tempFile, "deadbeef", content.size.toLong()).first)
        } finally {
            tempFile.delete()
        }
    }
}
