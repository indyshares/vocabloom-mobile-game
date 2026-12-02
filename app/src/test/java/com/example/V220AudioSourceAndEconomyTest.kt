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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.AudioLicensePolicyValidator
import com.example.data.local.AppDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.remote.SupabaseContentService
import com.example.data.repository.EconomyAndCosmeticRepository
import com.example.data.repository.RewardValidationService
import com.example.data.repository.SourceGamePackageManager
import com.example.di.AppContainer
import com.example.domain.logic.DatasetValidator
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AudioAssetMetadata
import com.example.domain.model.AudioChannel
import com.example.domain.model.AudioLicenseStatus
import com.example.domain.model.ContentModuleManifest
import com.example.domain.model.PlayerRank
import com.example.domain.model.ShopPurchaseResult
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
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class V220AudioSourceAndEconomyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTestOwner(): ViewModelStoreOwner {
        val store = ViewModelStore()
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    @Test
    fun `audio license policy loads bundled CC0 assets and rejects NC ND unlicensed audio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundled = AudioLicensePolicyValidator.loadBundledAudioManifest(context)
        assertTrue("Expected bundled CC0 audio catalog to be non-empty", bundled.isNotEmpty())
        assertTrue(
            "All bundled audio assets must satisfy permissive license policy",
            bundled.all { AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(it) }
        )

        val validSample = bundled.first()
        assertEquals(AudioLicenseStatus.VERIFIED_PERMISSIVE, AudioLicensePolicyValidator.evaluatePolicy(validSample))

        val ncRejected = validSample.copy(licenseId = "CC BY-NC 4.0", licenseName = "CC BY-NC")
        assertEquals(AudioLicenseStatus.REJECTED_RESTRICTIVE, AudioLicensePolicyValidator.evaluatePolicy(ncRejected))
        assertFalse(AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(ncRejected))

        val ndRejected = validSample.copy(licenseId = "CC BY-ND 4.0", licenseName = "CC BY-ND")
        assertEquals(AudioLicenseStatus.REJECTED_RESTRICTIVE, AudioLicensePolicyValidator.evaluatePolicy(ndRejected))

        val noCommercialRejected = validSample.copy(commercialUseAllowed = false)
        assertEquals(AudioLicenseStatus.REJECTED_RESTRICTIVE, AudioLicensePolicyValidator.evaluatePolicy(noCommercialRejected))

        val missingAttribution = validSample.copy(attributionText = "")
        assertEquals(AudioLicenseStatus.REJECTED_MISSING_METADATA, AudioLicensePolicyValidator.evaluatePolicy(missingAttribution))
    }

    @Test
    fun `audio manager respects mute, channel switches, and TTS ducking`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        try {
            runBlocking {
                container.settingsRepository.setMuteAllAudio(false)
                container.settingsRepository.setBgmEnabled(true)
                container.settingsRepository.setBgmVolume(0.5f)
                container.settingsRepository.setMasterVolume(1.0f)
                container.settingsRepository.setUiSfxEnabled(true)
                container.settingsRepository.setUiSfxVolume(0.8f)
                container.settingsRepository.setActiveAmbientSound(AmbientSoundId.FOREST_BREEZE)
                container.settingsRepository.setAmbientAudioEnabled(true)
                container.settingsRepository.setAmbientVolume(0.5f)
            }
            val deadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < deadline &&
                kotlin.math.abs(container.gameAudioManager.effectiveChannelVolume(AudioChannel.BGM) - 0.5f) > 0.02f
            ) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }

            val baseBgm = container.gameAudioManager.effectiveChannelVolume(AudioChannel.BGM)
            val baseUi = container.gameAudioManager.effectiveChannelVolume(AudioChannel.UI_SFX)
            val baseAmb = container.gameAudioManager.effectiveChannelVolume(AudioChannel.AMBIENT)
            assertEquals(0.5f, baseBgm, 0.02f)
            assertEquals(0.8f, baseUi, 0.02f)
            assertEquals(0.5f, baseAmb, 0.02f)

            // TTS active -> ducks BGM and Ambient to 0.18x, leaves UI SFX unchanged
            container.gameAudioManager.beginSpeechInteraction("tts_1", requiresMicPause = false)
            assertEquals(0.5f * 0.18f, container.gameAudioManager.effectiveChannelVolume(AudioChannel.BGM), 0.02f)
            assertEquals(0.5f * 0.18f, container.gameAudioManager.effectiveChannelVolume(AudioChannel.AMBIENT), 0.02f)
            assertEquals(0.8f, container.gameAudioManager.effectiveChannelVolume(AudioChannel.UI_SFX), 0.02f)
            container.gameAudioManager.endSpeechInteraction("tts_1")

            runBlocking {
                container.settingsRepository.setMuteAllAudio(true)
            }
            val muteDeadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < muteDeadline &&
                container.gameAudioManager.effectiveChannelVolume(AudioChannel.BGM) > 0.001f
            ) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }
            assertEquals(0f, container.gameAudioManager.effectiveChannelVolume(AudioChannel.BGM), 0.001f)
            assertEquals(0f, container.gameAudioManager.effectiveChannelVolume(AudioChannel.UI_SFX), 0.001f)
        } finally {
            container.gameAudioManager.release()
            container.database.close()
        }
    }

    @Test
    fun `source game package manager verifies checksums, supports rollback, and protects core removal`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsStore = com.example.data.local.SettingsDataStore(context)
        val manager = SourceGamePackageManager(
            context = context,
            db = db,
            sourceGameDao = db.sourceGameDao(),
            remoteService = SupabaseContentService(),
            settingsStore = settingsStore
        )
        val tempDir = File(context.filesDir, "test_pkg_zips_${System.nanoTime()}").apply { mkdirs() }
        try {
            manager.ensureCorePackageRegistered()
            val core = db.sourceGameDao().getPackage(SourceGameModuleId.CORE.id)
            assertNotNull("Core package must be registered", core)

            // Core cannot be removed
            val removeCore = manager.removeOptionalModule(SourceGameModuleId.CORE.id)
            assertTrue("Core removal must fail", removeCore.isFailure)

            // Create valid zip v2.3.0 and v2.4.0 for source_game_cosmetics
            val zip230 = createTestZip(File(tempDir, "cos_230.zip"), "cosmetics/hat.txt" to "v230")
            val sha230 = DatasetValidator.computeSha256(zip230)
            val m230 = ContentModuleManifest(
                moduleId = SourceGameModuleId.COSMETICS.id,
                nameTh = "คอสเมติก",
                nameEn = "Cosmetics",
                version = "2.3.0",
                packageSizeBytes = zip230.length(),
                sha256 = sha230,
                isOptional = true,
                newAnimationCount = 4
            )

            // Wrong checksum must fail cleanly
            val badResult = manager.verifyAndInstallPackageFile(zip230, m230.copy(sha256 = "0000badchecksum"))
            assertTrue("Mismatched SHA-256 must fail", badResult.isFailure)

            // Valid v2.3.0 install succeeds
            val install230 = manager.verifyAndInstallPackageFile(zip230, m230)
            assertTrue("Valid v2.3.0 package must install", install230.isSuccess)

            // Upgrade to v2.4.0 -> keeps v2.3.0 for rollback
            val zip240 = createTestZip(File(tempDir, "cos_240.zip"), "cosmetics/hat.txt" to "v240")
            val sha240 = DatasetValidator.computeSha256(zip240)
            val m240 = m230.copy(version = "2.4.0", packageSizeBytes = zip240.length(), sha256 = sha240)
            val install240 = manager.verifyAndInstallPackageFile(zip240, m240)
            assertTrue("Valid v2.4.0 package must install", install240.isSuccess)
            val installed240 = install240.getOrThrow()
            assertEquals("2.4.0", installed240.version)
            assertEquals("2.3.0", installed240.previousVersion)

            // Rollback restores v2.3.0
            val rollbackRes = manager.rollbackModule(SourceGameModuleId.COSMETICS.id)
            assertTrue("Rollback must succeed", rollbackRes.isSuccess)
            assertEquals("2.3.0", rollbackRes.getOrThrow().version)
            val markerFile = File(rollbackRes.getOrThrow().activeDirPath, "cosmetics/hat.txt")
            assertEquals("v230", markerFile.readText())

            // Remove optional module succeeds & logs REMOVED
            val removeOpt = manager.removeOptionalModule(SourceGameModuleId.COSMETICS.id)
            assertTrue("Optional module removal must succeed", removeOpt.isSuccess)
            val history = manager.observeUpdateHistory().first()
            assertTrue(history.any { it.packageId == SourceGameModuleId.COSMETICS.id && it.status == "ROLLED_BACK" })
            assertTrue(history.any { it.packageId == SourceGameModuleId.COSMETICS.id && it.status == "REMOVED" })
        } finally {
            tempDir.deleteRecursively()
            File(context.filesDir, "source_game/${SourceGameModuleId.COSMETICS.id}").deleteRecursively()
            db.close()
        }
    }

    @Test
    fun `level 1 to 100 progression, 1200 cosmetic shop transactions, and daily 250 coin cap work reliably`() = runBlocking {
        // 1. Level 1..100 & 7 PlayerRanks
        val maxXpNeeded = (1 until GamificationEngine.MAX_LEVEL).sumOf { GamificationEngine.xpRequiredForLevel(it) }
        val maxInfo = GamificationEngine.computeLevelInfo(maxXpNeeded + 500)
        assertEquals(100, maxInfo.level)
        assertEquals(PlayerRank.WORD_SOVEREIGN, PlayerRank.forLevel(100))
        assertEquals(7, PlayerRank.entries.size)
        val milestones = GamificationEngine.buildLevelMilestones()
        assertEquals(100, milestones.last().level)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsStore = com.example.data.local.SettingsDataStore(context)
        val economyDao = db.economyAndCosmeticDao()
        val progressDao = db.playerProgressDao()
        val repo = EconomyAndCosmeticRepository(context, db, progressDao, economyDao, settingsStore)
        val validator = RewardValidationService(economyDao)

        try {
            // 2. Load 1,200+ cosmetics & starters
            repo.ensureCatalogAndStartersLoaded()
            val catalog = repo.getCatalogSnapshot()
            assertTrue("Expected at least 1200 cosmetic items, got ${catalog.size}", catalog.size >= 1200)

            val paidItem = catalog.filter { it.priceCoins > 0 && it.unlockLevel <= 1 }
                .minBy { it.priceCoins }
            val highLevelItem = catalog.first { it.unlockLevel >= 50 }
            val expensiveItem = catalog.filter { it.unlockLevel <= 1 }
                .maxBy { it.priceCoins }
            val startingCoins = paidItem.priceCoins + 10
            assertTrue("Expected expensive item to cost more than starting coins", expensiveItem.priceCoins > startingCoins)

            // Seed player at Lv.1 with enough coins for paidItem, not enough for expensiveItem
            progressDao.upsertProfile(
                PlayerProfileEntity(
                    id = "local_player",
                    displayName = "Tester",
                    createdAtMs = 1000L,
                    totalXp = 0,
                    level = 1,
                    currentStreak = 1,
                    longestStreak = 1,
                    lastActiveDate = null,
                    dailyGoalCards = 10,
                    coins = startingCoins
                )
            )

            // Insufficient level check
            val levelFail = repo.purchaseCosmetic(highLevelItem.itemId)
            assertTrue(levelFail is ShopPurchaseResult.Failure)

            // Insufficient coins check
            val coinFail = repo.purchaseCosmetic(expensiveItem.itemId)
            assertTrue(coinFail is ShopPurchaseResult.Failure)

            // Successful purchase deducts coins & prevents duplicate purchase
            val buyOk = repo.purchaseCosmetic(paidItem.itemId)
            assertTrue("Purchase should succeed: $buyOk", buyOk is ShopPurchaseResult.Success)
            assertEquals(startingCoins - paidItem.priceCoins, progressDao.getProfileOnce()!!.coins)

            val dupBuy = repo.purchaseCosmetic(paidItem.itemId)
            assertTrue("Duplicate purchase must be blocked", dupBuy is ShopPurchaseResult.Failure)

            // 3. Anti-farming idempotency, 5-min cooldown, and 250 daily Bangkok coin cap
            val baseTime = 1_764_300_000_000L
            val firstGrant = validator.validateAndRecordRegularActivity(
                eventId = "evt_1",
                activityType = "QUIZ_ANSWER",
                sourceId = "word_alpha",
                baseXp = 12,
                baseCoins = 100,
                nowMs = baseTime
            )
            assertEquals("APPROVED", firstGrant.status)
            assertEquals(100, firstGrant.coinsAwarded)

            // Duplicate eventId rejected
            val dupGrant = validator.validateAndRecordRegularActivity(
                eventId = "evt_1",
                activityType = "QUIZ_ANSWER",
                sourceId = "word_alpha",
                baseXp = 12,
                baseCoins = 100,
                nowMs = baseTime + 10_000L
            )
            assertEquals("REJECTED_DUPLICATE", dupGrant.status)
            assertEquals(0, dupGrant.coinsAwarded)

            // Within 5 min cooldown on same item -> practice XP only, 0 coins
            val cooldownGrant = validator.validateAndRecordRegularActivity(
                eventId = "evt_2",
                activityType = "QUIZ_ANSWER",
                sourceId = "word_alpha",
                baseXp = 12,
                baseCoins = 100,
                nowMs = baseTime + 60_000L
            )
            assertEquals(0, cooldownGrant.coinsAwarded)
            assertTrue(cooldownGrant.xpAwarded > 0)

            // Fill remaining daily cap (100 + 200 -> clamped to 150 -> total 250)
            val capGrant = validator.validateAndRecordRegularActivity(
                eventId = "evt_3",
                activityType = "QUIZ_ANSWER",
                sourceId = "word_beta",
                baseXp = 12,
                baseCoins = 200,
                nowMs = baseTime + 10_000L
            )
            assertEquals(150, capGrant.coinsAwarded)
            assertEquals(250, capGrant.dailyCoinsEarnedToday)

            // Next regular reward hits 250 daily cap -> CAPPED with 0 coins
            val overCapGrant = validator.validateAndRecordRegularActivity(
                eventId = "evt_4",
                activityType = "QUIZ_ANSWER",
                sourceId = "word_gamma",
                baseXp = 12,
                baseCoins = 20,
                nowMs = baseTime + 20_000L
            )
            assertEquals("CAPPED", overCapGrant.status)
            assertEquals(0, overCapGrant.coinsAwarded)
        } finally {
            db.close()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `v220 profile screens, shop, wardrobe, levels, missions ledger, audio credits, asset manager, update history, and mixer navigate cleanly`() {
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
                container.sourceGamePackageManager.ensureCorePackageRegistered()
                container.economyAndCosmeticRepository.ensureCatalogAndStartersLoaded()
            }
            val mainViewModel = ViewModelProvider(owner, MainViewModel.Factory(container))[MainViewModel::class.java]

            composeTestRule.setContent {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    EnglishFlashcardTheme(themeMode = ThemeMode.LIGHT) {
                        EnglishFlashcardApp(
                            container = container,
                            mainViewModel = mainViewModel
                        )
                    }
                }
            }

            // Home -> Profile
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("nav_profile"), timeoutMillis = 8000)
            composeTestRule.onNodeWithTag("nav_profile").performClick()

            // 1. Cosmetic Shop
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_shop_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_shop_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("shop_items_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("shop_items_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("shop_back_button").performClick()

            // 2. Wardrobe & Mascot Poses
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_wardrobe_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_wardrobe_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("wardrobe_mascot_stage"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("wardrobe_mascot_stage").assertIsDisplayed()
            composeTestRule.onNodeWithTag("mascot_pose_CELEBRATE").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("wardrobe_back_button").performClick()

            // 3. Levels 1..100 & 7 Ranks
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_levels_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_levels_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("levels_milestone_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("levels_milestone_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("levels_back_button").performClick()

            // 4. Missions & Reward Ledger
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_missions_ledger_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_missions_ledger_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("tab_ledger"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("tab_ledger").performClick()
            composeTestRule.onNodeWithTag("missions_ledger_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("missions_ledger_back_button").performClick()

            // 5. Audio Credits
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_audio_credits_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_audio_credits_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("audio_credits_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("audio_credits_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("audio_credits_back_button").performClick()

            // 6. Asset Manager
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_asset_manager_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_asset_manager_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("asset_manager_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("asset_manager_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("asset_manager_back_button").performClick()

            // 7. Unified Updates & Update History
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_updates_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_updates_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_source_section"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_history_button").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("update_history_list"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("update_history_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("update_history_back_button").performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_back_button"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_back_button").performClick()

            // 8. Settings Audio Mixer & Motion Quality
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("profile_settings_card"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("profile_settings_card").performScrollTo().performClick()
            composeTestRule.waitUntilExactlyOneExists(hasTestTag("settings_mute_all_switch"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("motion_chip_reduce_motion").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("settings_mute_all_switch").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        } finally {
            closeContainerSafely(container, owner)
        }
    }

    private fun createTestZip(outFile: File, vararg entries: Pair<String, String>): File {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return outFile
    }

    private fun closeContainerSafely(container: AppContainer, owner: ViewModelStoreOwner) {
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
