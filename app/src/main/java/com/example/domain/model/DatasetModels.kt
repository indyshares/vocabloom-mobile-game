package com.example.domain.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    THAI("th", "ภาษาไทย"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: THAI
    }
}

data class AppSettings(
    val hasCompletedOnboarding: Boolean = false,
    val language: AppLanguage = AppLanguage.THAI,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val preferredAccent: Accent = Accent.US,
    val soundEffectsEnabled: Boolean = true,
    val autoPlayPronunciation: Boolean = false,
    val speechRate: Float = 1.0f,
    val autoCheckUpdates: Boolean = true,
    val autoDownloadUpdates: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val allowMobileDataUpdates: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val dailyGoalCards: Int = 10,
    val deviceStorageGranted: Boolean = false,
    val datasetStorageTreeUri: String? = null,
    // Audio Mixer & Motion Settings (v2.2.0)
    val muteAllAudio: Boolean = false,
    val bgmEnabled: Boolean = true,
    val uiSfxEnabled: Boolean = true,
    val gameplaySfxEnabled: Boolean = true,
    val mascotAudioEnabled: Boolean = true,
    val ambientAudioEnabled: Boolean = false,
    val masterVolume: Float = 0.85f,
    val bgmVolume: Float = 0.45f,
    val uiSfxVolume: Float = 0.80f,
    val gameplaySfxVolume: Float = 0.85f,
    val mascotAudioVolume: Float = 0.80f,
    val ambientVolume: Float = 0.35f,
    val activeAmbientSound: AmbientSoundId = AmbientSoundId.NONE,
    val activeSoundPackId: String = "cos_sound_pack_001",
    val motionQuality: MotionQuality = MotionQuality.NORMAL,
    val graphicsProfileMode: GraphicsProfileMode = GraphicsProfileMode.AUTO,
    val lastUpdateCheckMs: Long = 0L,
    val activeCourseTrackId: String = VocabCourseCatalog.DEFAULT_TRACK_ID,
    val srsTargetRetention: Float = 0.90f
)

enum class CustomPlayMode(val label: String) {
    FLASHCARDS("Flashcards"),
    QUIZ("Quiz"),
    PRONUNCIATION("Pronunciation"),
    REVIEW("SRS Review")
}

data class SessionFilter(
    val cefrLevel: String? = null,
    val partOfSpeech: PartOfSpeech? = null,
    val oxfordOnly: Boolean = false,
    val cefrLevels: Set<String> = emptySet(),
    val partsOfSpeech: Set<PartOfSpeech> = emptySet(),
    val wordbooks: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
    val collectionId: String? = null,
    val unlearnedFirst: Boolean = true,
    val sessionSize: Int = 10
) {
    val effectiveCefrLevels: Set<String>
        get() = if (cefrLevels.isNotEmpty()) cefrLevels else listOfNotNull(cefrLevel).toSet()

    val effectivePartsOfSpeech: Set<PartOfSpeech>
        get() = if (partsOfSpeech.isNotEmpty()) partsOfSpeech else listOfNotNull(partOfSpeech).toSet()

    val effectiveWordbooks: Set<String>
        get() = if (wordbooks.isNotEmpty()) wordbooks else if (oxfordOnly) setOf("oxford") else emptySet()

    val hasAnyFilter: Boolean
        get() = effectiveCefrLevels.isNotEmpty() ||
            effectivePartsOfSpeech.isNotEmpty() ||
            effectiveWordbooks.isNotEmpty() ||
            favoritesOnly ||
            collectionId != null
}

data class DatasetManifest(
    val datasetVersion: String,
    val schemaVersion: Int,
    val publishedAt: String,
    val releaseNotes: List<String>,
    val packagePath: String,
    val packageSizeBytes: Long,
    val sha256: String,
    val minimumAppVersion: String,
    val entryCount: Int = 0,
    val releaseId: String? = null,
    val contentRevision: Long = 0L
)

data class InstalledDataset(
    val version: String,
    val schemaVersion: Int,
    val checksumSha256: String,
    val packageSizeBytes: Long,
    val installedAtMs: Long,
    val releaseNotes: List<String>,
    val entryCount: Int,
    val isBundledStarter: Boolean,
    val releaseId: String? = null,
    val contentRevision: Long = 0L
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val installedVersion: String, val entryCount: Int = 0) : UpdateCheckState
    data class UpdateAvailable(
        val manifest: DatasetManifest,
        val isCompatible: Boolean,
        val compatibilityMessage: String? = null,
        val remoteEntryCount: Int = 0
    ) : UpdateCheckState
    data class Downloading(val manifest: DatasetManifest, val progressPercent: Int) : UpdateCheckState
    data class Verifying(val manifest: DatasetManifest) : UpdateCheckState
    data class Installing(val manifest: DatasetManifest) : UpdateCheckState
    data class Installed(val version: String, val entryCount: Int = 0) : UpdateCheckState
    data class Error(val message: String, val isOfflineOrUnconfigured: Boolean = false) : UpdateCheckState
}

enum class RestoreStrategy {
    MERGE,
    REPLACE
}

data class BackupValidationResult(
    val isValid: Boolean,
    val backupFormatVersion: Int = 0,
    val exportedAt: String = "",
    val installedDatasetVersion: String = "",
    val reviewCount: Int = 0,
    val favoriteCount: Int = 0,
    val collectionCount: Int = 0,
    val achievementCount: Int = 0,
    val orphanedWordIds: List<String> = emptyList(),
    val ownedCosmeticCount: Int = 0,
    val missingSourceModules: List<String> = emptyList(),
    val errorMessage: String? = null
)

sealed interface RestoreResult {
    data class Success(
        val restoredReviews: Int,
        val restoredFavorites: Int,
        val restoredCollections: Int,
        val orphanedWordCount: Int,
        val restoredCosmeticsCount: Int = 0,
        val missingSourceModules: List<String> = emptyList()
    ) : RestoreResult

    data class Failure(val reason: String) : RestoreResult
}
