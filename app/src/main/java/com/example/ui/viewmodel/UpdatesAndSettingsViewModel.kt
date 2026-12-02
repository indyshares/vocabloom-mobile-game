package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.Accent
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.AudioChannel
import com.example.domain.model.BackupValidationResult
import com.example.domain.model.DatasetManifest
import com.example.domain.model.GraphicsDiagnosticsReport
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.InstalledDataset
import com.example.domain.model.MotionQuality
import com.example.domain.model.RestoreResult
import com.example.domain.model.RestoreStrategy
import com.example.domain.model.SourceModuleUiRow
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiSfxEvent
import com.example.domain.model.UpdateCheckState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpdatesAndSettingsUiState(
    val settings: AppSettings = AppSettings(),
    val installedDataset: InstalledDataset? = null,
    val updateState: UpdateCheckState = UpdateCheckState.Idle,
    val hasUpdateAvailable: Boolean = false,
    val sourceModuleRows: List<SourceModuleUiRow> = emptyList(),
    val databaseBytes: Long = 0L,
    val cachedMediaBytes: Long = 0L,
    val sourceGameStorageBytes: Long = 0L,
    val statusBanner: String? = null,
    val pendingRestoreUri: Uri? = null,
    val pendingRestoreValidation: BackupValidationResult? = null
)

class UpdatesAndSettingsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val storageFlow = MutableStateFlow(Triple(0L, 0L, 0L))
    private val statusBannerFlow = MutableStateFlow<String?>(null)
    private val pendingRestoreFlow = MutableStateFlow<Pair<Uri?, BackupValidationResult?>>(null to null)

    private val coreUpdateFlow = combine(
        container.settingsRepository.settings,
        container.datasetRepository.observeInstalledDataset(),
        container.datasetRepository.updateState,
        container.datasetRepository.hasUpdateAvailable,
        container.sourceGamePackageManager.observeModuleRows()
    ) { settings, dataset, updateState, hasUpdate, moduleRows ->
        arrayOf(settings, dataset, updateState, hasUpdate, moduleRows)
    }

    val uiState: StateFlow<UpdatesAndSettingsUiState> = combine(
        coreUpdateFlow,
        storageFlow,
        statusBannerFlow,
        pendingRestoreFlow
    ) { core, storage, banner, pendingRestore ->
        val settings = core[0] as AppSettings
        val dataset = core[1] as InstalledDataset?
        val updateState = core[2] as UpdateCheckState
        val hasUpdate = core[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val moduleRows = core[4] as List<SourceModuleUiRow>

        UpdatesAndSettingsUiState(
            settings = settings,
            installedDataset = dataset,
            updateState = updateState,
            hasUpdateAvailable = hasUpdate,
            sourceModuleRows = moduleRows,
            databaseBytes = storage.first,
            cachedMediaBytes = storage.second,
            sourceGameStorageBytes = storage.third,
            statusBanner = banner,
            pendingRestoreUri = pendingRestore.first,
            pendingRestoreValidation = pendingRestore.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UpdatesAndSettingsUiState())

    init {
        viewModelScope.launch {
            container.sourceGamePackageManager.ensureCorePackageRegistered()
            refreshStorageUsage()
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            val (dbBytes, mediaBytes) = container.datasetRepository.getStorageUsageBytes()
            val sgBytes = container.sourceGamePackageManager.getSourceGameStorageBytes()
            storageFlow.value = Triple(dbBytes, mediaBytes, sgBytes)
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            container.datasetRepository.checkForUpdates()
            container.sourceGamePackageManager.refreshRemoteCatalog()
        }
    }

    fun refreshAllUpdates() {
        viewModelScope.launch {
            container.datasetRepository.checkForUpdates()
            container.sourceGamePackageManager.refreshRemoteCatalog()
            refreshStorageUsage()
        }
    }

    fun updateAllModulesAndVocab() {
        viewModelScope.launch {
            if (uiState.value.hasUpdateAvailable || uiState.value.updateState is UpdateCheckState.UpdateAvailable) {
                container.datasetRepository.syncFromLiveTables()
            }
            uiState.value.sourceModuleRows
                .filter { it.hasUpdateAvailable }
                .forEach { row ->
                    container.sourceGamePackageManager.startOrResumeDownload(row.manifest.moduleId)
                }
            refreshStorageUsage()
        }
    }

    fun downloadOrResumeModule(moduleId: String) {
        container.sourceGamePackageManager.startOrResumeDownload(moduleId)
    }

    fun pauseModule(moduleId: String) {
        container.sourceGamePackageManager.pauseDownload(moduleId)
    }

    fun cancelModule(moduleId: String) {
        container.sourceGamePackageManager.cancelDownload(moduleId)
    }

    fun retryModule(moduleId: String) {
        container.sourceGamePackageManager.retryDownload(moduleId)
    }

    fun rollbackModule(moduleId: String) {
        viewModelScope.launch {
            val res = container.sourceGamePackageManager.rollbackModule(moduleId)
            refreshStorageUsage()
            statusBannerFlow.value = res.fold(
                onSuccess = { "ย้อนกลับแพ็กเกจ ${it.moduleId} เป็น v${it.version} แล้ว" },
                onFailure = { it.message ?: "Rollback failed" }
            )
        }
    }

    fun removeOptionalModule(moduleId: String) {
        viewModelScope.launch {
            val res = container.sourceGamePackageManager.removeOptionalModule(moduleId)
            refreshStorageUsage()
            statusBannerFlow.value = res.fold(
                onSuccess = { freed -> "ลบแพ็กเกจเสริม $moduleId แล้ว (คืนพื้นที่ ${freed / 1024} KB)" },
                onFailure = { it.message ?: "Remove failed" }
            )
        }
    }

    fun downloadAndInstall(manifest: DatasetManifest) {
        viewModelScope.launch {
            container.datasetRepository.downloadAndInstallUpdate(manifest)
            refreshStorageUsage()
        }
    }

    fun syncFromLiveTables() {
        viewModelScope.launch {
            container.datasetRepository.syncFromLiveTables()
            container.gameAudioManager.playUiSfx(UiSfxEvent.DOWNLOAD_COMPLETE)
            refreshStorageUsage()
        }
    }

    fun clearMediaCache() {
        viewModelScope.launch {
            val freed = container.datasetRepository.clearDownloadedMediaCache()
            refreshStorageUsage()
            statusBannerFlow.value = "Cleared ${freed / 1024} KB of cached pronunciation media."
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { container.settingsRepository.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
    }

    fun setPreferredAccent(accent: Accent) {
        viewModelScope.launch { container.settingsRepository.setPreferredAccent(accent) }
    }

    fun setSoundEffects(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setSoundEffectsEnabled(enabled) }
    }

    fun setAutoPlayPronunciation(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAutoPlayPronunciation(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { container.settingsRepository.setSpeechRate(rate) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAutoCheckUpdates(enabled) }
    }

    fun setAutoDownloadUpdates(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAutoDownloadUpdates(enabled) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setWifiOnlyDownloads(enabled) }
    }

    fun setAllowMobileDataUpdates(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAllowMobileDataUpdates(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setDailyGoalCards(goal: Int) {
        viewModelScope.launch { container.settingsRepository.setDailyGoalCards(goal) }
    }

    fun setDeviceStoragePermission(granted: Boolean, treeUri: String? = null) {
        viewModelScope.launch {
            container.settingsRepository.setDeviceStoragePermission(granted, treeUri)
        }
    }

    // Audio Mixer & Motion Quality Controls
    fun setMuteAllAudio(muted: Boolean) {
        viewModelScope.launch { container.settingsRepository.setMuteAllAudio(muted) }
    }

    fun setBgmEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setBgmEnabled(enabled) }
    }

    fun setUiSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setUiSfxEnabled(enabled) }
    }

    fun setGameplaySfxEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setGameplaySfxEnabled(enabled) }
    }

    fun setMascotAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setMascotAudioEnabled(enabled) }
    }

    fun setAmbientAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAmbientAudioEnabled(enabled) }
    }

    fun setMasterVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setMasterVolume(volume) }
    }

    fun setBgmVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setBgmVolume(volume) }
    }

    fun setUiSfxVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setUiSfxVolume(volume) }
    }

    fun setGameplaySfxVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setGameplaySfxVolume(volume) }
    }

    fun setMascotAudioVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setMascotAudioVolume(volume) }
    }

    fun setAmbientVolume(volume: Float) {
        viewModelScope.launch { container.settingsRepository.setAmbientVolume(volume) }
    }

    fun setActiveAmbientSound(sound: AmbientSoundId) {
        viewModelScope.launch {
            container.settingsRepository.setActiveAmbientSound(sound)
            if (sound != AmbientSoundId.NONE && !uiState.value.settings.ambientAudioEnabled) {
                container.settingsRepository.setAmbientAudioEnabled(true)
            }
        }
    }

    fun setMotionQuality(quality: MotionQuality) {
        viewModelScope.launch { container.settingsRepository.setMotionQuality(quality) }
    }

    fun setGraphicsProfileMode(mode: GraphicsProfileMode) {
        viewModelScope.launch {
            container.settingsRepository.setGraphicsProfileMode(mode)
            container.resolveGraphicsRuntimeConfig(mode)
        }
    }

    fun buildGraphicsDiagnosticsReport(appVersion: String = "2.2.0"): GraphicsDiagnosticsReport =
        container.buildGraphicsDiagnosticsReport(
            mode = uiState.value.settings.graphicsProfileMode,
            appVersion = appVersion
        )

    fun notifyDiagnosticsAction(message: String) {
        statusBannerFlow.value = message
    }

    fun previewAudioChannel(channel: AudioChannel) {
        container.gameAudioManager.previewChannel(channel)
    }

    fun exportBackupTo(uri: Uri) {
        viewModelScope.launch {
            val result = container.backupRepository.exportBackup(uri)
            statusBannerFlow.value = result.fold(
                onSuccess = {
                    container.gameAudioManager.playUiSfx(UiSfxEvent.BACKUP_COMPLETE)
                    it
                },
                onFailure = { "Export failed: ${it.message}" }
            )
        }
    }

    fun inspectBackupForRestore(uri: Uri) {
        viewModelScope.launch {
            val validation = container.backupRepository.validateBackup(uri)
            if (validation.isValid) {
                pendingRestoreFlow.value = uri to validation
            } else {
                pendingRestoreFlow.value = null to null
                statusBannerFlow.value = validation.errorMessage ?: "Backup file is invalid."
            }
        }
    }

    fun confirmRestore(strategy: RestoreStrategy) {
        val uri = pendingRestoreFlow.value.first ?: return
        viewModelScope.launch {
            val result = container.backupRepository.restoreBackup(uri, strategy)
            pendingRestoreFlow.value = null to null
            statusBannerFlow.value = when (result) {
                is RestoreResult.Success -> {
                    container.gameAudioManager.playUiSfx(UiSfxEvent.BACKUP_COMPLETE)
                    val orphanNote = if (result.orphanedWordCount > 0) {
                        " (${result.orphanedWordCount} archived word IDs preserved)"
                    } else ""
                    val cosNote = if (result.restoredCosmeticsCount > 0) {
                        ", ${result.restoredCosmeticsCount} cosmetics"
                    } else ""
                    val missingModNote = if (result.missingSourceModules.isNotEmpty()) {
                        " — Optional packs to re-download: ${result.missingSourceModules.joinToString(", ")}"
                    } else ""
                    "Restored ${result.restoredReviews} reviews, ${result.restoredFavorites} favorites$cosNote$orphanNote$missingModNote."
                }
                is RestoreResult.Failure -> result.reason
            }
        }
    }

    fun cancelPendingRestore() {
        pendingRestoreFlow.value = null to null
    }

    fun dismissBanner() {
        statusBannerFlow.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UpdatesAndSettingsViewModel(container) as T
    }
}
