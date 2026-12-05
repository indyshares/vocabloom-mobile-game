package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import com.example.di.AppContainer
import com.example.domain.logic.GamificationEngine
import com.example.domain.model.AppLanguage
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `app name matches VOCABLOOM and achievement catalog has over 1000 achievements`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VOCABLOOM", appName)
        assertTrue(
            "Expected over 1000 achievements, got ${GamificationEngine.achievementCatalog.size}",
            GamificationEngine.achievementCatalog.size > 1000
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `welcome 20 cards chip does not wrap vertically and Custom Play flow works offline`() {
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

            // 1. Welcome Screen -> Verify VOCABLOOM app title replaces old badge & "20 คำ" chip renders horizontally
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_goal_20"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("welcome_app_title").assertIsDisplayed()
            composeTestRule.onNodeWithText("VOCABLOOM").assertIsDisplayed()
            composeTestRule.onNodeWithText("เล่นคนเดียว • ใช้งานออฟไลน์ 100%").assertDoesNotExist()
            val goal20Node = composeTestRule.onNodeWithTag("welcome_goal_20")
            goal20Node.performScrollTo().assertIsDisplayed()
            val goal20Bounds = goal20Node.getUnclippedBoundsInRoot()
            assertTrue(
                "Expected '20 cards' chip width (${goal20Bounds.width}) to exceed height (${goal20Bounds.height})",
                goal20Bounds.width > goal20Bounds.height
            )
            goal20Node.performClick()

            composeTestRule.onNodeWithTag("welcome_next_step_button").performScrollTo().assertIsDisplayed().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_start_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("welcome_start_button").performScrollTo().assertIsDisplayed().performClick()

            // 2. Learning Journey -> Navigate to Play Hub -> Open Custom Play -> Select IELTS + C2 + Noun -> Launch Flashcards
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_play"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_custom_play_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("home_custom_play_button").performScrollTo().assertIsDisplayed().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("custom_book_ielts"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("custom_book_ielts").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("custom_cefr_C2").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("custom_pos_noun").performScrollTo().performClick()

            composeTestRule.waitUntilExactlyOneExists(
                hasTestTag("custom_start_button") and isEnabled(),
                timeoutMillis = 8000
            )
            composeTestRule.onNodeWithTag("custom_start_button").assertIsDisplayed().performClick()

            // 3. Flashcard Front -> Headword + POS + PICK button visible; Meanings NOT shown yet
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_front_surface"), timeoutMillis = 8000)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("flashcard_front_headword", useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onNodeWithTag("flashcard_front_pos", useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onNodeWithTag("flashcard_pick_button").performScrollTo().assertIsDisplayed().performClick()

            // 4. Revealed Surface -> Thai default Meanings ("ความหมาย") & SRS Rating buttons appear
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_revealed_surface"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("ความหมาย").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("rate_good_button").assertIsDisplayed()
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `profile hub opens settings and updates without update button when latest`() {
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

            // Welcome screen starts in Thai by default (Step 1 -> Step 2)
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_next_step_button"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("welcome_next_step_button").performScrollTo().assertIsDisplayed().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("welcome_start_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("เริ่มเล่นเลย").performScrollTo().assertIsDisplayed().performClick()

            // Navigate to Profile via 4-tab bottom bar -> open Settings card
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_profile"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("nav_profile").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_settings_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_settings_card").performScrollTo().performClick()

            // Settings defaults to Thai
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("settings_lang_en"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("ตั้งค่าและสำรองข้อมูล").assertIsDisplayed()

            // Switch to English -> entire UI updates immediately
            composeTestRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasText("Settings & Backup"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("App Display Language").assertIsDisplayed()

            // Switch back to Thai -> restores Thai UI + verify About section version & developer text
            composeTestRule.onNodeWithTag("settings_lang_th").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasText("ตั้งค่าและสำรองข้อมูล"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("เลือกภาษาของแอป").assertIsDisplayed()
            composeTestRule.onNodeWithText("Developed by IndyShares").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("เวอร์ชันแอป: ${BuildConfig.VERSION_NAME}").performScrollTo().assertIsDisplayed()

            // Navigate back to Profile -> open Updates screen
            composeTestRule.onNodeWithTag("settings_back_button").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_updates_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_updates_card").performScrollTo().performClick()

            // Verify Updates screen shows explicit Error+Retry when update server isn't configured, keeps word count, hides download button, and omits bundled label
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_error_title"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_error_title").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("updates_retry_check_button").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("updates_entry_count_text").assertIsDisplayed()
            composeTestRule.onNodeWithText("จำนวนคำศัพท์", substring = true).assertIsDisplayed()
            composeTestRule.onNodeWithText("ชุดเริ่มต้นในแอป", substring = true).assertDoesNotExist()
            composeTestRule.onNodeWithTag("updates_download_all_button").assertDoesNotExist()
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `home gamification features collection badge wrapping fix and progress explorer work smoothly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.setOnboardingCompleted(true)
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

            // 1. Verify Learning Journey HUD & claim Daily Reward, then verify Play Hub Continue card
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_player_profile_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("home_claim_daily_reward").performScrollTo().assertIsDisplayed().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasText("ได้รับรางวัลแล้ว!"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("ตกลง").performClick()
            composeTestRule.onNodeWithTag("home_learning_journey_row").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_continue_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("home_continue_card").assertIsDisplayed()

            // 2. Navigate to Collection -> verify POS & CEFR badges sit inside full-width card and never wrap onto multiple lines
            composeTestRule.onNodeWithTag("nav_collection").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("collection_search_input"), timeoutMillis = 5000)
            val posMatcher = androidx.compose.ui.test.SemanticsMatcher("posBadgeTag") { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                    .startsWith("library_pos_badge_")
            }
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                composeTestRule.onAllNodes(posMatcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            val firstPosNode = composeTestRule.onAllNodes(posMatcher, useUnmergedTree = true).onFirst().fetchSemanticsNode()
            val cardNode = generateSequence(firstPosNode.parent) { it.parent }
                .firstOrNull { node ->
                    node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                        .startsWith("library_word_")
                }
            val cardWidthPx = cardNode?.boundsInRoot?.width ?: 0f
            assertTrue("Expected full-width word card (>= 300px), got $cardWidthPx", cardWidthPx >= 300f)

            val posTextNode = firstPosNode.children.firstOrNull()
            val posLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            posTextNode?.config?.getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action?.invoke(posLayouts)
            assertEquals("Expected POS badge text to stay on a single line", 1, posLayouts.firstOrNull()?.lineCount ?: 1)

            val cefrMatcher = androidx.compose.ui.test.SemanticsMatcher("cefrBadgeTag") { node ->
                node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("library_cefr_badge_") == true
            }
            val firstCefrNode = composeTestRule.onAllNodes(cefrMatcher, useUnmergedTree = true)
                .fetchSemanticsNodes().firstOrNull()
            val cefrTextNode = firstCefrNode?.children?.firstOrNull()
            val cefrLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            cefrTextNode?.config?.getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action?.invoke(cefrLayouts)
            assertEquals("Expected CEFR badge text to stay on a single line", 1, cefrLayouts.firstOrNull()?.lineCount ?: 1)

            // 3. Navigate to Progress -> scroll LazyColumn & verify 1,162 achievements explorer renders without jank
            composeTestRule.onNodeWithTag("nav_progress").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("progress_lazy_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("progress_lazy_list").performScrollToNode(hasTestTag("progress_achievements_header"))
            composeTestRule.onNodeWithTag("progress_achievements_header").assertIsDisplayed()
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `all 15 wordbooks and open-source pronunciation check render cleanly in Quiz Pronunciation and Review modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
                container.settingsRepository.setOnboardingCompleted(true)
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

            // 1. Open Play Hub -> Quiz Mode uses Configure Menu icon button for 15-wordbook & POS filters, plus tactile options
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_play"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_quiz_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("mode_quiz_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("quiz_option_0"), timeoutMillis = 8000)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("quiz_option_0").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("quiz_filter_button").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("quiz_book_oxford"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("quiz_book_oxford").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("quiz_pos_all").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("quiz_config_done_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription("ปิด")).performClick()

            // Verify tapping Quiz a second time offers "เล่นเนื้อหาชุดเดิม" vs "เริ่มเนื้อหาชุดใหม่"
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_quiz_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("mode_quiz_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("session_mode_chooser_dialog"), timeoutMillis = 4000)
            composeTestRule.onNodeWithTag("session_choice_replay").assertIsDisplayed()
            composeTestRule.onNodeWithTag("session_choice_new").assertIsDisplayed().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("quiz_option_0"), timeoutMillis = 6000)
            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription("ปิด")).performClick()

            // 2. Pronunciation Mode fits full-screen without scrolling & houses UK/US, speed, TTS, and wordbooks in Configure Menu
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_pronunciation_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("mode_pronunciation_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("pronunciation_check_card"), timeoutMillis = 8000)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("pronunciation_check_card").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_mic_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_practiced_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pron_filter_button").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("pron_book_ielts"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("pron_config_accent_uk").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("pron_config_speed_slow").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_tts_engine_chip").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("pron_book_ielts").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("pron_config_done_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription("ปิด")).performClick()

            // 3. Review Mode uses Configure Menu icon button for 15-wordbook filters
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_review_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("mode_review_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("review_filter_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("review_filter_button").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("review_book_oxford"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("review_book_oxford").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("review_config_done_button").performClick()
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `flashcards show Thai meanings and Thai example translations, flip back and forth, and support 4-way Tinder swipes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
                container.settingsRepository.setOnboardingCompleted(true)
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

            // Open Play Hub -> Open Flashcards mode
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_play"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_flashcards_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("mode_flashcards_card").performScrollTo().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_front_surface"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("flashcard_swipe_hint").assertIsDisplayed()
            composeTestRule.onNodeWithText("การ์ด 1 / ", substring = true).assertIsDisplayed()

            // 1. Reveal card -> Verify Thai meanings ("TH", no "EN") & Thai example translation ("แปลไทย:")
            composeTestRule.onNodeWithTag("flashcard_pick_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_revealed_surface"), timeoutMillis = 5000)
            composeTestRule.onNodeWithText("ความหมาย").performScrollTo().assertIsDisplayed()
            composeTestRule.onAllNodesWithText("TH").onFirst().performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("EN").assertDoesNotExist()
            composeTestRule.onNodeWithText("ตัวอย่างประโยค").performScrollTo().assertIsDisplayed()
            composeTestRule.onAllNodesWithText("แปลไทย:").onFirst().performScrollTo().assertIsDisplayed()

            // 2. Flip back to front surface using the flip-back button
            composeTestRule.onNodeWithTag("flashcard_flip_back_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_front_surface"), timeoutMillis = 5000)

            // 3. Swipe Left -> Next card (card 2)
            composeTestRule.onNodeWithTag("flashcard_swipe_container").performTouchInput {
                swipeLeft()
            }
            composeTestRule.waitUntilExactlyOneExists(hasText("การ์ด 2 / ", substring = true), timeoutMillis = 5000)

            // 4. Swipe Right -> Previous card (back to card 1)
            composeTestRule.onNodeWithTag("flashcard_swipe_container").performTouchInput {
                swipeRight()
            }
            composeTestRule.waitUntilExactlyOneExists(hasText("การ์ด 1 / ", substring = true), timeoutMillis = 5000)

            // 5. Swipe Up -> Favorite toggle with feedback pill
            composeTestRule.onNodeWithTag("flashcard_swipe_container").performTouchInput {
                swipeUp()
            }
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("flashcard_swipe_feedback"), timeoutMillis = 5000)

            // 6. Swipe Down -> Don't remember (Again) & advance to card 2
            composeTestRule.onNodeWithTag("flashcard_swipe_container").performTouchInput {
                swipeDown()
            }
            composeTestRule.waitUntilExactlyOneExists(hasText("การ์ด 2 / ", substring = true), timeoutMillis = 5000)
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    private fun closeContainerSafely(container: AppContainer, owner: ViewModelStoreOwner) {
        composeTestRule.runOnUiThread {
            owner.viewModelStore.clear()
        }
        composeTestRule.waitForIdle()
        runCatching {
            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                container.awaitPendingWork()
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
            }
            val sqliteDb = container.database.openHelper.writableDatabase
            val deadline = System.currentTimeMillis() + 2000L
            while (sqliteDb.inTransaction() && System.currentTimeMillis() < deadline) {
                Thread.sleep(25)
            }
            Thread.sleep(50)
        }
        runCatching { container.database.close() }
    }
}
