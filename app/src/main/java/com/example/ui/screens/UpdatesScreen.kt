package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.ModuleDownloadState
import com.example.domain.model.SourceModuleUiRow
import com.example.domain.model.UpdateCheckState
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.UpdatesAndSettingsViewModel
import java.util.Locale

@Composable
fun UpdatesScreen(
    viewModel: UpdatesAndSettingsViewModel,
    onBack: (() -> Unit)? = null,
    onOpenUpdateHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installed = state.installedDataset
    val context = LocalContext.current
    val s = appStrings()
    val c = ClayTheme.colors

    LaunchedEffect(Unit) {
        if (viewModel.uiState.value.updateState is UpdateCheckState.Idle) {
            viewModel.refreshAllUpdates()
        }
    }

    var showStoragePermissionDialog by remember { mutableStateOf(false) }
    var pendingSyncAfterPermission by remember { mutableStateOf(false) }

    val folderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setDeviceStoragePermission(granted = true, treeUri = uri.toString())
            showStoragePermissionDialog = false
            if (pendingSyncAfterPermission) {
                pendingSyncAfterPermission = false
                viewModel.syncFromLiveTables()
            }
        } else {
            pendingSyncAfterPermission = false
        }
    }

    val u = state.updateState
    val isDownloadingOrInstalling = u is UpdateCheckState.Downloading ||
        u is UpdateCheckState.Verifying ||
        u is UpdateCheckState.Installing
    val isChecking = u is UpdateCheckState.Checking
    val showUpdateAction = !isDownloadingOrInstalling && !isChecking &&
        (state.hasUpdateAvailable || u is UpdateCheckState.UpdateAvailable)

    val downloadPercent = when (u) {
        is UpdateCheckState.Downloading -> u.progressPercent
        is UpdateCheckState.Verifying -> 85
        is UpdateCheckState.Installing -> 95
        else -> 0
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            if (onBack != null) {
                ClayTopBar(
                    title = s.get("updates_title"),
                    onBack = onBack,
                    backTestTag = "updates_back_button",
                    backContentDescription = s.get("common_back"),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            } else {
                Text(
                    text = s.get("updates_title"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Main Dataset Status Clay Hero Card
                ClayElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("updates_status_card"),
                    borderColor = if (showUpdateAction) c.primary.copy(alpha = 0.6f) else c.border,
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 26.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when {
                            isChecking -> {
                                CircularProgressIndicator(
                                    color = c.success,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = s.get("updates_checking"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            isDownloadingOrInstalling -> {
                                Surface(
                                    shape = CircleShape,
                                    color = c.primaryContainer,
                                    border = BorderStroke(1.5.dp, c.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = s.format("updates_downloading_simple", "percent" to downloadPercent),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                ClayProgressBar(
                                    progress = (downloadPercent / 100f).coerceIn(0f, 1f),
                                    height = 12.dp,
                                    fillColor = c.primary
                                )
                            }

                            showUpdateAction -> {
                                Surface(
                                    shape = CircleShape,
                                    color = c.primaryContainer,
                                    border = BorderStroke(1.5.dp, c.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = s.get("updates_status_new"),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = s.format("updates_entries_only", "count" to (installed?.entryCount ?: 0)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                val remoteCount = (u as? UpdateCheckState.UpdateAvailable)?.remoteEntryCount
                                if (remoteCount != null && remoteCount > (installed?.entryCount ?: 0)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = c.primaryContainer,
                                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = s.format("updates_remote_count_line", "count" to remoteCount),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = c.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                ClayButton(
                                    text = s.get("updates_download_all_cta"),
                                    onClick = {
                                        if (state.settings.deviceStorageGranted) {
                                            viewModel.syncFromLiveTables()
                                        } else {
                                            pendingSyncAfterPermission = true
                                            showStoragePermissionDialog = true
                                        }
                                    },
                                    style = ClayButtonStyle.PRIMARY,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_download_all_button"),
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            tint = c.onPrimary
                                        )
                                    }
                                )
                            }

                            u is UpdateCheckState.Error -> {
                                Surface(
                                    shape = CircleShape,
                                    color = c.warningContainer,
                                    border = BorderStroke(1.5.dp, c.warning.copy(alpha = 0.55f)),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = c.onWarningContainer,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = s.get("updates_status_error"),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    color = c.textPrimary,
                                    modifier = Modifier.testTag("updates_error_title")
                                )
                                Text(
                                    text = u.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = s.format("updates_entries_only", "count" to (installed?.entryCount ?: 0)),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("updates_entry_count_text")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ClayButton(
                                    text = s.get("updates_retry_cta"),
                                    onClick = { viewModel.refreshAllUpdates() },
                                    style = ClayButtonStyle.PRIMARY,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_retry_check_button"),
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = c.onPrimary
                                        )
                                    }
                                )
                            }

                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = c.successContainer,
                                    border = BorderStroke(1.5.dp, c.success.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = c.onSuccessContainer,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = s.get("updates_status_latest"),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = s.format("updates_entries_only", "count" to (installed?.entryCount ?: 0)),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSuccessContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("updates_entry_count_text")
                                )
                                if (u is UpdateCheckState.Installed) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = c.successContainer,
                                        border = BorderStroke(1.dp, c.success.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = s.format("updates_storage_saved_info", "count" to u.entryCount),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = c.onSuccessContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                if (installed != null) {
                                    Text(
                                        text = "v${installed.version}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Device Storage Permission Status Card
                val storageGranted = state.settings.deviceStorageGranted
                val hasCustomFolder = state.settings.datasetStorageTreeUri != null
                ClayCard(
                    containerColor = if (storageGranted) c.surface else c.warningContainer.copy(alpha = 0.6f),
                    borderColor = if (storageGranted) c.border else c.warning.copy(alpha = 0.6f),
                    lipHeight = 2.dp,
                    shadowElevation = 2.dp,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("updates_storage_permission_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasCustomFolder) Icons.Rounded.FolderOpen else Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = if (storageGranted) c.success else c.onWarningContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = when {
                                !storageGranted -> s.get("updates_storage_status_needed")
                                hasCustomFolder -> s.get("updates_storage_status_folder")
                                else -> s.get("updates_storage_status_granted")
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (storageGranted) c.textPrimary else c.onWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        ClayButton(
                            text = if (storageGranted) s.get("updates_storage_change_cta") else s.get("updates_storage_grant_cta"),
                            onClick = {
                                if (storageGranted) {
                                    pendingSyncAfterPermission = false
                                    folderPermissionLauncher.launch(null)
                                } else {
                                    pendingSyncAfterPermission = false
                                    showStoragePermissionDialog = true
                                }
                            },
                            style = if (storageGranted) ClayButtonStyle.OUTLINE else ClayButtonStyle.PRIMARY,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag(
                                if (storageGranted) "updates_change_storage_button" else "updates_request_storage_button"
                            )
                        )
                    }
                }

                if (u is UpdateCheckState.Error) {
                    ClayCard(
                        containerColor = c.warningContainer,
                        borderColor = c.warning.copy(alpha = 0.5f),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = c.onWarningContainer
                            )
                            Text(
                                text = u.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onWarningContainer
                            )
                        }
                    }
                }

                ClayCard(
                    containerColor = c.surfaceSecondary,
                    lipHeight = 2.dp,
                    shadowElevation = 2.dp,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = c.success
                        )
                        Text(
                            text = s.get("updates_auto_info"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
                }

                // Unified Source Game Content Packages Section
                state.statusBanner?.let { banner ->
                    ClayCard(
                        containerColor = c.successContainer,
                        borderColor = c.success.copy(alpha = 0.45f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSuccessContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.dismissBanner() }) {
                                Text(s.get("common_ok"), color = c.onSuccessContainer)
                            }
                        }
                    }
                }

                val isThai = state.settings.language == AppLanguage.THAI
                val totalStorageMb = (state.databaseBytes + state.cachedMediaBytes + state.sourceGameStorageBytes) / (1024f * 1024f)
                val sourceUpdatesCount = state.sourceModuleRows.count { it.hasUpdateAvailable }

                ClayCard(
                    containerColor = c.surface,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("updates_source_section")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FolderZip, null, tint = c.secondary)
                                Column {
                                    Text(
                                        text = s.get("updates_source_title"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = s.format(
                                            "updates_source_storage_mb",
                                            "mb" to String.format(Locale.US, "%.2f", totalStorageMb)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayButton(
                                text = s.get("updates_refresh_all_cta"),
                                onClick = { viewModel.refreshAllUpdates() },
                                style = ClayButtonStyle.OUTLINE,
                                minHeight = 44.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = c.textPrimary, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f).testTag("updates_refresh_all_button")
                            )
                            ClayButton(
                                text = s.get("updates_history_cta"),
                                onClick = onOpenUpdateHistory,
                                style = ClayButtonStyle.SECONDARY,
                                minHeight = 44.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                leadingIcon = { Icon(Icons.Rounded.History, null, tint = c.onSecondary, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f).testTag("updates_history_button")
                            )
                        }

                        if (sourceUpdatesCount > 0) {
                            ClayButton(
                                text = s.format("updates_source_all_cta", "count" to sourceUpdatesCount),
                                onClick = { viewModel.updateAllModulesAndVocab() },
                                style = ClayButtonStyle.PRIMARY,
                                minHeight = 46.dp,
                                leadingIcon = { Icon(Icons.Rounded.CloudDownload, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.fillMaxWidth().testTag("updates_source_all_button")
                            )
                        }
                    }
                }

                state.sourceModuleRows.forEach { row ->
                    SourceModuleCard(
                        row = row,
                        isThai = isThai,
                        onDownloadOrResume = {
                            if (state.settings.deviceStorageGranted || !row.manifest.isOptional) {
                                viewModel.downloadOrResumeModule(row.manifest.moduleId)
                            } else {
                                pendingSyncAfterPermission = false
                                showStoragePermissionDialog = true
                            }
                        },
                        onPause = { viewModel.pauseModule(row.manifest.moduleId) },
                        onCancel = { viewModel.cancelModule(row.manifest.moduleId) },
                        onRetry = { viewModel.retryModule(row.manifest.moduleId) },
                        onRollback = { viewModel.rollbackModule(row.manifest.moduleId) },
                        onRemoveOptional = { viewModel.removeOptionalModule(row.manifest.moduleId) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showStoragePermissionDialog) {
        ClayDialog(
            onDismissRequest = {
                pendingSyncAfterPermission = false
                showStoragePermissionDialog = false
            },
            title = s.get("updates_storage_perm_title"),
            modifier = Modifier.testTag("updates_storage_permission_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            dismissButton = {
                ClayButton(
                    text = s.get("common_cancel"),
                    onClick = {
                        pendingSyncAfterPermission = false
                        showStoragePermissionDialog = false
                    },
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 46.dp,
                    modifier = Modifier.testTag("updates_storage_deny_button")
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayButton(
                        text = s.get("updates_storage_allow_app"),
                        onClick = {
                            viewModel.setDeviceStoragePermission(granted = true)
                            showStoragePermissionDialog = false
                            if (pendingSyncAfterPermission) {
                                pendingSyncAfterPermission = false
                                viewModel.syncFromLiveTables()
                            }
                        },
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 46.dp,
                        modifier = Modifier.testTag("updates_storage_allow_button")
                    )
                    ClayButton(
                        text = s.get("updates_storage_pick_folder"),
                        onClick = {
                            folderPermissionLauncher.launch(null)
                        },
                        style = ClayButtonStyle.SECONDARY,
                        minHeight = 46.dp,
                        modifier = Modifier.testTag("updates_storage_pick_folder_button")
                    )
                }
            }
        ) {
            Text(
                text = s.get("updates_storage_perm_desc"),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
        }
    }
}

@Composable
private fun SourceModuleCard(
    row: SourceModuleUiRow,
    isThai: Boolean,
    onDownloadOrResume: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRollback: () -> Unit,
    onRemoveOptional: () -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val m = row.manifest
    val dl = row.downloadState
    val sizeKb = (m.packageSizeBytes / 1024L).coerceAtLeast(1L)

    ClayCard(
        containerColor = c.surface,
        borderColor = if (row.hasUpdateAvailable) c.primary.copy(alpha = 0.55f) else c.border,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_module_${m.moduleId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isThai) m.nameTh else m.nameEn,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val verLine = if (row.installed != null) {
                        if (row.hasUpdateAvailable) "v${row.installed.version} → v${m.version}" else "v${row.installed.version}"
                    } else {
                        "v${m.version} • $sizeKb KB"
                    }
                    Text(
                        text = verLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (row.hasUpdateAvailable) c.primary else c.textSecondary
                    )
                }
                ClayStatPill(
                    text = if (m.isOptional) s.get("updates_module_optional") else s.get("updates_module_required"),
                    accentColor = if (m.isOptional) c.secondary else c.success,
                    containerColor = if (m.isOptional) c.secondaryContainer else c.successContainer
                )
            }

            if (m.releaseNotes.isNotBlank()) {
                Text(
                    text = m.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "+${m.newAudioCount} Audio • ~${m.updatedAudioCount} Updated • +${m.newAnimationCount} Anim • $sizeKb KB",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )

            when (dl) {
                is ModuleDownloadState.Downloading -> {
                    ClayProgressBar(progress = (dl.progressPercent / 100f).coerceIn(0f, 1f), height = 8.dp, fillColor = c.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayButton(
                            text = s.get("updates_pause_cta"),
                            onClick = onPause,
                            style = ClayButtonStyle.OUTLINE,
                            minHeight = 42.dp,
                            leadingIcon = { Icon(Icons.Rounded.Pause, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        ClayButton(
                            text = s.get("common_cancel"),
                            onClick = onCancel,
                            style = ClayButtonStyle.ERROR,
                            minHeight = 42.dp,
                            leadingIcon = { Icon(Icons.Rounded.Cancel, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is ModuleDownloadState.Paused -> {
                    ClayProgressBar(progress = (dl.progressPercent / 100f).coerceIn(0f, 1f), height = 8.dp, fillColor = c.warning)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayButton(
                            text = s.get("updates_resume_cta"),
                            onClick = onDownloadOrResume,
                            style = ClayButtonStyle.PRIMARY,
                            minHeight = 42.dp,
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = c.onPrimary, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        ClayButton(
                            text = s.get("common_cancel"),
                            onClick = onCancel,
                            style = ClayButtonStyle.OUTLINE,
                            minHeight = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is ModuleDownloadState.Verifying, is ModuleDownloadState.Installing, ModuleDownloadState.Queued -> {
                    ClayProgressBar(progress = 0.75f, height = 8.dp, fillColor = c.success)
                    Text(s.get("updates_verifying"), style = MaterialTheme.typography.labelSmall, color = c.success)
                }
                is ModuleDownloadState.PackageNotReady -> {
                    Text(dl.reason, style = MaterialTheme.typography.bodySmall, color = c.onWarningContainer)
                    ClayButton(
                        text = s.get("updates_retry_cta"),
                        onClick = onRetry,
                        style = ClayButtonStyle.SECONDARY,
                        minHeight = 44.dp,
                        modifier = Modifier.fillMaxWidth().testTag("source_retry_ready_${m.moduleId}")
                    )
                }
                is ModuleDownloadState.Failed -> {
                    Text(dl.reason, style = MaterialTheme.typography.bodySmall, color = c.error)
                    ClayButton(
                        text = s.get("updates_retry_cta"),
                        onClick = onRetry,
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 44.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (row.hasUpdateAvailable || !row.isInstalledOnDisk) {
                            ClayButton(
                                text = if (row.isInstalledOnDisk) s.get("updates_download_all_cta") else s.get("updates_download_pack_cta"),
                                onClick = onDownloadOrResume,
                                style = ClayButtonStyle.PRIMARY,
                                minHeight = 42.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                leadingIcon = { Icon(Icons.Rounded.CloudDownload, null, tint = c.onPrimary, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("source_download_${m.moduleId}")
                            )
                        } else {
                            ClayStatPill(
                                text = s.get("updates_module_ready"),
                                accentColor = c.success,
                                containerColor = c.successContainer,
                                icon = { Icon(Icons.Rounded.CheckCircle, null, tint = c.onSuccessContainer, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (row.canRollback) {
                            ClayButton(
                                text = s.get("history_rollback_cta"),
                                onClick = onRollback,
                                style = ClayButtonStyle.OUTLINE,
                                minHeight = 42.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                leadingIcon = { Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        if (m.isOptional && row.isInstalledOnDisk) {
                            ClayButton(
                                text = s.get("updates_remove_optional_cta"),
                                onClick = onRemoveOptional,
                                style = ClayButtonStyle.OUTLINE,
                                minHeight = 42.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

