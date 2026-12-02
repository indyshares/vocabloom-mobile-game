package com.example.domain.model

enum class SourceGameModuleId(
    val id: String,
    val titleTh: String,
    val titleEn: String,
    val isOptional: Boolean
) {
    CORE("source_game_core", "ชุดหลักเกมและเสียง CC0", "Source Game Core & Audio", false),
    COSMETICS("source_game_cosmetics", "ชุดคอสเมติกและเอฟเฟกต์", "Cosmetics & Animations Pack", true),
    AUDIO("source_game_audio", "ชุดเสียงเสริมและซาวด์แพ็ก", "Extended Sound Packs", true),
    SCENES("source_game_scenes", "ชุดฉากการเรียนรู้และพื้นหลัง", "Learning Scenes & Parallax", true),
    SOUND_ACADEMY_CORE("sound_academy_core", "Sound Academy หลักสูตรสัทศาสตร์ (Core)", "Sound Academy Core Course", false),
    SOUND_ACADEMY_UK_AUDIO("sound_academy_uk_audio", "ชุดเสียงอังกฤษ (SSBE / RP)", "Sound Academy British (SSBE/RP) Audio", true),
    SOUND_ACADEMY_US_AUDIO("sound_academy_us_audio", "ชุดเสียงอเมริกัน (General American)", "Sound Academy American (GA) Audio", true),
    SOUND_ACADEMY_ILLUSTRATIONS("sound_academy_illustrations", "ชุดภาพประกอบการออกเสียง", "Sound Academy Illustrations", true);

    companion object {
        fun fromId(raw: String): SourceGameModuleId? = entries.firstOrNull { it.id == raw }
    }
}

enum class SourceAssetType {
    IMAGE,
    ANIMATION,
    AUDIO,
    SCENE
}

data class SourceAssetEntry(
    val assetId: String,
    val assetType: SourceAssetType,
    val category: String,
    val filePath: String,
    val fileSize: Long,
    val fileHash: String,
    val assetVersion: String,
    val minimumPackageVersion: String,
    val licenseId: String,
    val isRequired: Boolean,
    val isBundledFallbackAvailable: Boolean = true
)

data class ContentModuleManifest(
    val moduleId: String,
    val nameTh: String,
    val nameEn: String,
    val version: String,
    val releaseSeq: Long = 0L,
    val schemaVersion: Int = 1,
    val minAppVersion: String = "1.0.0",
    val maxAppVersion: String = "",
    val packagePath: String = "",
    val packageUrl: String = "",
    val packageSizeBytes: Long = 0L,
    val sha256: String = "",
    val signatureSha256: String = "",
    val publishedAt: String = "",
    val releaseNotes: String = "",
    val newAudioCount: Int = 0,
    val updatedAudioCount: Int = 0,
    val newAnimationCount: Int = 0,
    val updatedAnimationCount: Int = 0,
    val isOptional: Boolean = true,
    val assets: List<SourceAssetEntry> = emptyList()
)

data class InstalledSourcePackage(
    val moduleId: String,
    val version: String,
    val releaseSeq: Long = 0L,
    val previousVersion: String? = null,
    val activeDirPath: String,
    val previousDirPath: String? = null,
    val checksumSha256: String,
    val packageSizeBytes: Long,
    val installedAtMs: Long,
    val isOptional: Boolean,
    val newAudioCount: Int = 0,
    val updatedAudioCount: Int = 0,
    val newAnimationCount: Int = 0,
    val updatedAnimationCount: Int = 0
)

data class ContentUpdateHistoryEntry(
    val id: String,
    val targetType: String, // "VOCABULARY" or "SOURCE_GAME"
    val packageId: String,
    val fromVersion: String,
    val toVersion: String,
    val newAudioCount: Int,
    val updatedAudioCount: Int,
    val newAnimationCount: Int,
    val updatedAnimationCount: Int,
    val releaseNotes: String,
    val status: String, // "INSTALLED", "ROLLED_BACK", "FAILED", "REMOVED"
    val timestampMs: Long
)

sealed interface ModuleDownloadState {
    data object Idle : ModuleDownloadState
    data object Queued : ModuleDownloadState
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : ModuleDownloadState
    data class Paused(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : ModuleDownloadState
    data object Verifying : ModuleDownloadState
    data object Installing : ModuleDownloadState
    data class Installed(val version: String) : ModuleDownloadState
    data class Failed(val reason: String, val canRetry: Boolean = true) : ModuleDownloadState
    data class PackageNotReady(val version: String, val reason: String) : ModuleDownloadState
}

data class SourceModuleUiRow(
    val manifest: ContentModuleManifest,
    val installed: InstalledSourcePackage?,
    val downloadState: ModuleDownloadState,
    val hasUpdateAvailable: Boolean,
    val isInstalledOnDisk: Boolean,
    val canRollback: Boolean
)

enum class AssetPartStatus {
    READY_LOCAL,          // Bundled / Downloaded asset verified on disk
    FALLBACK_PROCEDURAL,  // Procedural Vector/Canvas/CC0 synth active; studio binary optional
    MISSING_OPTIONAL      // Optional module not installed & no external binary on disk
}

data class AssetReadinessItem(
    val itemId: String,
    val nameTh: String,
    val nameEn: String,
    val category: String,
    val moduleId: String,
    val rarity: String,
    val imageStatus: AssetPartStatus,
    val animationStatus: AssetPartStatus,
    val audioStatus: AssetPartStatus,
    val missingDetails: String
)
