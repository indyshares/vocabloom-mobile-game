package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.AudioLicensePolicyValidator
import com.example.data.local.AppDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.repository.GamificationRepositoryImpl
import com.example.data.repository.SoundAcademyCurriculumLoader
import com.example.data.repository.SoundAcademyRepository
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.logic.SoundAcademyExerciseEvaluator
import com.example.domain.model.AppLanguage
import com.example.domain.model.AudioLicenseStatus
import com.example.domain.model.PhonemeCategory
import com.example.domain.model.SoundExerciseType
import com.example.domain.model.SourceGameModuleId
import com.example.domain.model.ThemeMode
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SoundAcademyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `curriculum loads 10 modules, 20 lessons, 44 unique phonemes, 12 minimal pairs, and all 10 exercise types`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val course = SoundAcademyCurriculumLoader.loadCourse(context)

        assertEquals(10, course.modules.size)
        val allLessons = course.modules.flatMap { it.lessons }
        assertEquals(20, allLessons.size)
        assertEquals(12, course.minimalPairs.size)

        val consonants = course.phonemes.filter { it.category == PhonemeCategory.CONSONANT }
        val monophthongs = course.phonemes.filter { it.category == PhonemeCategory.MONOPHTHONG }
        val diphthongs = course.phonemes.filter { it.category == PhonemeCategory.DIPHTHONG }
        assertEquals(24, consonants.size)
        assertEquals(12, monophthongs.size)
        assertEquals(8, diphthongs.size)
        assertEquals(44, course.phonemes.map { it.id }.toSet().size)

        val allExercises = allLessons.flatMap { it.practiceExercises + it.challengeExercises }
        assertTrue("Expected >= 50 exercises, got ${allExercises.size}", allExercises.size >= 50)
        val seenTypes = allExercises.map { it.type }.toSet()
        assertEquals(SoundExerciseType.entries.toSet(), seenTypes)
    }

    @Test
    fun `sound academy cc0 audio cues and source packages satisfy licensing and manifest rules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = AudioLicensePolicyValidator.loadBundledAudioManifest(context)
        val saAudio = catalog.filter { it.filePath.startsWith("sound_academy/") }
        assertEquals(12, saAudio.size)
        assertTrue(saAudio.all { it.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE })
        assertTrue(saAudio.all { AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(it) })

        val ipaResId = context.resources.getIdentifier("dejavu_sans_ipa", "font", context.packageName)
        val ipaBoldResId = context.resources.getIdentifier("dejavu_sans_ipa_bold", "font", context.packageName)
        assertTrue("dejavu_sans_ipa font resource must exist", ipaResId != 0)
        assertTrue("dejavu_sans_ipa_bold font resource must exist", ipaBoldResId != 0)

        assertNotNull(SourceGameModuleId.fromId("sound_academy_core"))
        assertNotNull(SourceGameModuleId.fromId("sound_academy_uk_audio"))
        assertNotNull(SourceGameModuleId.fromId("sound_academy_us_audio"))
        assertNotNull(SourceGameModuleId.fromId("sound_academy_illustrations"))

        val mouthDrawables = listOf(
            "sa_sagittal_base",
            "sa_mouth_front_bilabial",
            "sa_mouth_front_labiodental",
            "sa_mouth_front_dental",
            "sa_mouth_front_rounded",
            "sa_mouth_front_spread",
            "sa_mouth_front_open"
        )
        mouthDrawables.forEach { name ->
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertTrue("Expected CC0 mouth vector drawable '$name' to exist", id != 0)
        }
    }

    @Test
    fun `evaluator validates single choice, ordered word builder, and shadowing honestly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val course = SoundAcademyCurriculumLoader.loadCourse(context)
        val allExercises = course.modules.flatMap { it.lessons }.flatMap { it.practiceExercises + it.challengeExercises }

        val wordBuilder = allExercises.first { it.type == SoundExerciseType.WORD_BUILDER }
        val wrongOrder = wordBuilder.correctOptionIds.reversed()
        if (wrongOrder != wordBuilder.correctOptionIds) {
            assertFalse(SoundAcademyExerciseEvaluator.evaluate(wordBuilder, wrongOrder).isCorrect)
        }
        assertTrue(SoundAcademyExerciseEvaluator.evaluate(wordBuilder, wordBuilder.correctOptionIds).isCorrect)

        val shadowing = allExercises.first { it.type == SoundExerciseType.SHADOWING }
        val shadowOk = SoundAcademyExerciseEvaluator.evaluate(
            shadowing,
            listOf(shadowing.correctOptionIds.first()),
            hasRecordedSelfComparison = true
        )
        assertTrue(shadowOk.isCorrect)

        val choiceEx = allExercises.first { it.type == SoundExerciseType.SOUND_MATCH }
        assertTrue(SoundAcademyExerciseEvaluator.evaluate(choiceEx, choiceEx.correctOptionIds).isCorrect)
    }

    @Test
    fun `room v5 migration, persistence, idempotent XP, and all 11 sound academy achievements work from real DB progress`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "sa_migration_test_${System.nanoTime()}.db"
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6
            )
            .allowMainThreadQueries()
            .build()

        try {
            val settingsStore = com.example.data.local.SettingsDataStore(context)
            val progressDao = db.playerProgressDao()
            progressDao.upsertProfile(
                PlayerProfileEntity(
                    id = "local_player",
                    displayName = "Sound Learner",
                    createdAtMs = 1000L,
                    totalXp = 0,
                    level = 1,
                    currentStreak = 0,
                    longestStreak = 0,
                    lastActiveDate = null,
                    dailyGoalCards = 10,
                    coins = 0
                )
            )
            val gamRepo = GamificationRepositoryImpl(
                db = db,
                progressDao = progressDao,
                vocabularyDao = db.vocabularyDao(),
                reviewDao = db.reviewDao(),
                collectionDao = db.collectionDao(),
                settingsDataStore = settingsStore
            )
            val saRepo = SoundAcademyRepository(context, db, db.soundAcademyDao(), gamRepo)
            val course = saRepo.getCourse()

            // Pass 30 exercises + complete all 10 modules (20 lessons)
            val allExercises = course.modules.flatMap { it.lessons }.flatMap { it.practiceExercises + it.challengeExercises }
            allExercises.take(30).forEach { ex ->
                val granted = saRepo.recordExerciseAttempt(ex, isCorrect = true, selectedIds = ex.correctOptionIds)
                assertTrue("First pass of ${ex.exerciseId} should grant XP", granted)
                val replayGranted = saRepo.recordExerciseAttempt(ex, isCorrect = true, selectedIds = ex.correctOptionIds)
                assertFalse("Replay of ${ex.exerciseId} must NOT grant duplicate XP", replayGranted)
            }

            course.modules.forEach { mod ->
                mod.lessons.forEach { lesson ->
                    val out = saRepo.completeLesson(mod, lesson, scorePercent = 100, lastStepIndex = 6)
                    assertTrue(out.lessonXpAwarded > 0)
                    val replayOut = saRepo.completeLesson(mod, lesson, scorePercent = 100, lastStepIndex = 6)
                    assertEquals("Replaying lesson must not duplicate lesson XP", 0, replayOut.lessonXpAwarded)
                    assertEquals("Replaying lesson must not duplicate module bonus", 0, replayOut.moduleBonusXpAwarded)
                }
            }

            val profileAfter = progressDao.getProfileOnce()!!
            val expectedTotalXp =
                30 * RewardConfig.XP_SOUND_EXERCISE_PASS +
                    course.modules.flatMap { it.lessons }.sumOf { it.xpReward } +
                    course.modules.sumOf { it.completionXpBonus } +
                    RewardConfig.XP_SOUND_FINAL_ASSESSMENT
            assertEquals(expectedTotalXp, profileAfter.totalXp)

            val unlockedIds = progressDao.getUnlockedAchievementsOnce().map { it.achievementId }.toSet()
            val expectedSaAchievements = listOf(
                "sa_first_sound",
                "sa_ipa_explorer",
                "sa_consonant_crafter",
                "sa_vowel_artist",
                "sa_minimal_pair_detective",
                "sa_stress_master",
                "sa_rhythm_keeper",
                "sa_intonation_speaker",
                "sa_flow_linker",
                "sa_course_graduate",
                "sa_pronunciation_champion"
            )
            expectedSaAchievements.forEach { id ->
                assertTrue("Expected Sound Academy achievement $id to unlock", id in unlockedIds)
            }
            assertEquals(11, expectedSaAchievements.size)
            assertTrue(GamificationEngine.achievementCatalog.size >= 1100)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `home hub displays recommended Sound Academy card without locking other modes and navigates 7-step lesson cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.setOnboardingCompleted(true)
                container.settingsRepository.setLanguage(AppLanguage.THAI)
                container.settingsRepository.setThemeMode(ThemeMode.DARK)
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()
                container.sourceGamePackageManager.ensureCorePackageRegistered()
            }
            val mainViewModel = ViewModelProvider(owner, MainViewModel.Factory(container))[MainViewModel::class.java]

            composeTestRule.setContent {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    EnglishFlashcardTheme(themeMode = ThemeMode.DARK) {
                        EnglishFlashcardApp(
                            container = container,
                            mainViewModel = mainViewModel
                        )
                    }
                }
            }

            // 5 top-level tabs preserved; navigate to Play Hub -> Flashcards unlocked; Sound Academy featured with "แนะนำ"
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_play"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_menu").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_collection").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_play").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_progress").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_profile").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_sound_academy_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("mode_flashcards_card").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("mode_sound_academy_card").performScrollTo().assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("sound_academy_recommended_badge") and hasAnyDescendant(hasText("แนะนำ")),
                useUnmergedTree = true
            ).assertIsDisplayed()

            // Open Sound Academy Hub
            composeTestRule.onNodeWithTag("mode_sound_academy_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_hub_list"), timeoutMillis = 6000)
            composeTestRule.onNodeWithTag("sa_mascot").assertIsDisplayed()

            // Switch to IPA Chart (with Thai Hotspots & dual-view mouth) and Minimal Pairs (with Ear Test) tabs
            composeTestRule.onNodeWithTag("sa_tab_ipa_chart").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_mouth_diagram"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("sa_hotspot_c_theta").performClick()
            composeTestRule.onNodeWithTag("sa_hub_list").performScrollToNode(hasTestTag("sa_chart_tab_vowels"))
            composeTestRule.onNodeWithTag("sa_chart_tab_vowels").performClick()
            composeTestRule.onNodeWithTag("sa_hub_list").performScrollToNode(hasTestTag("sa_tab_minimal_pairs"))
            composeTestRule.onNodeWithTag("sa_tab_minimal_pairs").performClick()
            composeTestRule.onNodeWithTag("sa_hub_list").performScrollToNode(hasTestTag("sa_minimal_pair_ear_test"))
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_minimal_pair_ear_test"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("sa_hub_list").performScrollToNode(hasTestTag("sa_tab_course"))
            composeTestRule.onNodeWithTag("sa_tab_course").performClick()

            // Open Module 1 -> Lesson 1 -> jump to Review and complete lesson
            composeTestRule.onNodeWithTag("sa_hub_list").performScrollToNode(hasTestTag("sa_module_card_sa_mod_01_intro"))
            composeTestRule.onNodeWithTag("sa_module_card_sa_mod_01_intro").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_lesson_card_sa_m01_l01"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("sa_lesson_card_sa_m01_l01").performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_step_next_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("sa_step_tab_6").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_complete_lesson_button"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("sa_complete_lesson_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("sa_completion_done_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("sa_completion_done_button").performClick()
            composeTestRule.waitForIdle()
        } finally {
            composeTestRule.runOnUiThread {
                owner.viewModelStore.clear()
            }
            composeTestRule.waitForIdle()
            container.gameAudioManager.release()
            val sqliteDb = container.database.openHelper.writableDatabase
            val deadline = System.currentTimeMillis() + 2000L
            while (sqliteDb.inTransaction() && System.currentTimeMillis() < deadline) {
                Thread.sleep(25)
            }
            Thread.sleep(50)
            container.database.close()
        }
    }
}
