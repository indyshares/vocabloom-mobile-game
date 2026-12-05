package com.example.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import com.example.data.audio.GameAudioManager
import com.example.data.audio.LocalAudioPracticeRecorder
import com.example.data.audio.PronunciationPlayer
import com.example.data.audio.SoundAcademyAudioPlayer
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.mascot.CharacterAssetCache
import com.example.data.mascot.CharacterAssetRepository
import com.example.data.remote.SupabaseContentService
import com.example.data.repository.BackupRepositoryImpl
import com.example.data.repository.CollectionRepositoryImpl
import com.example.data.repository.DatasetRepositoryImpl
import com.example.data.repository.EconomyAndCosmeticRepository
import com.example.data.repository.GamificationRepositoryImpl
import com.example.data.repository.ReviewRepositoryImpl
import com.example.data.repository.SettingsRepositoryImpl
import com.example.data.repository.SoundAcademyRepository
import com.example.data.repository.SourceGamePackageManager
import com.example.data.repository.VocabularyRepositoryImpl
import com.example.data.graphics.FrameTimingMonitor
import com.example.data.graphics.GpuCapabilityService
import com.example.data.graphics.GraphicsShaderCompat
import com.example.data.speech.OpenSourceSpeechRecognizer
import com.example.domain.model.GraphicsDiagnosticsReport
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.GraphicsRuntimeConfig
import com.example.domain.model.SessionFilter
import com.example.domain.repository.BackupRepository
import com.example.domain.repository.CollectionRepository
import com.example.domain.repository.DatasetRepository
import com.example.domain.repository.GamificationRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.VocabularyRepository
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun awaitPendingWork() {
        val rootJob = appScope.coroutineContext[Job] ?: return
        while (true) {
            val activeChildren = rootJob.children.filter { it.isActive }.toList()
            if (activeChildren.isEmpty()) break
            activeChildren.forEach { runCatching { it.join() } }
        }
    }

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "english_flashcard.db"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .build()
    }

    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val supabaseContentService: SupabaseContentService by lazy { SupabaseContentService() }
    val gameAudioManager: GameAudioManager by lazy { GameAudioManager(appContext, settingsDataStore) }
    val pronunciationPlayer: PronunciationPlayer by lazy { PronunciationPlayer(appContext, gameAudioManager) }
    val soundAcademyAudioPlayer: SoundAcademyAudioPlayer by lazy {
        SoundAcademyAudioPlayer(appContext, gameAudioManager, pronunciationPlayer)
    }
    val localAudioPracticeRecorder: LocalAudioPracticeRecorder by lazy {
        LocalAudioPracticeRecorder(appContext, gameAudioManager)
    }
    val speechRecognizer: OpenSourceSpeechRecognizer by lazy { OpenSourceSpeechRecognizer(appContext, gameAudioManager) }
    val gpuCapabilityService: GpuCapabilityService by lazy { GpuCapabilityService(appContext) }
    val frameTimingMonitor: FrameTimingMonitor by lazy { FrameTimingMonitor() }
    val characterAssetCache: CharacterAssetCache by lazy {
        CharacterAssetCache.getInstance(appContext).also { cache ->
            cache.setIssueListener { issue -> gpuCapabilityService.recordIssue(issue) }
            val defaultConfig = gpuCapabilityService.resolveRuntimeConfig(GraphicsProfileMode.AUTO)
            cache.configureBudget(defaultConfig.maxTextureBudgetBytes)
        }
    }
    val characterAssetRepository: CharacterAssetRepository by lazy { CharacterAssetRepository(appContext, characterAssetCache) }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(settingsDataStore)
    }

    val vocabularyRepository: VocabularyRepository by lazy {
        VocabularyRepositoryImpl(database.vocabularyDao(), database.collectionDao())
    }

    private val gamificationRepoImpl: GamificationRepositoryImpl by lazy {
        GamificationRepositoryImpl(
            db = database,
            progressDao = database.playerProgressDao(),
            vocabularyDao = database.vocabularyDao(),
            reviewDao = database.reviewDao(),
            collectionDao = database.collectionDao(),
            settingsDataStore = settingsDataStore
        )
    }

    val gamificationRepository: GamificationRepository get() = gamificationRepoImpl

    val soundAcademyRepository: SoundAcademyRepository by lazy {
        SoundAcademyRepository(
            context = appContext,
            db = database,
            soundAcademyDao = database.soundAcademyDao(),
            gamificationRepository = gamificationRepoImpl
        )
    }

    val economyAndCosmeticRepository: EconomyAndCosmeticRepository by lazy {
        EconomyAndCosmeticRepository(
            context = appContext,
            db = database,
            progressDao = database.playerProgressDao(),
            economyDao = database.economyAndCosmeticDao(),
            settingsStore = settingsDataStore
        )
    }

    val sourceGamePackageManager: SourceGamePackageManager by lazy {
        SourceGamePackageManager(
            context = appContext,
            db = database,
            sourceGameDao = database.sourceGameDao(),
            remoteService = supabaseContentService,
            settingsStore = settingsDataStore,
            networkChecker = ::isNetworkAvailable,
            wifiChecker = ::isWifiConnected
        )
    }

    val reviewRepository: ReviewRepository by lazy {
        ReviewRepositoryImpl(
            db = database,
            reviewDao = database.reviewDao(),
            gamificationRepository = gamificationRepoImpl,
            settingsStore = settingsDataStore
        )
    }

    val collectionRepository: CollectionRepository by lazy {
        CollectionRepositoryImpl(database, database.collectionDao())
    }

    val datasetRepository: DatasetRepository by lazy {
        DatasetRepositoryImpl(
            context = appContext,
            db = database,
            vocabularyDao = database.vocabularyDao(),
            datasetDao = database.datasetDao(),
            remoteService = supabaseContentService,
            settingsStore = settingsDataStore
        )
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepositoryImpl(
            context = appContext,
            db = database,
            vocabularyDao = database.vocabularyDao(),
            reviewDao = database.reviewDao(),
            progressDao = database.playerProgressDao(),
            collectionDao = database.collectionDao(),
            datasetDao = database.datasetDao(),
            settingsStore = settingsDataStore
        )
    }

    val customPlayFilter = MutableStateFlow(SessionFilter())

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun isWifiConnected(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        } catch (_: Exception) {
            false
        }
    }

    fun resolveGraphicsRuntimeConfig(mode: GraphicsProfileMode): GraphicsRuntimeConfig {
        val config = gpuCapabilityService.resolveRuntimeConfig(mode)
        characterAssetCache.configureBudget(config.maxTextureBudgetBytes)
        return config
    }

    fun buildGraphicsDiagnosticsReport(
        mode: GraphicsProfileMode,
        appVersion: String = "2.2.0"
    ): GraphicsDiagnosticsReport {
        val capabilities = gpuCapabilityService.refreshCapabilities()
        val config = resolveGraphicsRuntimeConfig(mode)
        val shaderReport = GraphicsShaderCompat.buildReport(capabilities, config)
        return GraphicsDiagnosticsReport(
            deviceManufacturer = Build.MANUFACTURER.orEmpty(),
            deviceModel = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = appVersion,
            capabilities = capabilities,
            overrideMode = mode,
            activeProfile = config.activeProfile,
            runtimeConfig = config,
            shaderReport = shaderReport,
            frameTiming = frameTimingMonitor.snapshot(),
            textureStats = characterAssetCache.getStats(),
            recentGraphicsIssues = gpuCapabilityService.getRecentIssues()
        )
    }

    fun onTrimMemory(level: Int) {
        characterAssetCache.onTrimMemory(level)
    }

    fun onLowMemory() {
        characterAssetCache.onLowMemory()
    }
}
