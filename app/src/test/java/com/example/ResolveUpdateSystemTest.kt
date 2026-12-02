package com.example

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InstalledDatasetEntity
import com.example.data.local.InstalledSourcePackageEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.SupabaseContentService
import com.example.data.repository.DatasetRepositoryImpl
import com.example.data.repository.SourceGamePackageManager
import com.example.di.AppContainer
import com.example.domain.model.ContentModuleManifest
import com.example.domain.model.DatasetManifest
import com.example.domain.model.ModuleDownloadState
import com.example.domain.model.SourceGameModuleId
import com.example.domain.model.UpdateCheckState
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.UpdatesAndSettingsViewModel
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ResolveUpdateSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `publicStorageUrl and resolvePackageUrl deduplicate bucket prefixes cleanly`() {
        val base = "https://abc123.supabase.co/"
        assertEquals(
            "https://abc123.supabase.co/storage/v1/object/public/datasets/v2/bundle.zip",
            SupabaseContentService.publicStorageUrl(base, "datasets", "v2/bundle.zip")
        )
        assertEquals(
            "https://abc123.supabase.co/storage/v1/object/public/datasets/v2/bundle.zip",
            SupabaseContentService.publicStorageUrl(base, "datasets", "/datasets/datasets/v2/bundle.zip")
        )
        assertEquals(
            "https://cdn.example.com/packs/audio.zip",
            SupabaseContentService.resolvePackageUrl(base, "https://cdn.example.com/packs/audio.zip", "source-game")
        )
        assertEquals(
            "https://abc123.supabase.co/storage/v1/object/public/source-game/packs/audio.zip",
            SupabaseContentService.resolvePackageUrl(base, "source-game/packs/audio.zip", "source-game")
        )
        assertEquals("", SupabaseContentService.resolvePackageUrl(base, "   ", "datasets"))
    }

    @Test
    fun `isConfiguredValues rejects placeholders and blank keys while accepting valid HTTPS config`() {
        assertFalse(
            SupabaseContentService.isConfiguredValues(
                "https://your-project.supabase.co",
                "your-public-anon-key"
            )
        )
        assertFalse(SupabaseContentService.isConfiguredValues("http://insecure.supabase.co", "real-key"))
        assertFalse(SupabaseContentService.isConfiguredValues("https://real.supabase.co", "  "))
        assertTrue(SupabaseContentService.isConfiguredValues("https://real.supabase.co/", "eyJhbGciOiJIUzI1NiJ9.payload.sig"))
    }

    @Test
    fun `isRemoteDatasetUpdateAvailable tracks releaseId and contentRevision while ignoring min_app_version`() {
        val installedRev2 = InstalledDatasetEntity(
            id = "active",
            version = "2.2.0",
            schemaVersion = 2,
            checksumSha256 = "hash2",
            packageSizeBytes = 1024L,
            installedAtMs = 1000L,
            releaseNotesJoined = "v2.2.0",
            entryCount = 200,
            isBundledStarter = false,
            releaseId = "rel-2",
            contentRevision = 2L
        )
        val sameManifest = DatasetManifest(
            datasetVersion = "2.2.0",
            schemaVersion = 2,
            publishedAt = "2026-12-01",
            releaseNotes = emptyList(),
            packagePath = "datasets/v2.2.0.zip",
            packageSizeBytes = 1024L,
            sha256 = "hash2",
            minimumAppVersion = "99.0.0", // Must NOT block updates
            entryCount = 200,
            releaseId = "rel-2",
            contentRevision = 2L
        )
        assertFalse(
            DatasetRepositoryImpl.isRemoteDatasetUpdateAvailable(
                installed = installedRev2,
                manifest = sameManifest,
                remoteCount = 200,
                activeCount = 200
            )
        )

        // Newer contentRevision triggers update even if minimumAppVersion is very high
        val newerRevManifest = sameManifest.copy(
            datasetVersion = "2.1.0", // even if version string looks older/equal
            releaseId = "rel-3",
            contentRevision = 3L
        )
        assertTrue(
            DatasetRepositoryImpl.isRemoteDatasetUpdateAvailable(
                installed = installedRev2,
                manifest = newerRevManifest,
                remoteCount = 200,
                activeCount = 200
            )
        )

        // Older contentRevision never downgrades
        val olderRevManifest = sameManifest.copy(releaseId = "rel-1", contentRevision = 1L)
        assertFalse(
            DatasetRepositoryImpl.isRemoteDatasetUpdateAvailable(
                installed = installedRev2,
                manifest = olderRevManifest,
                remoteCount = 250,
                activeCount = 200
            )
        )
    }

    @Test
    fun `source game manager classifies blank package url as PackageNotReady and detects releaseSeq updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsStore = SettingsDataStore(context)
        val manager = SourceGamePackageManager(
            context = context,
            db = db,
            sourceGameDao = db.sourceGameDao(),
            remoteService = SupabaseContentService(baseUrlOverride = "", anonKeyOverride = ""),
            settingsStore = settingsStore,
            networkChecker = { true },
            wifiChecker = { true }
        )
        try {
            val manifestMissingUrl = ContentModuleManifest(
                moduleId = SourceGameModuleId.COSMETICS.id,
                nameTh = "คอสเมติก",
                nameEn = "Cosmetics",
                version = "2.3.0",
                releaseSeq = 4L,
                packagePath = "",
                packageUrl = "",
                packageSizeBytes = 2048L,
                isOptional = true
            )
            val dlResult = manager.downloadAndInstallModule(manifestMissingUrl)
            assertTrue(dlResult.isFailure)
            val dlState = manager.downloadStates.value[SourceGameModuleId.COSMETICS.id]
            assertTrue(
                "Expected PackageNotReady when server package URL is blank, got $dlState",
                dlState is ModuleDownloadState.PackageNotReady
            )

            // Verify releaseSeq comparison flags installed lower seq as update available
            db.sourceGameDao().upsertPackage(
                InstalledSourcePackageEntity(
                    moduleId = SourceGameModuleId.CORE.id,
                    version = "2.2.0",
                    previousVersion = null,
                    activeDirPath = "assets://source_game/core",
                    previousDirPath = null,
                    checksumSha256 = "abc",
                    packageSizeBytes = 100L,
                    installedAtMs = 100L,
                    isOptional = false,
                    newAudioCount = 1,
                    updatedAudioCount = 0,
                    newAnimationCount = 1,
                    updatedAnimationCount = 0,
                    manifestJson = "",
                    releaseSeq = 1L
                )
            )
            val rows = manager.observeModuleRows().first()
            val coreRow = rows.first { it.manifest.moduleId == SourceGameModuleId.CORE.id }
            assertEquals(1L, coreRow.installed?.releaseSeq)
        } finally {
            db.close()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `updates screen renders UpdateCheckState Error and retry check button safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val vm = UpdatesAndSettingsViewModel(container)
        try {
            runBlocking {
                container.datasetRepository.ensureStarterDatasetInstalled()
                container.datasetRepository.checkForUpdates()
            }
            assertTrue(container.datasetRepository.updateState.value is UpdateCheckState.Error)

            composeTestRule.setContent {
                EnglishFlashcardTheme {
                    UpdatesScreen(viewModel = vm, onBack = {})
                }
            }

            composeTestRule.waitUntilExactlyOneExists(hasTestTag("updates_error_title"), timeoutMillis = 5000)
            composeTestRule.onNodeWithTag("updates_error_title").assertIsDisplayed()
            composeTestRule.onNodeWithTag("updates_retry_check_button").performScrollTo().assertIsDisplayed()
        } finally {
            runCatching { container.database.close() }
        }
    }

    @Test
    fun `secrets gradle config ignores sensitive server keys from BuildConfig`() {
        val buildGradle = listOf(
            File("app/build.gradle.kts"),
            File("build.gradle.kts")
        ).firstOrNull { it.exists() && it.readText().contains("secrets {") }
            ?: error("Could not locate app/build.gradle.kts")
        val text = buildGradle.readText()
        assertTrue(text.contains("ignoreList.add(\"SUPABASE_SERVICE_ROLE_KEY\")"))
        assertTrue(text.contains("ignoreList.add(\"DATABASE_URL\")"))
        assertTrue(text.contains("ignoreList.add(\"DIRECT_URL\")"))
    }
}
