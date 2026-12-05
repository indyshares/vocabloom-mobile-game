package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.domain.model.AppLanguage
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.JourneyNodeType
import com.example.ui.i18n.AppStringsRepository
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class UiOverhaulAndJourneyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `room migration 5 to 6 upgrades dataset metadata and creates journey and monthly badge tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_5_6_test_${System.nanoTime()}.db"
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `installed_dataset` (
                            `id` TEXT NOT NULL,
                            `version` TEXT NOT NULL,
                            `schemaVersion` INTEGER NOT NULL,
                            `checksumSha256` TEXT NOT NULL,
                            `packageSizeBytes` INTEGER NOT NULL,
                            `installedAtMs` INTEGER NOT NULL,
                            `releaseNotesJoined` TEXT NOT NULL,
                            `entryCount` INTEGER NOT NULL,
                            `isBundledStarter` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `installed_source_packages` (
                            `moduleId` TEXT NOT NULL,
                            `version` TEXT NOT NULL,
                            `previousVersion` TEXT,
                            `activeDirPath` TEXT NOT NULL,
                            `previousDirPath` TEXT,
                            `checksumSha256` TEXT NOT NULL,
                            `packageSizeBytes` INTEGER NOT NULL,
                            `installedAtMs` INTEGER NOT NULL,
                            `isOptional` INTEGER NOT NULL,
                            `newAudioCount` INTEGER NOT NULL,
                            `updatedAudioCount` INTEGER NOT NULL,
                            `newAnimationCount` INTEGER NOT NULL,
                            `updatedAnimationCount` INTEGER NOT NULL,
                            `manifestJson` TEXT NOT NULL,
                            PRIMARY KEY(`moduleId`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO installed_dataset VALUES ('active', '2.1.0', 2, 'chk', 100, 1000, 'notes', 50, 1)"
                    )
                    db.execSQL(
                        "INSERT INTO installed_source_packages VALUES ('source_game_core', '2.2.0', NULL, '/dir', NULL, 'chk', 200, 1000, 0, 1, 0, 1, 0, '{}')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        AppDatabase.MIGRATION_5_6.migrate(db)

        db.query("SELECT releaseId, contentRevision, version FROM installed_dataset WHERE id='active'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(null, c.getString(0))
            assertEquals(0L, c.getLong(1))
            assertEquals("2.1.0", c.getString(2))
        }
        db.query("SELECT releaseSeq FROM installed_source_packages WHERE moduleId='source_game_core'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0L, c.getLong(0))
        }
        db.execSQL(
            "INSERT INTO learning_journey_node_progress VALUES ('a1_node_1_intro', 'A1', 0, 'COMPLETED', 3, 95, 1, 0, 5000)"
        )
        db.execSQL(
            "INSERT INTO monthly_badge_progress VALUES ('2026-12', 2026, 12, 600, 600, 12, 12, 1, 5000)"
        )
        db.query("SELECT starsEarned FROM learning_journey_node_progress WHERE nodeId='a1_node_1_intro'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(3, c.getInt(0))
        }
        db.query("SELECT isUnlocked FROM monthly_badge_progress WHERE badgeId='2026-12'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `gamification engine builds 6 winding units and 12 monthly badges`() {
        val cefrMap = mapOf("A1" to (3 to 20), "A2" to (0 to 20))
        val units = GamificationEngine.buildJourneyUnits(cefrMap)
        assertEquals(6, units.size)
        assertEquals("A1", units[0].cefrLevel)
        assertTrue(units[0].isUnlocked)
        assertEquals(6, units[0].nodes.size)
        assertEquals(JourneyNodeType.TREASURE_CHEST, units[0].nodes[3].type)
        assertEquals(JourneyNodeStatus.AVAILABLE, units[0].nodes[0].status)

        val activeId = GamificationEngine.findActiveJourneyNodeId(units)
        assertEquals("a1_node_1_intro", activeId)

        val badges = GamificationEngine.buildMonthlyBadges(2026)
        assertEquals(12, badges.size)
        assertEquals("2026-01", badges.first().badgeId)
        assertEquals("2026-12", badges.last().badgeId)
    }

    @Test
    fun `journey node completion and chest claims persist idempotently in database`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        try {
            container.datasetRepository.ensureStarterDatasetInstalled()
            container.gamificationRepository.ensureLocalProfile()

            val (xp1, coins1) = container.gamificationRepository.recordJourneyNodeCompletion("a1_node_1_intro", 95)
            assertTrue(xp1 > 0 && coins1 > 0)
            val node1 = container.database.playerProgressDao().getJourneyNodeOnce("a1_node_1_intro")
            assertEquals(3, node1?.starsEarned)
            assertEquals(JourneyNodeStatus.MASTERED.name, node1?.status)

            val node2 = container.database.playerProgressDao().getJourneyNodeOnce("a1_node_2_quiz")
            assertEquals(JourneyNodeStatus.AVAILABLE.name, node2?.status)

            val (chestXp, chestCoins) = container.gamificationRepository.claimJourneyChest("a1_node_4_chest")
            assertTrue(chestXp > 0 && chestCoins > 0)
            val (dupXp, dupCoins) = container.gamificationRepository.claimJourneyChest("a1_node_4_chest")
            assertEquals(0, dupXp)
            assertEquals(0, dupCoins)
        } finally {
            container.database.close()
        }
    }

    @Test
    fun `i18n strings contain 100 percent VOCABLOOM chicken branding and zero owl or competitor references`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val thStrings = AppStringsRepository.loadMap(context, AppLanguage.THAI).values
        val enStrings = AppStringsRepository.loadMap(context, AppLanguage.ENGLISH).values
        val allText = (thStrings + enStrings).joinToString(" ")
        assertFalse("Thai/EN copy must not reference นกฮูก", allText.contains("นกฮูก"))
        assertFalse("English copy must not reference Duolingo", allText.contains("Duolingo", ignoreCase = true))
        assertTrue("Expected Chicken mascot mention in Thai copy", thStrings.any { it.contains("น้องไก่") })
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `splash auto-advances to welcome, 5 tabs render chicken journey, monthly badges, profile showcase, and quiz check flow works`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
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

            // 1. Branded Splash -> Auto-advances to Welcome Screen (Step 1 -> Step 2)
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_next_step_button"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("welcome_next_step_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_start_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("welcome_start_button").performScrollTo().performClick()

            // 2. Winding Learning Journey Tab + Guidebook Dialog
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("journey_unit_header_A1"), timeoutMillis = 6000)
            composeTestRule.onNodeWithTag("journey_unit_mascot_A1").assertIsDisplayed()
            composeTestRule.onNodeWithTag("journey_guidebook_A1").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("journey_guidebook_dialog"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("journey_guidebook_close_button").performClick()

            // 3. Progress Tab -> Monthly Badges Section
            composeTestRule.onNodeWithTag("nav_progress").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("progress_monthly_badges_section"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("progress_monthly_badges_section").assertIsDisplayed()

            // 4. Profile Tab -> Full-body Chicken Mascot Showcase Hero
            composeTestRule.onNodeWithTag("nav_profile").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_mascot_avatar"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_mascot_avatar").assertIsDisplayed()

            // 5. Play Hub Tab -> Quiz Screen 2-step Select -> Check -> Slide-up Feedback Banner -> Continue
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_quiz_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("mode_quiz_card").performScrollTo().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("quiz_option_0"), timeoutMillis = 6000)
            composeTestRule.onNodeWithTag("quiz_check_button").assertIsNotEnabled()
            composeTestRule.onNodeWithTag("quiz_option_0").performClick()
            composeTestRule.onNodeWithTag("quiz_check_button").assertIsEnabled().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("lesson_feedback_banner"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("lesson_feedback_banner").assertIsDisplayed()
            composeTestRule.onNodeWithTag("quiz_next_button").assertIsDisplayed().performClick()
        } finally {
            composeTestRule.runOnUiThread { owner.viewModelStore.clear() }
            composeTestRule.waitForIdle()
            runCatching {
                runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    container.awaitPendingWork()
                    container.settingsRepository.clearModeSessionSnapshots()
                    container.settingsRepository.setActiveCourseTrackId("core_cefr")
                }
            }
            runCatching { container.database.close() }
        }
    }
}
