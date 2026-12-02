package com.example

import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.graphics.FrameTimingMonitor
import com.example.data.graphics.GpuCapabilityService
import com.example.data.graphics.GraphicsShaderCompat
import com.example.data.local.BackupJsonSerializer
import com.example.data.local.SettingsDataStore
import com.example.data.mascot.CharacterAssetCache
import com.example.di.AppContainer
import com.example.domain.logic.CharacterRig
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.AssetProductionStatus
import com.example.domain.model.CosmeticCategory
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CosmeticRarity
import com.example.domain.model.DriverVerificationStatus
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GpuCapabilitiesSnapshot
import com.example.domain.model.GpuVendorFamily
import com.example.domain.model.GraphicsDiagnosticsReport
import com.example.domain.model.GraphicsProfile
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.GraphicsRuntimeConfig
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotStageMode
import com.example.domain.model.MotionQuality
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.rememberAppStrings
import com.example.ui.screens.GraphicsPerformanceControls
import com.example.ui.theme.EnglishFlashcardTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
class GpuCompatibilityAndGraphicsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `capability driven GPU detection separates flagship midtier and legacy without vendor hardcoding`() {
        val flagshipAdreno = GpuCapabilitiesSnapshot(
            vendor = "Qualcomm",
            renderer = "Adreno (TM) 740",
            glVersion = "OpenGL ES 3.2 V@0676.0",
            maxTextureSize = 8192,
            supportsAstc = true,
            supportsEtc2 = true,
            supportsFloatTextures = true,
            totalRamMb = 8192,
            availableRamMb = 2400,
            isLowRamDevice = false,
            detectedFamily = GpuVendorFamily.ADRENO
        )
        val (adrenoHigh, _) = GpuCapabilityService.evaluateProfileFromCapabilities(flagshipAdreno)
        assertEquals("Flagship Adreno must stay HIGH when capabilities are strong", GraphicsProfile.HIGH, adrenoHigh)

        val midAdreno = flagshipAdreno.copy(
            renderer = "Adreno (TM) 610",
            totalRamMb = 3072,
            availableRamMb = 620,
            supportsAstc = false
        )
        val (adrenoBalanced, _) = GpuCapabilityService.evaluateProfileFromCapabilities(midAdreno)
        assertEquals(GraphicsProfile.BALANCED, adrenoBalanced)

        val legacyAdreno = flagshipAdreno.copy(
            renderer = "Adreno (TM) 505",
            totalRamMb = 2048,
            availableRamMb = 300
        )
        val (adrenoCompat, _) = GpuCapabilityService.evaluateProfileFromCapabilities(legacyAdreno)
        assertEquals(GraphicsProfile.COMPATIBILITY, adrenoCompat)

        val maliFlagship = flagshipAdreno.copy(
            vendor = "ARM",
            renderer = "Mali-G710 MC10",
            detectedFamily = GpuVendorFamily.MALI
        )
        val (maliHigh, _) = GpuCapabilityService.evaluateProfileFromCapabilities(maliFlagship)
        assertEquals(GraphicsProfile.HIGH, maliHigh)

        val maliLowRam = maliFlagship.copy(
            renderer = "Mali-G52",
            totalRamMb = 1536,
            isLowRamDevice = true,
            maxTextureSize = 1024
        )
        val (maliCompat, _) = GpuCapabilityService.evaluateProfileFromCapabilities(maliLowRam)
        assertEquals(GraphicsProfile.COMPATIBILITY, maliCompat)
    }

    @Test
    fun `powervr capability detection stays conservative and reports unverified physical status in test env`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = GpuCapabilityService(
            context = context,
            glProbe = {
                GpuCapabilityService.GlProbeResult(
                    vendor = "Imagination Technologies",
                    renderer = "PowerVR Rogue GE8320",
                    glVersion = "OpenGL ES 3.2 build 1.13@5776728",
                    glslVersion = "OpenGL ES GLSL ES 3.20",
                    extensions = "GL_OES_compressed_ETC2_RGB8_texture GL_KHR_texture_compression_astc_ldr",
                    maxTextureSize = 4096,
                    isHeadlessFallback = false
                )
            }
        )
        val snap = service.capabilities.value
        assertEquals(GpuVendorFamily.POWERVR, snap.detectedFamily)
        assertEquals(GraphicsProfile.COMPATIBILITY, snap.recommendedProfile)
        assertEquals(DriverVerificationStatus.RUNTIME_PROBED, snap.powerVrPhysicalStatus)

        // Headless/non-PowerVR host explicitly marks PowerVR physical verification UNVERIFIED
        val headlessService = GpuCapabilityService(context)
        assertEquals(DriverVerificationStatus.UNVERIFIED, headlessService.capabilities.value.powerVrPhysicalStatus)
    }

    @Test
    fun `character asset cache downsamples thumbnails preserves png alpha and responds to trimMemory`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = CharacterAssetCache(context)
        cache.clear()

        val fullBmp = cache.loadBitmapSync("character/base/part_torso_head.png", maxDimensionPx = 512)
        val thumbBmp = cache.loadBitmapSync("character/base/part_torso_head.png", maxDimensionPx = 160, allowRgb565 = true)

        assertNotNull(fullBmp)
        assertNotNull(thumbBmp)
        assertTrue("Thumbnail should be downsampled vs full 512px", thumbBmp!!.width < fullBmp!!.width)
        assertTrue("Thumbnail byteCount should be strictly smaller", thumbBmp.allocationByteCount < fullBmp.allocationByteCount)

        // PNG alpha config (ARGB_8888) must be strictly preserved even when allowRgb565 = true
        assertEquals(Bitmap.Config.ARGB_8888, thumbBmp.config)
        assertEquals(Bitmap.Config.ARGB_8888, fullBmp.config)

        val leafPath = "cosmetics/accessories/acc_head_leaf.png"
        val leafBmp = cache.loadBitmapSync(leafPath, maxDimensionPx = 160, allowRgb565 = true)
        assertNotNull(leafBmp)
        assertEquals(Bitmap.Config.ARGB_8888, leafBmp!!.config)
        // Verify source PNG header IHDR colorType == 6 (RGBA with alpha)
        val header = context.assets.open("source_game/$leafPath").use { stream ->
            ByteArray(26).also { buf -> stream.read(buf) }
        }
        assertEquals(6, header[25].toInt() and 0xFF)

        // Cache hit counter increments on repeat request
        val cachedRepeat = cache.loadBitmapSync(leafPath, maxDimensionPx = 160)
        assertNotNull(cachedRepeat)
        val beforeTrimStats = cache.getStats()
        assertTrue(beforeTrimStats.hitCount >= 1)
        assertTrue(beforeTrimStats.entryCount >= 3)
        assertTrue(beforeTrimStats.pixelMemoryBytes > 0)

        // Trim UI hidden reduces memory footprint; onLowMemory evicts cleanly
        cache.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        val afterUiHidden = cache.getStats()
        assertTrue(afterUiHidden.trimmedCount >= 1)
        assertTrue(afterUiHidden.pixelMemoryBytes <= beforeTrimStats.pixelMemoryBytes)

        cache.onLowMemory()
        val afterLow = cache.getStats()
        assertEquals(0, afterLow.entryCount)
        assertEquals(0, afterLow.pixelMemoryBytes)
    }

    @Test
    fun `frame timing monitor and diagnostic json export record accurate stats with zero PII`() {
        val monitor = FrameTimingMonitor()
        // 19 smooth frames (8-12ms) + 1 slow (24ms) + 1 janky (45ms) + 1 frozen (750ms)
        repeat(19) { idx ->
            monitor.recordFrameDurationNs((8_000_000L + (idx % 5) * 1_000_000L))
        }
        monitor.recordFrameDurationNs(24_000_000L)
        monitor.recordFrameDurationNs(45_000_000L)
        monitor.recordFrameDurationNs(750_000_000L)

        val metrics = monitor.snapshot()
        assertEquals(22L, metrics.totalFrames)
        assertEquals(3L, metrics.slowFramesOver16ms)
        assertEquals(2L, metrics.jankyFramesOver32ms)
        assertEquals(1L, metrics.frozenFramesOver700ms)
        assertTrue(metrics.avgFrameMs > 20.0)
        assertTrue(metrics.p95FrameMs >= 45.0)
        assertTrue(metrics.maxFrameMs >= 749.0)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val report: GraphicsDiagnosticsReport = container.buildGraphicsDiagnosticsReport(GraphicsProfileMode.AUTO)
        val jsonText = report.toDiagnosticJson()
        val parsed = JSONObject(jsonText)

        assertTrue(parsed.has("gpuCapabilities"))
        assertTrue(parsed.has("runtimeProfile"))
        assertTrue(parsed.has("shaderCompatibility"))
        assertTrue(parsed.has("frameTiming"))
        assertTrue(parsed.has("textureCache"))

        // Zero PII policy check
        val lowerJson = jsonText.lowercase()
        assertFalse(lowerJson.contains("email"))
        assertFalse(lowerJson.contains("phone"))
        assertFalse(lowerJson.contains("userid"))
        assertFalse(lowerJson.contains("accountname"))
    }

    @Test
    fun `stress test 1200 frames across profiles outfit swaps and memory trims without errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = CharacterAssetCache(context)
        val configCompat = GraphicsRuntimeConfig.forProfile(GraphicsProfile.COMPATIBILITY, maxTextureSize = 2048)
        cache.configureBudget(configCompat.maxTextureBudgetBytes)

        val states = MascotAnimationState.entries
        val swapAssets = listOf(
            "source_game/character/base/part_torso_head.png",
            "source_game/character/base/part_left_wing.png",
            "source_game/character/base/part_right_wing.png",
            "source_game/cosmetics/previews/outfit_adv_001.png",
            "source_game/cosmetics/accessories/acc_head_leaf.png",
            "source_game/cosmetics/accessories/acc_neck_001.png"
        )

        for (frame in 0 until 1200) {
            val state = states[frame % states.size]
            val rawPhase = (frame % 60) / 60f
            val quantized = GraphicsShaderCompat.quantizeAnimationPhase(
                rawPhase = rawPhase,
                stepFps = configCompat.stepAnimationFps,
                cycleDurationMs = 2000
            )
            val rig = CharacterRig.solve(
                state = state,
                phase = quantized,
                canvasWidth = 256f,
                canvasHeight = 256f,
                motionQuality = MotionQuality.NORMAL
            )
            assertFalse(rig.bodyOffsetY.isNaN())
            assertFalse(rig.bodyScaleX.isNaN())

            if (frame % 25 == 0) {
                val path = swapAssets[(frame / 25) % swapAssets.size]
                val bmp = cache.loadBitmapSync(path, maxDimensionPx = configCompat.maxMascotLayerDimPx)
                assertNotNull("Expected asset $path to load under stress", bmp)
            }
            if (frame % 300 == 299) {
                cache.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
            }
        }

        val stats = cache.getStats()
        assertEquals(0, stats.decodeErrors)
        assertTrue(stats.pixelMemoryBytes <= stats.maxBudgetBytes)
    }

    @Test
    fun `settings datastore and backup serializer roundtrip graphicsProfileMode cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)
        store.setGraphicsProfileMode(GraphicsProfileMode.COMPATIBILITY)
        val loaded = store.settingsFlow.first()
        assertEquals(GraphicsProfileMode.COMPATIBILITY, loaded.graphicsProfileMode)

        // Backup roundtrip
        val json = BackupJsonSerializer.serialize(
            appVersion = "2.2.0",
            installedDatasetVersion = "2.0.0",
            profile = null,
            settings = AppSettings(graphicsProfileMode = GraphicsProfileMode.BALANCED),
            reviewStates = emptyList(),
            favorites = emptyList(),
            collections = emptyList(),
            collectionItems = emptyList(),
            achievements = emptyList(),
            quests = emptyList(),
            dailyActivities = emptyList()
        )
        val (validation, parsed) = BackupJsonSerializer.parseAndValidate(json, emptySet())
        assertTrue(validation.isValid)
        assertEquals(GraphicsProfileMode.BALANCED, parsed?.settings?.graphicsProfileMode)

        // Restore AUTO default
        store.setGraphicsProfileMode(GraphicsProfileMode.AUTO)
    }

    @Test
    fun `compose UI renders cleanly across HIGH BALANCED COMPATIBILITY profiles and diagnostics dialog`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val sampleEquipped = mapOf(
            EquipmentSlot.HEADWEAR to CosmeticItem(
                itemId = "acc_head_001",
                nameTh = "ใบอ่อน",
                nameEn = "Sprout Leaf",
                category = CosmeticCategory.HEADWEAR,
                slot = EquipmentSlot.HEADWEAR,
                descriptionTh = "ใบอ่อน",
                descriptionEn = "Leaf",
                theme = "nature",
                rarity = CosmeticRarity.COMMON,
                priceCoins = 0,
                unlockLevel = 1,
                assetReference = "cosmetics/accessories/acc_head_leaf.png",
                previewAsset = "cosmetics/accessories/acc_head_leaf.png",
                animationReference = "",
                audioReference = "",
                animationType = "none",
                animationDurationMs = 0,
                acquisitionMethod = "starter",
                releaseVersion = "2.2.0",
                availabilityState = "ACTIVE",
                moduleId = "source_game_core",
                accentHex = "#4CAF50",
                secondaryHex = "#81C784",
                productionStatus = AssetProductionStatus.PRODUCTION_READY
            )
        )

        var selectedModeState = mutableStateOf(GraphicsProfileMode.AUTO)

        composeTestRule.setContent {
            val strings = rememberAppStrings(AppLanguage.ENGLISH)
            var mode by remember { selectedModeState }
            val runtimeConfig = remember(mode) { container.resolveGraphicsRuntimeConfig(mode) }

            EnglishFlashcardTheme(graphicsConfig = runtimeConfig) {
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    Column {
                        ClayCard {
                            Text("Graphics Profile Test Card")
                            VocabloomAnimatedMascot(
                                animationState = MascotAnimationState.CELEBRATE,
                                equippedCosmetics = sampleEquipped,
                                size = 120.dp,
                                stageMode = MascotStageMode.FULL_BODY_STAGE
                            )
                            ClayButton(
                                text = "Test Clay CTA",
                                onClick = {}
                            )
                        }
                        GraphicsPerformanceControls(
                            selectedMode = mode,
                            language = AppLanguage.ENGLISH,
                            onSelectMode = { mode = it },
                            buildReport = { container.buildGraphicsDiagnosticsReport(mode) },
                            onNotifyAction = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("graphics_profile_chip_auto").assertIsDisplayed()
        composeTestRule.onNodeWithTag("graphics_profile_chip_compatibility").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GraphicsProfileMode.COMPATIBILITY, selectedModeState.value)

        composeTestRule.onNodeWithTag("graphics_profile_chip_balanced").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GraphicsProfileMode.BALANCED, selectedModeState.value)

        composeTestRule.onNodeWithTag("graphics_profile_chip_high").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GraphicsProfileMode.HIGH, selectedModeState.value)

        composeTestRule.onNodeWithTag("open_graphics_diagnostics_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("copy_graphics_report_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_graphics_report_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_graphics_diagnostics_button").performClick()
    }
}
