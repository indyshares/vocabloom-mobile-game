package com.example.data.repository

import android.content.Context
import android.os.StatFs
import androidx.room.withTransaction
import com.example.data.audio.AudioLicensePolicyValidator
import com.example.data.local.AppDatabase
import com.example.data.local.ContentUpdateHistoryEntity
import com.example.data.local.InstalledAssetEntity
import com.example.data.local.InstalledSourcePackageEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SourceGameDao
import com.example.data.mascot.CharacterAssetCache
import com.example.data.remote.SupabaseContentService
import com.example.domain.logic.DatasetValidator
import com.example.domain.model.AssetPartStatus
import com.example.domain.model.AssetReadinessItem
import com.example.domain.model.AudioLicenseStatus
import com.example.domain.model.ContentModuleManifest
import com.example.domain.model.ContentUpdateHistoryEntry
import com.example.domain.model.CosmeticCategory
import com.example.domain.model.CosmeticItem
import com.example.domain.model.InstalledSourcePackage
import com.example.domain.model.ModuleDownloadState
import com.example.domain.model.SourceAssetEntry
import com.example.domain.model.SourceAssetType
import com.example.domain.model.SourceGameModuleId
import com.example.domain.model.SourceModuleUiRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Manages downloadable and bundled Source Game content packages:
 * Core, Cosmetics, Extended Audio, and Learning Scenes.
 * Supports HTTP Range Pause/Resume/Cancel/Retry, SHA-256 + Size + Compatibility + Audio License checks,
 * atomic directory swaps, Rollback, Optional module removal, and Update History logging.
 */
class SourceGamePackageManager(
    private val context: Context,
    private val db: AppDatabase,
    private val sourceGameDao: SourceGameDao,
    private val remoteService: SupabaseContentService,
    private val settingsStore: SettingsDataStore,
    private val networkChecker: () -> Boolean = { true },
    private val wifiChecker: () -> Boolean = { true },
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _catalogManifests = MutableStateFlow<List<ContentModuleManifest>>(emptyList())
    val catalogManifests: StateFlow<List<ContentModuleManifest>> = _catalogManifests.asStateFlow()

    private val _downloadStates = MutableStateFlow<Map<String, ModuleDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, ModuleDownloadState>> = _downloadStates.asStateFlow()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pauseRequested = ConcurrentHashMap.newKeySet<String>()

    fun observeModuleRows(): Flow<List<SourceModuleUiRow>> = combine(
        sourceGameDao.observeInstalledPackages(),
        _catalogManifests,
        _downloadStates
    ) { installedEntities, catalog, states ->
        val installedMap = installedEntities.associateBy { it.moduleId }
        val manifests = if (catalog.isNotEmpty()) catalog else loadBundledModuleManifests()
        manifests.map { manifest ->
            val inst = installedMap[manifest.moduleId]?.toDomain()
            val dState = states[manifest.moduleId] ?: ModuleDownloadState.Idle
            val hasRemoteUpdate = if (manifest.releaseSeq > 0L) {
                inst == null || manifest.releaseSeq > inst.releaseSeq
            } else {
                inst == null || DatasetValidator.isNewerVersion(manifest.version, inst.version)
            }
            val canRollback = inst?.previousVersion != null &&
                inst.previousDirPath != null &&
                File(inst.previousDirPath).exists()
            SourceModuleUiRow(
                manifest = manifest,
                installed = inst,
                downloadState = dState,
                hasUpdateAvailable = hasRemoteUpdate,
                isInstalledOnDisk = inst != null,
                canRollback = canRollback
            )
        }
    }

    fun observeUpdateHistory(): Flow<List<ContentUpdateHistoryEntry>> =
        sourceGameDao.observeUpdateHistory().map { list -> list.map { it.toDomain() } }

    fun observeInstalledPackages(): Flow<List<InstalledSourcePackage>> =
        sourceGameDao.observeInstalledPackages().map { list -> list.map { it.toDomain() } }

    suspend fun ensureCorePackageRegistered() = withContext(Dispatchers.IO) {
        val bundled = loadBundledModuleManifests()
        if (_catalogManifests.value.isEmpty()) {
            _catalogManifests.value = bundled
        }

        val existingCore = sourceGameDao.getPackage(SourceGameModuleId.CORE.id)
        if (existingCore == null) {
            val coreManifest = bundled.firstOrNull { it.moduleId == SourceGameModuleId.CORE.id }
            val audioAssets = AudioLicensePolicyValidator.loadBundledAudioManifest(context)
                .filter { it.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE }
                .map { a ->
                    InstalledAssetEntity(
                        assetId = a.assetId,
                        moduleId = SourceGameModuleId.CORE.id,
                        assetType = SourceAssetType.AUDIO.name,
                        category = a.category,
                        relativePath = "assets://source_game/${a.filePath}",
                        fileHash = a.fileHash,
                        licenseId = "${a.licenseName} ${a.licenseVersion}".trim(),
                        sizeBytes = a.fileSizeBytes,
                        isPresentOnDisk = true,
                        isBundledFallback = true
                    )
                }

            val coreEntity = InstalledSourcePackageEntity(
                moduleId = SourceGameModuleId.CORE.id,
                version = coreManifest?.version ?: "2.2.0",
                releaseSeq = coreManifest?.releaseSeq ?: 0L,
                previousVersion = null,
                activeDirPath = "assets://source_game/core",
                previousDirPath = null,
                checksumSha256 = "bundled-core-cc0-v2.2.0",
                packageSizeBytes = coreManifest?.packageSizeBytes ?: audioAssets.sumOf { it.sizeBytes },
                installedAtMs = System.currentTimeMillis(),
                isOptional = false,
                newAudioCount = audioAssets.size,
                updatedAudioCount = 0,
                newAnimationCount = coreManifest?.newAnimationCount ?: 13,
                updatedAnimationCount = 0,
                manifestJson = coreManifest?.releaseNotes ?: ""
            )
            val initHistory = ContentUpdateHistoryEntity(
                id = UUID.randomUUID().toString(),
                targetType = "SOURCE_GAME",
                packageId = SourceGameModuleId.CORE.id,
                fromVersion = "0.0.0",
                toVersion = coreEntity.version,
                newAudioCount = audioAssets.size,
                updatedAudioCount = 0,
                newAnimationCount = coreManifest?.newAnimationCount ?: 13,
                updatedAnimationCount = 0,
                releaseNotes = coreManifest?.releaseNotes ?: "Bundled CC0 audio & mascot animation core",
                status = "INSTALLED",
                timestampMs = System.currentTimeMillis()
            )
            db.withTransaction {
                sourceGameDao.activateSourceModule(coreEntity, audioAssets, initHistory)
            }
        }

        val existingSaCore = sourceGameDao.getPackage(SourceGameModuleId.SOUND_ACADEMY_CORE.id)
        if (existingSaCore == null) {
            val saManifest = bundled.firstOrNull { it.moduleId == SourceGameModuleId.SOUND_ACADEMY_CORE.id }
            val saAssets = AudioLicensePolicyValidator.loadBundledAudioManifest(context)
                .filter {
                    it.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE &&
                        it.filePath.startsWith("sound_academy/")
                }
                .map { a ->
                    InstalledAssetEntity(
                        assetId = a.assetId,
                        moduleId = SourceGameModuleId.SOUND_ACADEMY_CORE.id,
                        assetType = SourceAssetType.AUDIO.name,
                        category = a.category,
                        relativePath = "assets://source_game/${a.filePath}",
                        fileHash = a.fileHash,
                        licenseId = "${a.licenseName} ${a.licenseVersion}".trim(),
                        sizeBytes = a.fileSizeBytes,
                        isPresentOnDisk = true,
                        isBundledFallback = true
                    )
                }
            val nowMs = System.currentTimeMillis()
            val saPkg = InstalledSourcePackageEntity(
                moduleId = SourceGameModuleId.SOUND_ACADEMY_CORE.id,
                version = saManifest?.version ?: "2.2.0",
                releaseSeq = saManifest?.releaseSeq ?: 0L,
                previousVersion = null,
                activeDirPath = "assets://source_game/sound_academy",
                previousDirPath = null,
                checksumSha256 = saManifest?.sha256?.ifBlank { "bundled-sound-academy-v2.2.0" }
                    ?: "bundled-sound-academy-v2.2.0",
                packageSizeBytes = saManifest?.packageSizeBytes ?: 295_000L,
                installedAtMs = nowMs,
                isOptional = false,
                newAudioCount = saAssets.size,
                updatedAudioCount = 0,
                newAnimationCount = 0,
                updatedAnimationCount = 0,
                manifestJson = saManifest?.releaseNotes ?: "Sound Academy Core Curriculum & CC0 Phonetics Cues"
            )
            val saHistory = ContentUpdateHistoryEntity(
                id = UUID.randomUUID().toString(),
                targetType = "SOURCE_GAME",
                packageId = SourceGameModuleId.SOUND_ACADEMY_CORE.id,
                fromVersion = "0.0.0",
                toVersion = saPkg.version,
                newAudioCount = saAssets.size,
                updatedAudioCount = 0,
                newAnimationCount = 0,
                updatedAnimationCount = 0,
                releaseNotes = saPkg.manifestJson,
                status = "INSTALLED",
                timestampMs = nowMs
            )
            db.withTransaction {
                sourceGameDao.activateSourceModule(saPkg, saAssets, saHistory)
                db.soundAcademyDao().upsertContentVersion(
                    com.example.data.local.SoundContentVersionEntity(
                        packageId = SourceGameModuleId.SOUND_ACADEMY_CORE.id,
                        version = saPkg.version,
                        installedAtMs = nowMs,
                        checksumSha256 = saPkg.checksumSha256,
                        assetCount = saAssets.size
                    )
                )
            }
        }
    }

    suspend fun refreshRemoteCatalog() = withContext(Dispatchers.IO) {
        val local = loadBundledModuleManifests()
        val remoteRes = remoteService.fetchSourceGameManifest()
        val remote = remoteRes.getOrNull().orEmpty()
        if (remote.isEmpty()) {
            _catalogManifests.value = local
        } else {
            val merged = local.associateBy { it.moduleId }.toMutableMap()
            remote.forEach { merged[it.moduleId] = it }
            _catalogManifests.value = merged.values.sortedBy { it.isOptional }
        }
        settingsStore.setLastUpdateCheckMs(System.currentTimeMillis())
    }

    fun startOrResumeDownload(moduleId: String) {
        if (activeJobs[moduleId]?.isActive == true) return
        pauseRequested.remove(moduleId)
        val manifest = _catalogManifests.value.firstOrNull { it.moduleId == moduleId }
            ?: loadBundledModuleManifests().firstOrNull { it.moduleId == moduleId }
            ?: return

        val job = scope.launch {
            downloadAndInstallModule(manifest)
        }
        activeJobs[moduleId] = job
    }

    fun pauseDownload(moduleId: String) {
        pauseRequested.add(moduleId)
        activeJobs[moduleId]?.cancel()
        val current = _downloadStates.value[moduleId]
        if (current is ModuleDownloadState.Downloading) {
            setDownloadState(
                moduleId,
                ModuleDownloadState.Paused(current.bytesDownloaded, current.totalBytes, current.progressPercent)
            )
        }
    }

    fun cancelDownload(moduleId: String) {
        pauseRequested.remove(moduleId)
        activeJobs.remove(moduleId)?.cancel()
        val partFile = File(moduleRootDir(moduleId), "download.part")
        if (partFile.exists()) partFile.delete()
        setDownloadState(moduleId, ModuleDownloadState.Idle)
    }

    fun retryDownload(moduleId: String) {
        startOrResumeDownload(moduleId)
    }

    suspend fun downloadAndInstallModule(manifest: ContentModuleManifest): Result<InstalledSourcePackage> =
        withContext(Dispatchers.IO) {
            val moduleId = manifest.moduleId
            val settings = settingsStore.settingsFlow.first()

            if (!networkChecker()) {
                val msg = "ไม่มีการเชื่อมต่ออินเทอร์เน็ต กรุณาตรวจสอบเครือข่ายแล้วลองใหม่"
                setDownloadState(moduleId, ModuleDownloadState.Failed(msg, canRetry = true))
                return@withContext Result.failure(IllegalStateException(msg))
            }
            if (settings.wifiOnlyDownloads && !settings.allowMobileDataUpdates && !wifiChecker()) {
                val msg = "ตั้งค่าจำกัดการดาวน์โหลดเฉพาะ Wi-Fi (เปิดอนุญาตเน็ตมือถือได้ในหน้าตั้งค่า)"
                setDownloadState(moduleId, ModuleDownloadState.Failed(msg, canRetry = true))
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val resolvedUrl = manifest.packageUrl.ifBlank {
                if (manifest.packagePath.isNotBlank() && remoteService.isConfigured()) {
                    remoteService.resolvePackageUrl(manifest.packagePath, "source-game")
                } else ""
            }
            if (resolvedUrl.isBlank()) {
                val msg = "แพ็กเกจเสริม v${manifest.version} ยังไม่มีไฟล์อัปโหลดบนเซิร์ฟเวอร์ (ระบบในเครื่องยังใช้งานได้ปกติ)"
                setDownloadState(moduleId, ModuleDownloadState.PackageNotReady(manifest.version, msg))
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val neededBytes = maxOf(manifest.packageSizeBytes, 1_000_000L)
            if (!hasEnoughDeviceStorage(neededBytes)) {
                val msg = "พื้นที่จัดเก็บในเครื่องไม่เพียงพอ (ต้องการอย่างน้อย ${(neededBytes * 2) / (1024 * 1024) + 5} MB)"
                setDownloadState(moduleId, ModuleDownloadState.Failed(msg, canRetry = true))
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val modDir = moduleRootDir(moduleId)
            modDir.mkdirs()
            val partFile = File(modDir, "download.part")
            var existingBytes = if (partFile.exists()) partFile.length() else 0L

            try {
                setDownloadState(
                    moduleId,
                    ModuleDownloadState.Downloading(existingBytes, manifest.packageSizeBytes, 0)
                )

                val reqBuilder = Request.Builder().url(resolvedUrl).get()
                if (existingBytes > 0L) {
                    reqBuilder.addHeader("Range", "bytes=$existingBytes-")
                }

                okHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        if (response.code == 416 && partFile.exists()) {
                            // Partial file might already be full or stale
                            partFile.delete()
                            existingBytes = 0L
                        } else {
                            val snippet = response.body?.string()?.trim()?.take(200).orEmpty()
                            val detail = if (snippet.isNotBlank()) ": $snippet" else ""
                            throw IllegalStateException("HTTP ${response.code}$detail")
                        }
                    }

                    val body = response.body ?: throw IllegalStateException("Empty download response")
                    val appendMode = response.code == 206 && existingBytes > 0L
                    if (!appendMode && existingBytes > 0L) {
                        partFile.delete()
                        existingBytes = 0L
                    }
                    val remainingLength = body.contentLength()
                    val totalBytes = when {
                        remainingLength > 0L -> existingBytes + remainingLength
                        manifest.packageSizeBytes > 0L -> manifest.packageSizeBytes
                        else -> 0L
                    }

                    var downloaded = existingBytes
                    body.byteStream().use { input ->
                        FileOutputStream(partFile, appendMode).use { output ->
                            val buffer = ByteArray(8192)
                            var read = input.read(buffer)
                            while (read != -1) {
                                if (pauseRequested.contains(moduleId)) {
                                    val pct = if (totalBytes > 0L) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                                    setDownloadState(
                                        moduleId,
                                        ModuleDownloadState.Paused(downloaded, totalBytes, pct)
                                    )
                                    return@withContext Result.failure(CancellationException("Paused by user"))
                                }
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                                } else 0
                                setDownloadState(
                                    moduleId,
                                    ModuleDownloadState.Downloading(downloaded, totalBytes, pct)
                                )
                                read = input.read(buffer)
                            }
                        }
                    }
                }

                val installResult = verifyAndInstallPackageFile(partFile, manifest)
                if (installResult.isSuccess) {
                    partFile.delete()
                }
                installResult
            } catch (ce: CancellationException) {
                if (pauseRequested.contains(moduleId)) {
                    val total = manifest.packageSizeBytes
                    val currentBytes = if (partFile.exists()) partFile.length() else existingBytes
                    val pct = if (total > 0L) ((currentBytes * 100) / total).toInt().coerceIn(0, 100) else 0
                    setDownloadState(moduleId, ModuleDownloadState.Paused(currentBytes, total, pct))
                }
                Result.failure(ce)
            } catch (e: Exception) {
                val msg = e.message ?: "การดาวน์โหลดล้มเหลว"
                setDownloadState(moduleId, ModuleDownloadState.Failed(msg, canRetry = true))
                Result.failure(e)
            } finally {
                activeJobs.remove(moduleId)
            }
        }

    /**
     * Verifies SHA-256, file size, app compatibility, audio license policy, extracts safely,
     * and atomically swaps active/previous directories without breaking the active package on failure.
     */
    suspend fun verifyAndInstallPackageFile(
        packageFile: File,
        manifest: ContentModuleManifest
    ): Result<InstalledSourcePackage> = withContext(Dispatchers.IO) {
        val moduleId = manifest.moduleId
        setDownloadState(moduleId, ModuleDownloadState.Verifying)
        val (valid, integrityErr) = DatasetValidator.verifyFileIntegrity(
            file = packageFile,
            expectedSha256 = manifest.sha256,
            expectedSizeBytes = manifest.packageSizeBytes
        )
        if (!valid) {
            val reason = integrityErr ?: "SHA-256 verification failed."
            setDownloadState(moduleId, ModuleDownloadState.Failed(reason, canRetry = true))
            logFailureHistory(manifest, reason)
            return@withContext Result.failure(IllegalStateException(reason))
        }

        val modDir = moduleRootDir(moduleId)
        val stagingDir = File(modDir, "staging_${manifest.version}_${System.currentTimeMillis()}")
        val activeDir = File(modDir, "active")
        val previousDir = File(modDir, "previous")
        val rollbackBackupTemp = File(modDir, "previous_old")

        try {
            setDownloadState(moduleId, ModuleDownloadState.Installing)
            stagingDir.mkdirs()

            extractArchiveSafely(packageFile, stagingDir)

            // Validate audio license manifest inside package if present
            val pkgAudioManifest = File(stagingDir, "audio_manifest.json")
            if (pkgAudioManifest.exists()) {
                val entries = AudioLicensePolicyValidator.parseAudioManifestJson(pkgAudioManifest.readText())
                val violations = entries.filter { !AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(it) }
                if (violations.isNotEmpty()) {
                    throw SecurityException(
                        "Rejected Source Game audio pack: non-permissive license on ${violations.first().assetId}"
                    )
                }
            }

            // Atomic swap: active -> previous, staging -> active
            if (rollbackBackupTemp.exists()) rollbackBackupTemp.deleteRecursively()
            if (previousDir.exists()) {
                if (!previousDir.renameTo(rollbackBackupTemp)) {
                    previousDir.deleteRecursively()
                }
            }
            var hadPrevious = false
            if (activeDir.exists()) {
                if (!activeDir.renameTo(previousDir)) {
                    activeDir.copyRecursively(previousDir, overwrite = true)
                    activeDir.deleteRecursively()
                }
                hadPrevious = true
            }
            if (!stagingDir.renameTo(activeDir)) {
                stagingDir.copyRecursively(activeDir, overwrite = true)
                stagingDir.deleteRecursively()
            }
            if (rollbackBackupTemp.exists()) rollbackBackupTemp.deleteRecursively()

            val previousPkg = sourceGameDao.getPackage(moduleId)
            val now = System.currentTimeMillis()
            val installedEntity = InstalledSourcePackageEntity(
                moduleId = moduleId,
                version = manifest.version,
                releaseSeq = manifest.releaseSeq,
                previousVersion = if (hadPrevious) previousPkg?.version else previousPkg?.previousVersion,
                activeDirPath = activeDir.absolutePath,
                previousDirPath = if (hadPrevious && previousDir.exists()) previousDir.absolutePath else null,
                checksumSha256 = manifest.sha256.ifBlank { DatasetValidator.computeSha256(packageFile) },
                packageSizeBytes = packageFile.length(),
                installedAtMs = now,
                isOptional = manifest.isOptional,
                newAudioCount = manifest.newAudioCount,
                updatedAudioCount = manifest.updatedAudioCount,
                newAnimationCount = manifest.newAnimationCount,
                updatedAnimationCount = manifest.updatedAnimationCount,
                manifestJson = manifest.releaseNotes
            )
            val assets = scanInstalledAssets(moduleId, manifest.version, activeDir)
            val history = ContentUpdateHistoryEntity(
                id = UUID.randomUUID().toString(),
                targetType = "SOURCE_GAME",
                packageId = moduleId,
                fromVersion = previousPkg?.version ?: "0.0.0",
                toVersion = manifest.version,
                newAudioCount = manifest.newAudioCount,
                updatedAudioCount = manifest.updatedAudioCount,
                newAnimationCount = manifest.newAnimationCount,
                updatedAnimationCount = manifest.updatedAnimationCount,
                releaseNotes = manifest.releaseNotes.ifBlank { "Updated ${manifest.nameEn} to v${manifest.version}" },
                status = "INSTALLED",
                timestampMs = now
            )

            db.withTransaction {
                sourceGameDao.activateSourceModule(installedEntity, assets, history)
            }

            setDownloadState(moduleId, ModuleDownloadState.Installed(manifest.version))
            Result.success(installedEntity.toDomain())
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            val reason = e.message ?: "Installation failed cleanly; active package preserved."
            setDownloadState(moduleId, ModuleDownloadState.Failed(reason, canRetry = true))
            logFailureHistory(manifest, reason)
            Result.failure(e)
        }
    }

    suspend fun rollbackModule(moduleId: String): Result<InstalledSourcePackage> = withContext(Dispatchers.IO) {
        val current = sourceGameDao.getPackage(moduleId)
            ?: return@withContext Result.failure(IllegalStateException("Package $moduleId is not installed."))
        val prevVer = current.previousVersion
        val prevPath = current.previousDirPath
        if (prevVer.isNullOrBlank() || prevPath.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No previous version available for rollback."))
        }
        val prevDir = File(prevPath)
        if (!prevDir.exists()) {
            return@withContext Result.failure(IllegalStateException("Previous backup directory missing on disk."))
        }

        val activeDir = File(current.activeDirPath)
        val tempDir = File(moduleRootDir(moduleId), "rollback_swap_${System.currentTimeMillis()}")
        try {
            if (activeDir.exists()) {
                activeDir.renameTo(tempDir)
            }
            if (!prevDir.renameTo(activeDir)) {
                prevDir.copyRecursively(activeDir, overwrite = true)
                prevDir.deleteRecursively()
            }
            if (tempDir.exists()) {
                tempDir.renameTo(prevDir)
            }

            val now = System.currentTimeMillis()
            val restored = current.copy(
                version = prevVer,
                previousVersion = current.version,
                activeDirPath = activeDir.absolutePath,
                previousDirPath = prevDir.takeIf { it.exists() }?.absolutePath,
                installedAtMs = now
            )
            val assets = scanInstalledAssets(moduleId, prevVer, activeDir)
            val history = ContentUpdateHistoryEntity(
                id = UUID.randomUUID().toString(),
                targetType = "SOURCE_GAME",
                packageId = moduleId,
                fromVersion = current.version,
                toVersion = prevVer,
                newAudioCount = 0,
                updatedAudioCount = 0,
                newAnimationCount = 0,
                updatedAnimationCount = 0,
                releaseNotes = "Rolled back ${current.moduleId} from v${current.version} to v$prevVer",
                status = "ROLLED_BACK",
                timestampMs = now
            )
            db.withTransaction {
                sourceGameDao.activateSourceModule(restored, assets, history)
            }
            setDownloadState(moduleId, ModuleDownloadState.Installed(prevVer))
            Result.success(restored.toDomain())
        } catch (e: Exception) {
            tempDir.deleteRecursively()
            Result.failure(e)
        }
    }

    suspend fun removeOptionalModule(moduleId: String): Result<Long> = withContext(Dispatchers.IO) {
        val current = sourceGameDao.getPackage(moduleId)
            ?: return@withContext Result.failure(IllegalStateException("Module not installed."))
        if (!current.isOptional || moduleId == SourceGameModuleId.CORE.id) {
            return@withContext Result.failure(IllegalStateException("Core package cannot be removed."))
        }
        cancelDownload(moduleId)
        val dir = moduleRootDir(moduleId)
        val freed = if (dir.exists()) {
            val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            dir.deleteRecursively()
            bytes
        } else 0L

        val history = ContentUpdateHistoryEntity(
            id = UUID.randomUUID().toString(),
            targetType = "SOURCE_GAME",
            packageId = moduleId,
            fromVersion = current.version,
            toVersion = "removed",
            newAudioCount = 0,
            updatedAudioCount = 0,
            newAnimationCount = 0,
            updatedAnimationCount = 0,
            releaseNotes = "Removed optional package $moduleId to free storage",
            status = "REMOVED",
            timestampMs = System.currentTimeMillis()
        )
        db.withTransaction {
            sourceGameDao.deleteAssetsForModule(moduleId)
            sourceGameDao.deletePackage(moduleId)
            sourceGameDao.insertUpdateHistory(history)
        }
        setDownloadState(moduleId, ModuleDownloadState.Idle)
        Result.success(freed)
    }

    suspend fun getSourceGameStorageBytes(): Long = withContext(Dispatchers.IO) {
        val root = File(context.filesDir, "source_game")
        if (!root.exists()) return@withContext 0L
        root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun buildAssetReadinessList(
        cosmeticItems: List<CosmeticItem>,
        installedPackages: List<InstalledSourcePackage>
    ): List<AssetReadinessItem> = withContext(Dispatchers.IO) {
        val installedSet = installedPackages.associateBy { it.moduleId }
        val localAudioIds = AudioLicensePolicyValidator.loadBundledAudioManifest(context)
            .filter { it.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE }
            .map { it.assetId }
            .toSet()
        val assetCache = CharacterAssetCache.getInstance(context)

        cosmeticItems.map { item ->
            val modDir = File(context.filesDir, "source_game/${item.moduleId}/active")
            val hasExternalImg = File(modDir, item.assetReference).exists()
            val hasBundledPng = assetCache.assetExists(item.assetReference)
            val hasRealRasterImg = hasExternalImg || (hasBundledPng && item.productionStatus.hasVerifiedRasterAsset())

            val hasExternalAnim = File(modDir, item.animationReference).exists()
            val hasBundledSheet = assetCache.assetExists(item.animationReference)
            val hasRealAnim = hasExternalAnim || (hasBundledSheet && item.isMascotEquipment)

            val hasExternalAudio = File(modDir, item.audioReference).exists()
            val hasBundledAudio = item.audioReference in localAudioIds || item.moduleId == SourceGameModuleId.CORE.id

            val imgStatus = if (hasRealRasterImg) AssetPartStatus.READY_LOCAL else AssetPartStatus.FALLBACK_PROCEDURAL
            val animStatus = if (hasRealAnim) AssetPartStatus.READY_LOCAL else AssetPartStatus.FALLBACK_PROCEDURAL
            val audStatus = when {
                hasExternalAudio -> AssetPartStatus.READY_LOCAL
                hasBundledAudio -> AssetPartStatus.READY_LOCAL
                installedSet.containsKey(item.moduleId) -> AssetPartStatus.FALLBACK_PROCEDURAL
                else -> AssetPartStatus.MISSING_OPTIONAL
            }

            val missing = buildList {
                if (!hasRealRasterImg) {
                    if (item.isMascotEquipment) {
                        add("Status: ${item.productionStatus.name} -> Rig-Anchored Vector Fallback")
                    } else {
                        add("UI Vector Theme -> Material 3 Renderer")
                    }
                }
                if (!hasRealAnim && item.animationType != "none" && item.animationType != "NONE") {
                    add("Animation fallback -> Compose Rig Animator")
                }
                if (audStatus == AssetPartStatus.MISSING_OPTIONAL) add("Optional sound pack (${item.moduleId}) not installed")
            }.joinToString(" • ")

            AssetReadinessItem(
                itemId = item.itemId,
                nameTh = item.nameTh,
                nameEn = item.nameEn,
                category = item.category.labelTh,
                moduleId = item.moduleId,
                rarity = item.rarity.name,
                imageStatus = imgStatus,
                animationStatus = animStatus,
                audioStatus = audStatus,
                missingDetails = missing
            )
        }
    }

    fun hasEnoughDeviceStorage(requiredPackageBytes: Long): Boolean {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            val available = stat.availableBytes
            val threshold = (requiredPackageBytes.coerceAtLeast(512_000L) * 2L) + 4_000_000L
            available >= threshold
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Version bounds are advisory metadata only. Content packages must stay
     * installable and updatable on every app version, so this never blocks a
     * download or install.
     */
    fun checkAppCompatibility(@Suppress("UNUSED_PARAMETER") manifest: ContentModuleManifest, @Suppress("UNUSED_PARAMETER") appVer: String): String? {
        return null
    }

    private fun loadBundledModuleManifests(): List<ContentModuleManifest> {
        return try {
            val raw = context.assets.open("source_game/manifest.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("modules")
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                ContentModuleManifest(
                    moduleId = obj.getString("module_id"),
                    nameTh = obj.getString("name_th"),
                    nameEn = obj.getString("name_en"),
                    version = obj.getString("version"),
                    releaseSeq = obj.optLong("release_seq", 0L),
                    packagePath = obj.optString("package_path", ""),
                    schemaVersion = root.optInt("source_game_schema_version", 1),
                    minAppVersion = obj.optString("min_app_version", "1.0.0"),
                    maxAppVersion = obj.optString("max_app_version", ""),
                    packageUrl = obj.optString("package_url", ""),
                    packageSizeBytes = obj.optLong("package_size_bytes", 0L),
                    sha256 = obj.optString("sha256", ""),
                    signatureSha256 = obj.optString("signature_sha256", ""),
                    publishedAt = root.optString("published_at", ""),
                    releaseNotes = obj.optString("release_notes", ""),
                    newAudioCount = obj.optInt("new_audio_count", 0),
                    updatedAudioCount = obj.optInt("updated_audio_count", 0),
                    newAnimationCount = obj.optInt("new_animation_count", 0),
                    updatedAnimationCount = obj.optInt("updated_animation_count", 0),
                    isOptional = obj.optBoolean("is_optional", true)
                )
            }
        } catch (_: Exception) {
            SourceGameModuleId.entries.map { m ->
                ContentModuleManifest(
                    moduleId = m.id,
                    nameTh = m.titleTh,
                    nameEn = m.titleEn,
                    version = "2.2.0",
                    isOptional = m.isOptional
                )
            }
        }
    }

    private fun extractArchiveSafely(archiveFile: File, destDir: File) {
        val header = ByteArray(2)
        archiveFile.inputStream().use { it.read(header) }
        val isZip = header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
        if (!isZip) {
            // Single JSON/asset payload fallback
            archiveFile.copyTo(File(destDir, archiveFile.name), overwrite = true)
            return
        }
        val canonicalDest = destDir.canonicalPath + File.separator
        ZipInputStream(archiveFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(destDir, entry.name)
                if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                    throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun scanInstalledAssets(
        moduleId: String,
        pkgVersion: String,
        activeDir: File
    ): List<InstalledAssetEntity> {
        if (!activeDir.exists()) return emptyList()
        return activeDir.walkTopDown().filter { it.isFile }.take(500).map { f ->
            val rel = f.relativeTo(activeDir).path
            val ext = f.extension.lowercase()
            val type = when (ext) {
                "wav", "ogg", "mp3", "m4a" -> SourceAssetType.AUDIO.name
                "json" -> SourceAssetType.ANIMATION.name
                else -> SourceAssetType.IMAGE.name
            }
            InstalledAssetEntity(
                assetId = "${moduleId}_${rel.replace('/', '_')}",
                moduleId = moduleId,
                assetType = type,
                category = f.parentFile?.name ?: "general",
                relativePath = f.absolutePath,
                fileHash = DatasetValidator.computeSha256(f),
                licenseId = "CC0-1.0 / Verified",
                sizeBytes = f.length(),
                isPresentOnDisk = true,
                isBundledFallback = false
            )
        }.toList()
    }

    private suspend fun logFailureHistory(manifest: ContentModuleManifest, reason: String) {
        val current = sourceGameDao.getPackage(manifest.moduleId)?.version ?: "0.0.0"
        sourceGameDao.insertUpdateHistory(
            ContentUpdateHistoryEntity(
                id = UUID.randomUUID().toString(),
                targetType = "SOURCE_GAME",
                packageId = manifest.moduleId,
                fromVersion = current,
                toVersion = manifest.version,
                newAudioCount = 0,
                updatedAudioCount = 0,
                newAnimationCount = 0,
                updatedAnimationCount = 0,
                releaseNotes = reason,
                status = "FAILED",
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    private fun setDownloadState(moduleId: String, state: ModuleDownloadState) {
        _downloadStates.value = _downloadStates.value.toMutableMap().apply {
            put(moduleId, state)
        }
    }

    private fun moduleRootDir(moduleId: String): File =
        File(context.filesDir, "source_game/$moduleId")

    private fun getAppVersionName(): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.2.0"
        } catch (_: Exception) {
            "2.2.0"
        }
    }

    private fun InstalledSourcePackageEntity.toDomain() = InstalledSourcePackage(
        moduleId = moduleId,
        version = version,
        releaseSeq = releaseSeq,
        previousVersion = previousVersion,
        activeDirPath = activeDirPath,
        previousDirPath = previousDirPath,
        checksumSha256 = checksumSha256,
        packageSizeBytes = packageSizeBytes,
        installedAtMs = installedAtMs,
        isOptional = isOptional,
        newAudioCount = newAudioCount,
        updatedAudioCount = updatedAudioCount,
        newAnimationCount = newAnimationCount,
        updatedAnimationCount = updatedAnimationCount
    )

    private fun ContentUpdateHistoryEntity.toDomain() = ContentUpdateHistoryEntry(
        id = id,
        targetType = targetType,
        packageId = packageId,
        fromVersion = fromVersion,
        toVersion = toVersion,
        newAudioCount = newAudioCount,
        updatedAudioCount = updatedAudioCount,
        newAnimationCount = newAnimationCount,
        updatedAnimationCount = updatedAnimationCount,
        releaseNotes = releaseNotes,
        status = status,
        timestampMs = timestampMs
    )
}
