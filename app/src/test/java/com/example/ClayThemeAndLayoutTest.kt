package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import com.example.di.AppContainer
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.ClayTheme
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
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
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class ClayThemeAndLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `clay theme provides distinct dual light and dark color palettes`() {
        var lightIsDark: Boolean? = null
        var darkIsDark: Boolean? = null
        var lightBg: Long? = null
        var darkBg: Long? = null

        composeTestRule.setContent {
            EnglishFlashcardTheme(themeMode = ThemeMode.LIGHT) {
                lightIsDark = ClayTheme.colors.isDark
                lightBg = ClayTheme.colors.background.value.toLong()
            }
            EnglishFlashcardTheme(themeMode = ThemeMode.DARK) {
                darkIsDark = ClayTheme.colors.isDark
                darkBg = ClayTheme.colors.background.value.toLong()
            }
        }
        composeTestRule.waitForIdle()

        assertFalse("Light theme must have isDark=false", lightIsDark == true)
        assertTrue("Dark theme must have isDark=true", darkIsDark == true)
        assertTrue("Light and Dark backgrounds must differ", lightBg != darkBg)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `theme switching in Settings persists Light and Dark modes and updates ClayTheme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.setOnboardingCompleted(true)
                container.settingsRepository.setLanguage(AppLanguage.THAI)
                container.settingsRepository.setThemeMode(ThemeMode.LIGHT)
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()
            }
            val mainViewModel = ViewModelProvider(owner, MainViewModel.Factory(container))[MainViewModel::class.java]

            var activeIsDark: Boolean? = null
            composeTestRule.setContent {
                val homeState by mainViewModel.homeState.collectAsStateWithLifecycle()
                EnglishFlashcardTheme(themeMode = homeState.settings.themeMode) {
                    val isDarkNow = ClayTheme.colors.isDark
                    SideEffect {
                        activeIsDark = isDarkNow
                    }
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        EnglishFlashcardApp(
                            container = container,
                            mainViewModel = mainViewModel
                        )
                    }
                }
            }

            // Navigate Home -> Profile -> Settings
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_player_profile_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_profile").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_settings_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_settings_card").performScrollTo().performClick()

            // Switch to Dark theme
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("theme_chip_dark"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("theme_chip_dark").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                Thread.sleep(20)
                composeTestRule.waitForIdle()
                activeIsDark == true
            }

            val persistedDark = runBlocking { container.settingsRepository.settings.first().themeMode }
            assertEquals(ThemeMode.DARK, persistedDark)
            assertTrue("Expected ClayTheme to switch to Dark mode", activeIsDark == true)

            // Switch back to Light theme
            composeTestRule.onNodeWithTag("theme_chip_light").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                Thread.sleep(20)
                composeTestRule.waitForIdle()
                activeIsDark == false
            }

            val persistedLight = runBlocking { container.settingsRepository.settings.first().themeMode }
            assertEquals(ThemeMode.LIGHT, persistedLight)
            assertFalse("Expected ClayTheme to switch back to Light mode", activeIsDark == true)
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `compact viewport keeps Pronunciation zero-scroll with 48dp Vosk button and keeps Collection badges single-line`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
                container.settingsRepository.setOnboardingCompleted(true)
                container.settingsRepository.setLanguage(AppLanguage.THAI)
                container.settingsRepository.setThemeMode(ThemeMode.DARK)
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.gamificationRepository.ensureLocalProfile()
            }
            val mainViewModel = ViewModelProvider(owner, MainViewModel.Factory(container))[MainViewModel::class.java]

            composeTestRule.setContent {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    EnglishFlashcardApp(
                        container = container,
                        mainViewModel = mainViewModel
                    )
                }
            }

            // 0. Daily reward card & claim button remain compact before claiming on 360dp width
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_claim_daily_reward"), timeoutMillis = 8000)
            val dailyRewardCard = composeTestRule.onNodeWithTag("home_daily_reward_card").performScrollTo()
            val dailyRewardBounds = dailyRewardCard.getUnclippedBoundsInRoot()
            val claimBtnBounds = composeTestRule.onNodeWithTag("home_claim_daily_reward").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected unclaimed daily reward card height <= 140.dp, got ${dailyRewardBounds.height}",
                dailyRewardBounds.height <= 140.dp
            )
            assertTrue(
                "Expected claim daily reward button width < 160.dp, got ${claimBtnBounds.width}",
                claimBtnBounds.width < 160.dp
            )

            // 1. Navigate to Play Hub -> Pronunciation screen on compact 360x640 screen without vertical scroll
            composeTestRule.onNodeWithTag("nav_play").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("mode_pronunciation_card"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("mode_pronunciation_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("pronunciation_check_card"), timeoutMillis = 8000)
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("pron_play_word_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_check_card").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_mic_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pronunciation_practiced_button").assertIsDisplayed()

            val voskBounds = composeTestRule.onNodeWithTag("pronunciation_download_vosk_button").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected Vosk download button min height >= 48.dp, got ${voskBounds.height}",
                voskBounds.height >= 48.dp
            )

            // Back to Home
            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription("ปิด")).performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("home_continue_card"), timeoutMillis = 5000)

            // 2. Collection screen badges stay single-line on compact 360dp width
            composeTestRule.onNodeWithTag("nav_collection").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("collection_search_input"), timeoutMillis = 5000)
            val posMatcher = SemanticsMatcher("posBadgeTag") { node ->
                node.config.getOrElse(SemanticsProperties.TestTag) { "" }.startsWith("library_pos_badge_")
            }
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                composeTestRule.onAllNodes(posMatcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            val firstPosNode = composeTestRule.onAllNodes(posMatcher, useUnmergedTree = true).onFirst().fetchSemanticsNode()
            val posTextNode = firstPosNode.children.firstOrNull()
            val posLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            posTextNode?.config?.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(posLayouts)
            assertEquals("Expected POS badge text to remain 1 line on compact 360dp width", 1, posLayouts.firstOrNull()?.lineCount ?: 1)
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `updates screen requests device storage permission and persists grant`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val owner = createTestOwner()
        try {
            runBlocking {
                container.settingsRepository.setOnboardingCompleted(true)
                container.settingsRepository.setLanguage(AppLanguage.THAI)
                container.settingsRepository.setDeviceStoragePermission(false, null)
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

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_profile"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_profile").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_updates_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_updates_card").performScrollTo().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_storage_permission_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_request_storage_button").performScrollTo().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_storage_permission_dialog"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_storage_allow_button").assertIsDisplayed().performClick()

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_change_storage_button"), timeoutMillis = 5000)
            val granted = runBlocking { container.settingsRepository.settings.first().deviceStorageGranted }
            assertTrue("Expected deviceStorageGranted to persist as true", granted)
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
            runBlocking {
                container.settingsRepository.clearModeSessionSnapshots()
                container.settingsRepository.setActiveCourseTrackId("core_cefr")
            }
        }
        val sqliteDb = container.database.openHelper.writableDatabase
        val deadline = System.currentTimeMillis() + 2000L
        while (sqliteDb.inTransaction() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
        }
        Thread.sleep(50)
        container.database.close()
    }
}
