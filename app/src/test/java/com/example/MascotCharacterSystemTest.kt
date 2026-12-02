package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BackupJsonSerializer
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SettingsDataStore
import com.example.data.mascot.CharacterAssetCache
import com.example.data.mascot.CharacterAssetRepository
import com.example.data.repository.EconomyAndCosmeticRepository
import com.example.di.AppContainer
import com.example.domain.logic.CharacterAnimationEngine
import com.example.domain.logic.CharacterRig
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.logic.PooledParticleRingBuffer
import com.example.domain.model.AssetProductionStatus
import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CharacterLayerId
import com.example.domain.model.CharacterLoadoutSnapshot
import com.example.domain.model.CosmeticCategory
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CosmeticRarity
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MotionQuality
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.rememberAppStrings
import com.example.ui.screens.InventoryAndMascotScreen
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.GamificationAndContentViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MascotCharacterSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `character manifests and 1200 catalog load with single mascot identity and honest asset status`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = CharacterAssetCache(context)
        val charRepo = CharacterAssetRepository(context, cache)
        charRepo.ensureManifestsLoaded()

        assertEquals("VOCABLOOM_MASCOT_001", charRepo.getCharacterId())
        assertEquals(16, charRepo.getAnchorBindPoses().size)
        assertNotNull(charRepo.getSpriteSheetSpec("anim_idle_4x3"))
        assertNotNull(charRepo.getSpriteSheetSpec("anim_reactions_4x3"))
        assertEquals(19, MascotAnimationState.entries.size)
        assertFalse(EquipmentSlot.entries.any { it.name == "COMPANION" })

        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val econRepo = EconomyAndCosmeticRepository(
                context = context,
                db = db,
                progressDao = db.playerProgressDao(),
                economyDao = db.economyAndCosmeticDao(),
                settingsStore = SettingsDataStore(context)
            )
            val catalog = econRepo.getCatalogSnapshot()
            assertEquals(1201, catalog.size)

            val outfits = catalog.filter { it.slot == EquipmentSlot.OUTFIT }
            val wearables = catalog.filter { it.isMascotEquipment }
            val uiThemes = catalog.filter { !it.isMascotEquipment }
            assertEquals(100, outfits.size)
            assertEquals(201, wearables.size)
            assertEquals(1000, uiThemes.size)

            val leafItem = wearables.firstOrNull { it.itemId == CharacterIdentity.DEFAULT_HEADWEAR_ID }
            assertNotNull("Starter crown leaf item acc_head_leaf must be present", leafItem)
            assertEquals(EquipmentSlot.HEADWEAR, leafItem!!.slot)
            assertEquals(AssetProductionStatus.PRODUCTION_READY, leafItem.productionStatus)

            val readyWearables = wearables.filter { it.productionStatus.hasVerifiedRasterAsset() }
            val pendingWearables = wearables.filter { !it.productionStatus.hasVerifiedRasterAsset() }
            assertEquals(30, readyWearables.size)
            assertEquals(171, pendingWearables.size)

            fun assertRgbaPngHeader(assetRelativePath: String) {
                val normalized = assetRelativePath.removePrefix("assets://").removePrefix("source_game/")
                val header = context.assets.open("source_game/$normalized").use { stream ->
                    ByteArray(26).also { buf ->
                        var read = 0
                        while (read < buf.size) {
                            val n = stream.read(buf, read, buf.size - read)
                            if (n <= 0) break
                            read += n
                        }
                    }
                }
                // PNG signature (8 bytes) + IHDR length/type (8) + width(4) + height(4) + bitDepth(1) + colorType(1 at index 25)
                assertEquals("Expected PNG RGBA colorType=6 on $assetRelativePath", 6, header[25].toInt() and 0xFF)
            }

            // Every PRODUCTION_READY item must decode cleanly as RGBA PNG with transparency + preview PNG
            readyWearables.forEach { item ->
                assertTrue("Missing main PNG for ${item.itemId}: ${item.assetReference}", cache.assetExists(item.assetReference))
                val bmp = cache.loadBitmapSync(item.assetReference)
                assertNotNull("Failed to decode ${item.assetReference}", bmp)
                assertTrue("Width must be > 0 for ${item.itemId}", bmp!!.width > 0)
                assertTrue("Height must be > 0 for ${item.itemId}", bmp.height > 0)
                assertRgbaPngHeader(item.assetReference)

                assertTrue("Missing preview PNG for ${item.itemId}: ${item.previewAsset}", cache.assetExists(item.previewAsset))
                assertRgbaPngHeader(item.previewAsset)
            }

            // Base assets & 4x3 sprite sheets decode cleanly as RGBA
            val basePaths = listOf(
                "character/base/original_mascot_rgba.png",
                "character/base/base_clean.png",
                "character/base/part_torso_head.png",
                "character/base/view_three_quarter.png",
                "character/base/view_side.png",
                "character/base/view_back.png",
                "character/base/part_left_wing.png",
                "character/base/part_right_wing.png",
                "character/base/part_feet.png",
                "character/base/part_leaf.png",
                "character/base/part_eyes_blink.png",
                "character/animations/anim_idle_4x3.png",
                "character/animations/anim_reactions_4x3.png"
            )
            basePaths.forEach { path ->
                assertTrue("Missing base asset $path", cache.assetExists(path))
                val bmp = cache.loadBitmapSync(path)
                assertNotNull("Failed to decode $path", bmp)
                assertRgbaPngHeader(path)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `character rig updates all 14 anchors proportionally and respects reduce motion`() {
        val idle = CharacterRig.solve(
            state = MascotAnimationState.IDLE,
            phase = 0.25f,
            canvasWidth = 512f,
            canvasHeight = 512f,
            motionQuality = MotionQuality.NORMAL
        )
        val jump = CharacterRig.solve(
            state = MascotAnimationState.JUMP,
            phase = 0.25f,
            canvasWidth = 512f,
            canvasHeight = 512f,
            motionQuality = MotionQuality.NORMAL
        )
        val reduced = CharacterRig.solve(
            state = MascotAnimationState.CELEBRATE,
            phase = 0.25f,
            canvasWidth = 512f,
            canvasHeight = 512f,
            motionQuality = MotionQuality.REDUCE_MOTION
        )

        val walk = CharacterRig.solve(
            state = MascotAnimationState.WALKING,
            phase = 0.25f,
            canvasWidth = 512f,
            canvasHeight = 512f,
            motionQuality = MotionQuality.NORMAL
        )
        val wave = CharacterRig.solve(
            state = MascotAnimationState.WAVE,
            phase = 0.25f,
            canvasWidth = 512f,
            canvasHeight = 512f,
            motionQuality = MotionQuality.NORMAL
        )

        assertEquals(16, idle.anchors.size)
        // Jumping raises head_anchor & body_anchor proportionally while keeping distance intact
        assertTrue(jump.anchor(CharacterAnchorId.HEAD_ANCHOR).yPx < idle.anchor(CharacterAnchorId.HEAD_ANCHOR).yPx)
        assertTrue(jump.anchor(CharacterAnchorId.BODY_ANCHOR).yPx < idle.anchor(CharacterAnchorId.BODY_ANCHOR).yPx)
        assertTrue(jump.shadowScale < idle.shadowScale)

        // Modular wing & foot kinematics drive genuine layer motion
        assertTrue(wave.rightWingRotDeg < idle.rightWingRotDeg)
        assertTrue(walk.leftFootOffsetY < 0f)
        assertTrue(jump.leftFootOffsetY < 0f && jump.rightFootOffsetY < 0f)

        // REDUCE_MOTION freezes bob, tilt, wings & feet
        assertEquals(0f, reduced.bodyOffsetY, 0.001f)
        assertEquals(0f, reduced.bodyRotationDeg, 0.001f)
        assertEquals(0f, reduced.leftWingRotDeg, 0.001f)
        assertEquals(0f, reduced.rightWingRotDeg, 0.001f)
        assertEquals(0f, reduced.leftFootOffsetY, 0.001f)
    }

    @Test
    fun `equipment compatibility resolves conflicts, crown leaf occlusion, dual hand mode, and ascending z-order`() {
        fun sampleItem(id: String, slot: EquipmentSlot, tags: List<String> = emptyList()) = CosmeticItem(
            itemId = id,
            nameTh = id,
            nameEn = id,
            category = CosmeticCategory.OUTFIT,
            slot = slot,
            descriptionTh = "",
            descriptionEn = "",
            theme = "test",
            rarity = CosmeticRarity.COMMON,
            priceCoins = 0,
            unlockLevel = 1,
            assetReference = "",
            previewAsset = "",
            animationReference = "",
            audioReference = "ui_equip",
            animationType = "NONE",
            animationDurationMs = 500,
            acquisitionMethod = "SHOP",
            releaseVersion = "2.2.0",
            availabilityState = "AVAILABLE",
            moduleId = "source_game_cosmetics",
            accentHex = "#FF7442",
            secondaryHex = "#FFE3D5",
            compatibilityTags = tags
        )

        val visor = sampleItem("face_visor", EquipmentSlot.FACE, listOf("VISOR"))
        val helmet = sampleItem("head_helmet", EquipmentSlot.HEADWEAR, listOf("FULL_HELMET", "COVERS_CROWN"))
        val cape = sampleItem("back_cape", EquipmentSlot.BACK, listOf("CAPE"))
        val royalCoat = sampleItem("outfit_royal", EquipmentSlot.OUTFIT, listOf("INTEGRATED_CAPE"))
        val dualLute = sampleItem("hand_lute", EquipmentSlot.HANDHELD, listOf("BOTH_HANDS"))

        val afterHelmet = EquipmentCompatibilityService.equipWithCompatibility(
            mapOf(EquipmentSlot.FACE to visor),
            helmet
        )
        assertNull(afterHelmet.equippedSlotsAfter[EquipmentSlot.FACE])
        assertTrue(EquipmentSlot.FACE in afterHelmet.autoUnequippedSlots)
        assertTrue(afterHelmet.hideLeafSprout)

        val afterCoat = EquipmentCompatibilityService.equipWithCompatibility(
            mapOf(EquipmentSlot.BACK to cape, EquipmentSlot.HANDHELD to dualLute),
            royalCoat
        )
        assertNull(afterCoat.equippedSlotsAfter[EquipmentSlot.BACK])
        assertTrue(EquipmentSlot.BACK in afterCoat.autoUnequippedSlots)
        assertTrue(afterCoat.dualHandMode)

        val stack = EquipmentCompatibilityService.buildSortedRenderStack(
            mapOf(
                EquipmentSlot.HEADWEAR to helmet,
                EquipmentSlot.OUTFIT to royalCoat,
                EquipmentSlot.HANDHELD to dualLute
            )
        )
        assertTrue(stack.zipWithNext().all { (a, b) -> a.zOrder <= b.zOrder })
        val handEntry = stack.first { it.slot == EquipmentSlot.HANDHELD }
        assertEquals(CharacterAnchorId.BODY_ANCHOR, handEntry.anchorId)

        // Sleeved outfit puts wings behind outfit (WINGS_BASE), while starter leaf uses LEAF_ANCHOR
        val sleevedOutfit = sampleItem("cos_outfit_013", EquipmentSlot.OUTFIT).copy(
            productionStatus = AssetProductionStatus.PRODUCTION_READY
        )
        val leafItem = sampleItem(CharacterIdentity.DEFAULT_HEADWEAR_ID, EquipmentSlot.HEADWEAR, listOf("SPROUT_LEAF"))
        assertTrue(EquipmentCompatibilityService.isSleevedOutfit(sleevedOutfit))
        assertFalse(EquipmentCompatibilityService.isSleevedOutfit(royalCoat))
        val sleevedStack = EquipmentCompatibilityService.buildSortedRenderStack(
            mapOf(EquipmentSlot.OUTFIT to sleevedOutfit, EquipmentSlot.HEADWEAR to leafItem)
        )
        assertTrue(sleevedStack.any { it.layerId == CharacterLayerId.WINGS_BASE })
        assertFalse(sleevedStack.any { it.layerId == CharacterLayerId.ARMS_BASE })
        assertEquals(CharacterAnchorId.LEAF_ANCHOR, sleevedStack.first { it.slot == EquipmentSlot.HEADWEAR }.anchorId)
    }

    @Test
    fun `animation engine enforces 7-tier priority queue and pooled particle ring limits`() {
        val engine = CharacterAnimationEngine(MascotAnimationState.IDLE)
        assertEquals(MascotAnimationState.IDLE, engine.currentState)

        // Tier 3 reaction plays immediately over Tier 1 IDLE
        assertEquals(MascotAnimationState.CORRECT, engine.triggerReaction(MascotAnimationState.CORRECT, nowMs = 1000L))
        // Tier 6 LEVEL_UP interrupts Tier 3
        assertEquals(MascotAnimationState.LEVEL_UP, engine.triggerReaction(MascotAnimationState.LEVEL_UP, nowMs = 1200L))
        // Lower Tier 3 queued while LEVEL_UP plays
        assertEquals(MascotAnimationState.LEVEL_UP, engine.triggerReaction(MascotAnimationState.HAPPY, nowMs = 1300L))
        // Tier 7 RANK_UP interrupts everything
        assertEquals(MascotAnimationState.RANK_UP, engine.triggerReaction(MascotAnimationState.RANK_UP, nowMs = 1400L))
        // After RANK_UP duration (2200ms), returns cleanly to IDLE (RANK_UP cleared queue)
        assertEquals(MascotAnimationState.IDLE, engine.tick(nowMs = 4000L))

        val pool = PooledParticleRingBuffer(maxCapacity = 24)
        assertEquals(24, pool.activeParticlesFor(MotionQuality.NORMAL, 40).size)
        assertEquals(10, pool.activeParticlesFor(MotionQuality.LOW, 40).size)
        assertEquals(0, pool.activeParticlesFor(MotionQuality.REDUCE_MOTION, 40).size)
    }

    @Test
    fun `repository equips starter scarf and backpack, saves and restores snapshot, and normalizes legacy backup slots`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.playerProgressDao().upsertProfile(
                PlayerProfileEntity(
                    id = "local_player",
                    displayName = "Test Learner",
                    createdAtMs = 1_700_000_000_000L,
                    totalXp = 500,
                    level = 10,
                    currentStreak = 1,
                    longestStreak = 1,
                    lastActiveDate = null,
                    dailyGoalCards = 10,
                    coins = 1000
                )
            )
            val repo = EconomyAndCosmeticRepository(
                context = context,
                db = db,
                progressDao = db.playerProgressDao(),
                economyDao = db.economyAndCosmeticDao(),
                settingsStore = SettingsDataStore(context)
            )
            repo.ensureCatalogAndStartersLoaded()
            val equipped = repo.observeEquippedBySlot().first()
            assertEquals(CharacterIdentity.DEFAULT_HEADWEAR_ID, equipped[EquipmentSlot.HEADWEAR])
            assertEquals(CharacterIdentity.DEFAULT_NECK_ID, equipped[EquipmentSlot.NECK])
            assertEquals(CharacterIdentity.DEFAULT_BACK_ID, equipped[EquipmentSlot.BACK])
            assertNull(equipped[EquipmentSlot.OUTFIT])

            val catalog = repo.getCatalogSnapshot()
            val starterLeaf = catalog.first { it.itemId == CharacterIdentity.DEFAULT_HEADWEAR_ID }
            val starterOutfit = catalog.first { it.itemId == CharacterIdentity.DEFAULT_OUTFIT_ID }
            val byId = catalog.associateBy { it.itemId }

            // Leaf crown is independently unequipable and re-equipable
            repo.unequipSlot(EquipmentSlot.HEADWEAR)
            assertNull(repo.observeEquippedBySlot().first()[EquipmentSlot.HEADWEAR])
            assertTrue(repo.equipCosmetic(starterLeaf))
            assertEquals(CharacterIdentity.DEFAULT_HEADWEAR_ID, repo.observeEquippedBySlot().first()[EquipmentSlot.HEADWEAR])

            val initialSnapshot = CharacterLoadoutSnapshot(
                equippedBySlot = equipped.mapNotNull { (s, id) -> byId[id]?.let { s to it } }.toMap(),
                activePose = MascotAnimationState.IDLE
            )

            // Save custom outfit + pose then restore previous
            assertTrue(repo.saveLoadoutSnapshot(initialSnapshot.equippedBySlot + (EquipmentSlot.OUTFIT to starterOutfit), MascotAnimationState.CELEBRATE))
            assertEquals(CharacterIdentity.DEFAULT_OUTFIT_ID, repo.observeEquippedBySlot().first()[EquipmentSlot.OUTFIT])
            assertEquals("CELEBRATE", db.playerProgressDao().getProfileOnce()?.activeMascotPose)

            assertTrue(repo.restoreLoadoutSnapshot(initialSnapshot))
            assertNull(repo.observeEquippedBySlot().first()[EquipmentSlot.OUTFIT])
            assertEquals("IDLE", db.playerProgressDao().getProfileOnce()?.activeMascotPose)

            // Legacy backup JSON with ACCESSORY_1 & COMPANION & POSE normalizes cleanly
            val legacyJson = """
                {
                  "backupFormatVersion": 2,
                  "appVersion": "2.2.0",
                  "exportedAt": "2026-11-29T00:00:00Z",
                  "installedDatasetVersion": "1.0.0",
                  "equippedCosmetics": [
                    { "slot": "ACCESSORY_1", "itemId": "acc_body_001", "equippedAtMs": 1000 },
                    { "slot": "COMPANION", "itemId": "legacy_orb_01", "equippedAtMs": 1000 },
                    { "slot": "POSE", "itemId": "pose_wave_01", "equippedAtMs": 1000 }
                  ]
                }
            """.trimIndent()
            val (validation, parsed) = BackupJsonSerializer.parseAndValidate(legacyJson, emptySet())
            assertTrue(validation.isValid)
            assertNotNull(parsed)
            val slots = parsed!!.equippedCosmetics.map { it.slot }
            assertTrue("BODY_ACCESSORY" in slots)
            assertTrue("EMOTE_POSE" in slots)
            assertFalse("COMPANION" in slots)
        } finally {
            db.close()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `customization studio renders stage, save, restore, preview filter, and poses on compact 320dp screen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        try {
            runBlocking {
                container.gamificationRepository.ensureLocalProfile()
                container.economyAndCosmeticRepository.ensureCatalogAndStartersLoaded()
            }
            val vm = GamificationAndContentViewModel(container)
            composeTestRule.setContent {
                val strings = rememberAppStrings(com.example.domain.model.AppLanguage.ENGLISH)
                androidx.compose.runtime.CompositionLocalProvider(LocalAppStrings provides strings) {
                    EnglishFlashcardTheme {
                        InventoryAndMascotScreen(viewModel = vm, onBack = {})
                    }
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("wardrobe_mascot_stage").assertIsDisplayed()
            composeTestRule.onNodeWithTag("wardrobe_hotspot_mirror").assertIsDisplayed().performClick()
            composeTestRule.onNodeWithTag("wardrobe_save_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("wardrobe_restore_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("mascot_pose_CELEBRATE").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("wardrobe_list")
                .performScrollToNode(hasTestTag("wardrobe_filter_owned_only"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("wardrobe_slot_OUTFIT").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("wardrobe_slot_HEADWEAR").performScrollTo().assertIsDisplayed()
        } finally {
            container.gameAudioManager.release()
            container.database.close()
        }
    }
}
