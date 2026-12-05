package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.QuizGenerator
import com.example.domain.logic.QuizQuestionType
import com.example.domain.model.AppLanguage
import com.example.domain.model.ClassificationScheme
import com.example.domain.model.ExampleSentence
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.Meaning
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WordClassification
import com.example.domain.model.WordEntry
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PronunciationViewModel
import com.example.ui.viewmodel.QuizViewModel
import com.example.ui.viewmodel.ReviewViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CourseTrackAndQuizFixesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `room migration 6 to 7 adds courseTrackId column with core_cefr default and preserves rows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_6_7_test_${System.nanoTime()}.db"
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `learning_journey_node_progress` (
                            `nodeId` TEXT NOT NULL,
                            `unitCefr` TEXT NOT NULL,
                            `nodeIndex` INTEGER NOT NULL,
                            `status` TEXT NOT NULL,
                            `starsEarned` INTEGER NOT NULL DEFAULT 0,
                            `bestScorePercent` INTEGER NOT NULL DEFAULT 0,
                            `completionsCount` INTEGER NOT NULL DEFAULT 0,
                            `chestClaimed` INTEGER NOT NULL DEFAULT 0,
                            `updatedAtMs` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`nodeId`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO learning_journey_node_progress VALUES ('a1_node_1_intro', 'A1', 0, 'MASTERED', 3, 95, 1, 0, 5000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        AppDatabase.MIGRATION_6_7.migrate(db)

        db.query("SELECT nodeId, courseTrackId, status, starsEarned FROM learning_journey_node_progress WHERE nodeId='a1_node_1_intro'")
            .use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("core_cefr", c.getString(1))
                assertEquals("MASTERED", c.getString(2))
                assertEquals(3, c.getInt(3))
            }
        helper.close()
        context.deleteDatabase(dbName)
    }

    private fun waitUntilIdleAndTrue(timeoutMs: Long = 8000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (predicate()) return
            Thread.sleep(25)
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
    }

    @Test
    fun `stage 2 completion with 1 star 2 stars and 3 stars unlocks stage 3 even when ViewModel clears immediately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()
                container.gamificationRepository.recordJourneyNodeCompletion("a1_node_1_intro", 100)

                // Verify < 50% (35%) fails Stage 2: 0 stars, AVAILABLE (retry required), Stage 3 stays LOCKED
                run {
                    val failTrackId = "track_fail_gate"
                    val fNode1 = GamificationEngine.scopedJourneyNodeId(failTrackId, "a1_node_1_intro")
                    val fNode2 = GamificationEngine.scopedJourneyNodeId(failTrackId, "a1_node_2_quiz")
                    val fNode3 = GamificationEngine.scopedJourneyNodeId(failTrackId, "a1_node_3_speak")
                    container.gamificationRepository.recordJourneyNodeCompletion(fNode1, 100)
                    container.gamificationRepository.recordJourneyNodeCompletion(fNode2, 35)
                    val failedNode2 = container.database.playerProgressDao().getJourneyNodeOnce(fNode2)
                    assertEquals(0, failedNode2?.starsEarned)
                    assertEquals(JourneyNodeStatus.AVAILABLE.name, failedNode2?.status)
                    val lockedNode3 = container.database.playerProgressDao().getJourneyNodeOnce(fNode3)
                    assertTrue(lockedNode3 == null || lockedNode3.status == JourneyNodeStatus.LOCKED.name)
                }

                // Test 1-star (55%), 2-star (75%), and 3-star (95%) scores on Stage 2
                listOf(55 to 1, 75 to 2, 95 to 3).forEach { (scorePct, expectedStars) ->
                    val trackId = "track_star_$expectedStars"
                    val node1 = GamificationEngine.scopedJourneyNodeId(trackId, "a1_node_1_intro")
                    val node2 = GamificationEngine.scopedJourneyNodeId(trackId, "a1_node_2_quiz")
                    val node3 = GamificationEngine.scopedJourneyNodeId(trackId, "a1_node_3_speak")

                    container.gamificationRepository.recordJourneyNodeCompletion(node1, 100)
                    container.gamificationRepository.recordJourneyNodeCompletion(node2, scorePct)

                    val savedNode2 = container.database.playerProgressDao().getJourneyNodeOnce(node2)
                    assertEquals(expectedStars, savedNode2?.starsEarned)
                    assertEquals(
                        if (expectedStars >= 3) JourneyNodeStatus.MASTERED.name else JourneyNodeStatus.COMPLETED.name,
                        savedNode2?.status
                    )
                    val savedNode3 = container.database.playerProgressDao().getJourneyNodeOnce(node3)
                    assertEquals(JourneyNodeStatus.AVAILABLE.name, savedNode3?.status)
                }
            }

            // Simulate real QuizViewModel Stage 2 completion followed immediately by ViewModelStore.clear()
            val stage2QuizNode = "a1_node_2_quiz"
            val quizVm = ViewModelProvider(
                owner,
                QuizViewModel.Factory(container, useCustomFilter = false, initialCefr = "A1", journeyNodeId = stage2QuizNode)
            )[QuizViewModel::class.java]

            waitUntilIdleAndTrue(8000L) { !quizVm.uiState.value.isLoading }
            val totalQuestions = quizVm.uiState.value.questions.size
            assertTrue("Expected generated Stage 2 quiz questions", totalQuestions > 0)

            // Answer ~50% correctly -> earns 1 star -> must STILL unlock Stage 3!
            repeat(totalQuestions) { idx ->
                val q = quizVm.uiState.value.currentQuestion!!
                val pickIdx = if (idx % 2 == 0) q.correctOptionIndex else (q.correctOptionIndex + 1) % q.options.size
                quizVm.selectOption(pickIdx)
                quizVm.submitSelectedOption()
                quizVm.nextQuestion()
            }
            // Immediately clear ViewModelStore (simulating pressing Back right after final question)
            owner.viewModelStore.clear()

            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.awaitPendingWork()
                val persisted2 = container.database.playerProgressDao().getJourneyNodeOnce(stage2QuizNode)
                assertTrue(
                    "Expected Stage 2 COMPLETED/MASTERED, was ${persisted2?.status}",
                    persisted2?.status == JourneyNodeStatus.COMPLETED.name ||
                        persisted2?.status == JourneyNodeStatus.MASTERED.name
                )
                assertTrue("Expected at least 1 star", (persisted2?.starsEarned ?: 0) >= 1)

                val persisted3 = container.database.playerProgressDao().getJourneyNodeOnce("a1_node_3_speak")
                assertEquals(JourneyNodeStatus.AVAILABLE.name, persisted3?.status)
            }
        } finally {
            runCatching { owner.viewModelStore.clear() }
            runCatching { runBlocking(kotlinx.coroutines.Dispatchers.IO) { container.awaitPendingWork() } }
            runCatching { container.database.close() }
        }
    }

    @Test
    fun `course tracks isolate journey progress and pronunciation stage 3 plus review stage 5 unlock next nodes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val pronOwner = createTestOwner()
        val reviewOwner = createTestOwner()
        try {
            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()

                // Progress in oxford track must remain completely isolated from core_cefr and toeic
                val oxNode1 = GamificationEngine.scopedJourneyNodeId("oxford", "a1_node_1_intro")
                val oxNode2 = GamificationEngine.scopedJourneyNodeId("oxford", "a1_node_2_quiz")
                container.gamificationRepository.recordJourneyNodeCompletion(oxNode1, 100)
                container.gamificationRepository.recordJourneyNodeCompletion(oxNode2, 95)

                assertEquals(
                    JourneyNodeStatus.AVAILABLE.name,
                    container.database.playerProgressDao().getJourneyNodeOnce("oxford::a1_node_3_speak")?.status
                )
                assertEquals(null, container.database.playerProgressDao().getJourneyNodeOnce("a1_node_2_quiz"))
                assertEquals(null, container.database.playerProgressDao().getJourneyNodeOnce("toeic::a1_node_1_intro"))
            }

            // Pronunciation Stage 3 unlocks Stage 4 chest
            val pronVm = ViewModelProvider(
                pronOwner,
                PronunciationViewModel.Factory(container, initialCefr = "A1", journeyNodeId = "oxford::a1_node_3_speak")
            )[PronunciationViewModel::class.java]
            waitUntilIdleAndTrue(8000L) { !pronVm.uiState.value.isLoading }
            val entryCount = pronVm.uiState.value.entries.size
            assertTrue("Expected up to 5 pronunciation cards, got $entryCount", entryCount in 1..5)
            repeat(entryCount) { pronVm.markPracticedAndNext() }
            assertTrue(pronVm.uiState.value.isComplete)
            pronOwner.viewModelStore.clear()

            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.awaitPendingWork()
                assertEquals(
                    JourneyNodeStatus.AVAILABLE.name,
                    container.database.playerProgressDao().getJourneyNodeOnce("oxford::a1_node_4_chest")?.status
                )

                // Claim chest -> unlocks Stage 5 Review
                container.gamificationRepository.claimJourneyChest("oxford::a1_node_4_chest")
                assertEquals(
                    JourneyNodeStatus.AVAILABLE.name,
                    container.database.playerProgressDao().getJourneyNodeOnce("oxford::a1_node_5_srs")?.status
                )
            }

            val reviewVm = ViewModelProvider(
                reviewOwner,
                ReviewViewModel.Factory(container, initialCefr = "A1", journeyNodeId = "oxford::a1_node_5_srs")
            )[ReviewViewModel::class.java]
            waitUntilIdleAndTrue(8000L) { !reviewVm.uiState.value.isLoading }
            val cardsToReview = reviewVm.uiState.value.dueCards.size
            assertTrue("Expected fallback review cards for Journey Stage 5", cardsToReview > 0)
            repeat(cardsToReview) {
                reviewVm.submitRating(com.example.domain.model.ReviewRating.GOOD)
            }
            reviewOwner.viewModelStore.clear()

            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.awaitPendingWork()
                assertEquals(
                    JourneyNodeStatus.AVAILABLE.name,
                    container.database.playerProgressDao().getJourneyNodeOnce("oxford::a1_node_6_boss")?.status
                )
            }
        } finally {
            runCatching { pronOwner.viewModelStore.clear() }
            runCatching { reviewOwner.viewModelStore.clear() }
            runCatching { runBlocking(kotlinx.coroutines.Dispatchers.IO) { container.awaitPendingWork() } }
            runCatching { container.database.close() }
        }
    }

    @Test
    fun `quiz generator hides spoilers, decodes html entities, blocks malformed sentences, and prevents duplicate options`() {
        val dirtyHtmlSentence = "You &amp; I can <b>learn</b> your skills fast."
        assertEquals("You & I can learn your skills fast.", QuizGenerator.cleanText(dirtyHtmlSentence))
        assertFalse(QuizGenerator.isNaturalExampleSentence("You &amp; I practice S&amp;M club", "practice"))
        assertFalse(QuizGenerator.isNaturalExampleSentence("Use the word your in a sentence", "your"))
        assertFalse(QuizGenerator.isNaturalExampleSentence("<b>Practice</b> your English daily.", "practice"))
        assertTrue(QuizGenerator.isNaturalExampleSentence("Please bring your passport to the desk.", "your"))

        val entries = listOf(
            word("w_your", "your", PartOfSpeech.ADJECTIVE, "ของคุณ", "Please bring your passport to the desk."),
            word("w_you", "you", PartOfSpeech.NOUN, "คุณ", "Can you help me today?"),
            word("w_our", "our", PartOfSpeech.ADJECTIVE, "ของเรา", "This is our new classroom."),
            word("w_my", "my", PartOfSpeech.ADJECTIVE, "ของฉัน", "Where is my blue notebook?"),
            word("w_their", "their", PartOfSpeech.ADJECTIVE, "ของพวกเขา", "They parked their car outside."),
            // Duplicate meaning with "your" that must NEVER appear alongside "ของคุณ"
            word("w_yours", "yours", PartOfSpeech.ADJECTIVE, "ของคุณ", "This ticket is yours."),
            word("w_book", "book", PartOfSpeech.NOUN, "หนังสือ", "Read this book every morning.")
        )

        val generated = QuizGenerator.generateQuestions(
            pool = entries,
            questionCount = 24,
            random = Random(42),
            distractorPool = entries
        )
        assertTrue(generated.isNotEmpty())

        generated.forEach { q ->
            val primaryMeaning = q.wordEntry.meanings.first().definition
            assertEquals("Options must be unique per question: ${q.options}", q.options.distinct().size, q.options.size)
            assertFalse("Options must not contain HTML entities: ${q.options}", q.options.any { it.contains("&amp;") })
            when (q.type) {
                QuizQuestionType.PART_OF_SPEECH -> {
                    assertFalse(
                        "POS question prompt must NOT spoil Thai meaning '${primaryMeaning}': ${q.prompt}",
                        q.prompt.contains(primaryMeaning)
                    )
                }
                QuizQuestionType.HEADWORD_FROM_MEANING,
                QuizQuestionType.CONTEXT_CLOZE -> {
                    val hint = q.subtitleHint.orEmpty()
                    assertFalse(
                        "Hint must NOT spoil POS label (${q.wordEntry.partOfSpeech.label}): $hint",
                        hint.contains("(${q.wordEntry.partOfSpeech.label})")
                    )
                }
                QuizQuestionType.MEANING_EN_TO_TH -> {
                    assertNotEquals("", q.options[q.correctOptionIndex])
                }
                QuizQuestionType.LISTENING_COMPREHENSION -> {
                    assertFalse(
                        "Listening prompt must NOT spoil lemma '${q.wordEntry.lemma}': ${q.prompt}",
                        q.prompt.contains(q.wordEntry.lemma, ignoreCase = true)
                    )
                    assertFalse(
                        "Listening prompt must NOT spoil Thai meaning '${primaryMeaning}': ${q.prompt}",
                        q.prompt.contains(primaryMeaning)
                    )
                    assertFalse(
                        "Listening options must NOT expose English lemma '${q.wordEntry.lemma}': ${q.options}",
                        q.options.any { it.equals(q.wordEntry.lemma, ignoreCase = true) }
                    )
                    assertEquals(primaryMeaning, q.options[q.correctOptionIndex])
                }
            }
        }
    }

    @Test
    fun `mode session snapshots persist independently per track and mode`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        try {
            val snapA = com.example.domain.model.ModeSessionSnapshot(
                modeId = "quiz",
                courseTrackId = "oxford",
                wordEntryIds = listOf("w1", "w2", "w3"),
                lastScorePercent = 88,
                updatedAtMs = 1000L
            )
            val snapB = com.example.domain.model.ModeSessionSnapshot(
                modeId = "quiz",
                courseTrackId = "toeic",
                wordEntryIds = listOf("w9", "w10"),
                lastScorePercent = 62,
                updatedAtMs = 2000L
            )
            container.settingsRepository.saveModeSessionSnapshot(snapA)
            container.settingsRepository.saveModeSessionSnapshot(snapB)

            val loadedA = container.settingsRepository.getModeSessionSnapshotOnce("oxford", "quiz")
            val loadedB = container.settingsRepository.getModeSessionSnapshotOnce("toeic", "quiz")
            assertEquals(listOf("w1", "w2", "w3"), loadedA?.wordEntryIds)
            assertEquals(88, loadedA?.lastScorePercent)
            assertEquals(listOf("w9", "w10"), loadedB?.wordEntryIds)
            assertEquals(62, loadedB?.lastScorePercent)
        } finally {
            runCatching { runBlocking { container.settingsRepository.clearModeSessionSnapshots() } }
            runCatching { container.database.close() }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `two step onboarding saves selected course track and home course switcher isolates progress`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.setOnboardingCompleted(false)
                container.settingsRepository.setLanguage(AppLanguage.THAI)
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()
            }
            val mainViewModel = ViewModelProvider(owner, MainViewModel.Factory(container))[MainViewModel::class.java]

            composeTestRule.setContent {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    EnglishFlashcardTheme {
                        EnglishFlashcardApp(
                            container = container,
                            mainViewModel = mainViewModel
                        )
                    }
                }
            }

            // Step 1 -> Next -> Step 2 (select Oxford track) -> Start Playing
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_next_step_button"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("welcome_next_step_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_track_oxford"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("welcome_track_oxford").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("welcome_start_button").performScrollTo().performClick()

            // Verify Home HUD shows course switcher chip and saved track is "oxford"
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_course_switcher_chip"), timeoutMillis = 6000)
            runBlocking {
                assertEquals("oxford", container.settingsRepository.settings.first().activeCourseTrackId)
            }

            // Open Course Switcher Dialog from Home HUD and switch to TOEIC
            composeTestRule.onNodeWithTag("home_course_switcher_chip").assertIsDisplayed().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("course_switcher_dialog"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("course_track_item_toeic").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            runBlocking {
                assertEquals("toeic", container.settingsRepository.settings.first().activeCourseTrackId)
            }
        } finally {
            composeTestRule.runOnUiThread { owner.viewModelStore.clear() }
            composeTestRule.waitForIdle()
            runCatching {
                runBlocking {
                    container.settingsRepository.clearModeSessionSnapshots()
                    container.settingsRepository.setActiveCourseTrackId("core_cefr")
                }
            }
            runCatching { container.database.close() }
        }
    }

    private fun word(
        id: String,
        lemma: String,
        pos: PartOfSpeech,
        thaiMeaning: String,
        sentence: String
    ): WordEntry = WordEntry(
        id = id,
        headwordId = "hw_$id",
        lemma = lemma,
        normalizedLemma = lemma.lowercase(),
        partOfSpeech = pos,
        meanings = listOf(Meaning("m_$id", id, "th", thaiMeaning, 1)),
        examples = listOf(ExampleSentence("e_$id", id, sentence, null)),
        classifications = listOf(
            WordClassification("c_cefr_$id", id, ClassificationScheme.CEFR, "A1", VerificationStatus.VERIFIED),
            WordClassification("c_ox_$id", id, ClassificationScheme.OXFORD_3000, "Oxford 3000", VerificationStatus.VERIFIED)
        )
    )
}
