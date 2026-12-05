package com.example

import com.example.domain.logic.PhoneticPronunciationScorer
import com.example.domain.logic.PronunciationGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneticPronunciationScorerTest {

    @Test
    fun `exact spoken word returns 100 percent and EXCELLENT`() {
        val result = PhoneticPronunciationScorer.evaluate(
            targetWord = "ubiquitous",
            targetIpa = "/juːˈbɪk.wɪ.təs/",
            spokenHypotheses = listOf("ubiquitous"),
            engineUsed = "Vosk Offline STT (Apache 2.0)"
        )
        assertEquals(100, result.scorePercent)
        assertEquals(PronunciationGrade.EXCELLENT, result.grade)
        assertTrue(result.isExactMatch)
    }

    @Test
    fun `target word embedded inside short phrase matches via token slice`() {
        val result = PhoneticPronunciationScorer.evaluate(
            targetWord = "resilient",
            targetIpa = "/rɪˈzɪl.jənt/",
            spokenHypotheses = listOf("i said resilient today"),
            engineUsed = "Vosk Offline STT (Apache 2.0)"
        )
        assertEquals(100, result.scorePercent)
        assertEquals(PronunciationGrade.EXCELLENT, result.grade)
        assertTrue(result.isExactMatch)
    }

    @Test
    fun `phonetically close hypothesis scores well`() {
        val result = PhoneticPronunciationScorer.evaluate(
            targetWord = "phenomenon",
            targetIpa = "/fəˈnɒm.ɪ.nən/",
            spokenHypotheses = listOf("fenomenon"),
            engineUsed = "Android SpeechRecognizer"
        )
        assertTrue("Expected phonetic match score >= 65, got ${result.scorePercent}", result.scorePercent >= 65)
        assertFalse(result.isExactMatch)
    }

    @Test
    fun `unrelated word scores NEEDS_PRACTICE`() {
        val result = PhoneticPronunciationScorer.evaluate(
            targetWord = "ephemeral",
            targetIpa = "/ɪˈfem.ər.əl/",
            spokenHypotheses = listOf("banana"),
            engineUsed = "Vosk Offline STT (Apache 2.0)"
        )
        assertTrue("Expected low score < 65, got ${result.scorePercent}", result.scorePercent < 65)
        assertEquals(PronunciationGrade.NEEDS_PRACTICE, result.grade)
    }

    @Test
    fun `empty hypotheses return zero score safely`() {
        val result = PhoneticPronunciationScorer.evaluate(
            targetWord = "articulate",
            targetIpa = null,
            spokenHypotheses = listOf("   "),
            engineUsed = "Vosk Offline STT (Apache 2.0)"
        )
        assertEquals(0, result.scorePercent)
        assertEquals(PronunciationGrade.NEEDS_PRACTICE, result.grade)
        assertEquals("", result.recognizedText)
    }

    @Test
    fun `thai L1 dental fricative and final consonant diagnostics fire on typical substitutions`() {
        val thResult = PhoneticPronunciationScorer.evaluate(
            targetWord = "think",
            targetIpa = "/θɪŋk/",
            spokenHypotheses = listOf("tink"),
            engineUsed = "Vosk Offline STT"
        )
        assertEquals(com.example.domain.logic.ThaiL1PitfallTag.DENTAL_FRICATIVE_TH, thResult.pitfallTag)
        assertFalse(thResult.diagnosticTipTh.isNullOrBlank())

        val voicedVsVoiceless = PhoneticPronunciationScorer.evaluate(
            targetWord = "weather",
            targetIpa = "/ˈweð.ər/",
            spokenHypotheses = listOf("wetter"),
            engineUsed = "Vosk Offline STT"
        )
        assertEquals(com.example.domain.logic.ThaiL1PitfallTag.DENTAL_FRICATIVE_TH, voicedVsVoiceless.pitfallTag)

        val xSound = PhoneticPronunciationScorer.evaluate(
            targetWord = "fix",
            targetIpa = "/fɪks/",
            spokenHypotheses = listOf("fix"),
            engineUsed = "Vosk Offline STT"
        )
        assertEquals(100, xSound.scorePercent)
        assertTrue("Expected phonetic code 'ks' in ${xSound.targetPhonetic}", xSound.targetPhonetic.contains("ks", ignoreCase = true))
    }
}
