package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StarterVocabularyData
import com.example.di.AppContainer
import com.example.domain.logic.QuizGenerator
import com.example.domain.logic.QuizQuestionType
import com.example.domain.model.ClassificationScheme
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.SessionFilter
import com.example.domain.model.WordbookCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VocabularyAndCustomPlayTest {

    @Test
    fun `starter_dataset json loads C2, all POS, and all 15 wordbooks offline`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = StarterVocabularyData.buildStarterBundle(context)

        assertTrue("Expected rich bundled starter dataset (>500 entries)", bundle.entries.size >= 500)
        assertTrue(
            "Original starter IDs must be preserved",
            bundle.entries.any { it.wordEntryId == "we_present_noun" }
        )

        val cefrValues = bundle.classifications
            .filter { it.scheme == ClassificationScheme.CEFR.code }
            .map { it.value }
            .toSet()
        assertTrue(cefrValues.containsAll(listOf("A1", "A2", "B1", "B2", "C1", "C2")))

        val posValues = bundle.entries.map { PartOfSpeech.fromRaw(it.partOfSpeech) }.toSet()
        assertEquals(PartOfSpeech.entries.toSet(), posValues)

        val schemeValues = bundle.classifications.map { it.scheme }.toSet()
        WordbookCatalog.allWordbooks.forEach { book ->
            assertTrue(
                "Wordbook ${book.id} missing from starter classifications",
                book.schemes.any { it.code in schemeValues }
            )
        }
    }

    @Test
    fun `repository and quiz generator filter cleanly by wordbook, C2, and POS`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        container.datasetRepository.ensureStarterDatasetInstalled()

        val allEntries = container.vocabularyRepository.getAllActiveEntries()
        assertTrue(allEntries.size >= 500)

        val c2Verbs = container.vocabularyRepository.getSessionWordEntries(
            SessionFilter(
                cefrLevels = setOf("C2"),
                partsOfSpeech = setOf(PartOfSpeech.VERB),
                sessionSize = 25
            )
        )
        assertTrue("Expected C2 verbs in starter dataset", c2Verbs.isNotEmpty())
        assertTrue(c2Verbs.all { it.cefrLevel == "C2" && it.partOfSpeech == PartOfSpeech.VERB })

        val testWordbooks = listOf("tgat", "ielts", "oxford", "awl", "ngsl", "sight_words", "cu_tep", "tu_get")
        testWordbooks.forEach { bookId ->
            val filtered = container.vocabularyRepository.getSessionWordEntries(
                SessionFilter(
                    wordbooks = setOf(bookId),
                    sessionSize = 15
                )
            )
            assertTrue("Expected entries for wordbook '$bookId'", filtered.isNotEmpty())
            assertTrue(filtered.all { it.matchesWordbook(bookId) })
        }

        // Narrow pool Quiz should still generate 4-choice questions using distractorPool = allEntries
        val singleTarget = c2Verbs.take(1)
        val questions = QuizGenerator.generateQuestions(
            pool = singleTarget,
            questionCount = 5,
            distractorPool = allEntries
        )
        assertFalse(questions.isEmpty())
        assertTrue(questions.all { it.options.size == 4 && it.correctOptionIndex in 0..3 })
    }

    @Test
    fun `isNaturalExampleSentence filters out synthetic placeholder corpus patterns`() {
        assertFalse(QuizGenerator.isNaturalExampleSentence("Practice using the adjective \"key\" in a clear English sentence.", "key"))
        assertFalse(QuizGenerator.isNaturalExampleSentence("Practice using the noun \"duck\" in a clear English sentence.", "duck"))
        assertFalse(QuizGenerator.isNaturalExampleSentence("Use the word run in a sentence.", "run"))
        assertFalse(QuizGenerator.isNaturalExampleSentence("Short test.", "test"))

        assertTrue(QuizGenerator.isNaturalExampleSentence("She wrapped a lovely birthday present for her friend.", "present"))
        assertTrue(QuizGenerator.isNaturalExampleSentence("Take a deep breath and stay calm during the quiz.", "calm"))
    }

    @Test
    fun `quiz questions never reveal headword in subtitleHint and have cohesive options`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        container.datasetRepository.ensureStarterDatasetInstalled()
        val allEntries = container.vocabularyRepository.getAllActiveEntries()

        val questions = QuizGenerator.generateQuestions(
            pool = allEntries,
            questionCount = 30,
            distractorPool = allEntries
        )

        assertTrue(questions.isNotEmpty())
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertTrue(q.correctOptionIndex in 0..3)

            val hint = q.subtitleHint.orEmpty()
            // Subtitle hint must never contain "ประโยคตัวอย่างใช้คำว่า"
            assertFalse(hint.contains("ประโยคตัวอย่างใช้คำว่า"))

            // For Sentence Blank and Word Recall, subtitleHint must NEVER contain the target headword
            if (q.type == QuizQuestionType.CONTEXT_CLOZE || q.type == QuizQuestionType.HEADWORD_FROM_MEANING) {
                assertFalse("Hint should not spoil lemma in ${q.type}: $hint", hint.contains("\"${q.wordEntry.lemma}\"", ignoreCase = true))
            }
        }
    }
}

