package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.domain.model.Accent
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AudioChannel
import com.example.domain.model.MotionQuality
import com.example.domain.model.RestoreStrategy
import com.example.domain.model.ThemeMode
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClaySwitchRow
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.UpdatesAndSettingsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: UpdatesAndSettingsViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val context = LocalContext.current
    val s = appStrings()
    val c = ClayTheme.colors

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupTo(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.inspectBackupForRestore(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    val appVersion = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: BuildConfig.VERSION_NAME
    } catch (_: Exception) {
        BuildConfig.VERSION_NAME
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            if (onBack != null) {
                ClayTopBar(
                    title = s.get("settings_title"),
                    onBack = onBack,
                    backTestTag = "settings_back_button",
                    backContentDescription = s.get("common_back"),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            } else {
                Text(
                    text = s.get("settings_title"),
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                state.statusBanner?.let { msg ->
                    ClayCard(
                        containerColor = c.successContainer,
                        borderColor = c.success.copy(alpha = 0.45f),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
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

                // Language Switcher (Thai Default / English)
                SettingsSectionCard(title = s.get("settings_language_section")) {
                    Text(
                        text = s.get("settings_language_label"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            ClayFilterChip(
                                selected = settings.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = lang.nativeLabel,
                                selectedColor = c.primary,
                                selectedContainerColor = c.primaryContainer,
                                selectedContentColor = c.onPrimaryContainer,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }

                // Appearance & Theme (System / Light / Dark Clay)
                SettingsSectionCard(title = s.get("settings_appearance_section")) {
                    Text(
                        text = s.get("settings_theme_label"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val (labelKey, modeIcon) = when (mode) {
                                ThemeMode.SYSTEM -> "settings_theme_system" to Icons.Rounded.BrightnessAuto
                                ThemeMode.LIGHT -> "settings_theme_light" to Icons.Rounded.LightMode
                                ThemeMode.DARK -> "settings_theme_dark" to Icons.Rounded.DarkMode
                            }
                            ClayFilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = s.get(labelKey),
                                leadingIcon = {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = s.get("settings_motion_quality_label"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isThai = settings.language == AppLanguage.THAI
                        MotionQuality.entries.forEach { mq ->
                            ClayFilterChip(
                                selected = settings.motionQuality == mq,
                                onClick = { viewModel.setMotionQuality(mq) },
                                label = if (isThai) mq.labelTh else mq.labelEn,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Animation, null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("motion_chip_${mq.name.lowercase()}")
                            )
                        }
                    }

                    GraphicsPerformanceControls(
                        selectedMode = settings.graphicsProfileMode,
                        language = settings.language,
                        onSelectMode = { viewModel.setGraphicsProfileMode(it) },
                        buildReport = { viewModel.buildGraphicsDiagnosticsReport(appVersion) },
                        onNotifyAction = { viewModel.notifyDiagnosticsAction(it) }
                    )
                }

                // Audio & Accent
                SettingsSectionCard(title = s.get("settings_audio_section")) {
                    Text(
                        text = s.get("settings_accent_label"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Accent.entries.forEach { accent ->
                            ClayFilterChip(
                                selected = settings.preferredAccent == accent,
                                onClick = { viewModel.setPreferredAccent(accent) },
                                label = if (accent == Accent.UK) s.get("accent_uk_full") else s.get("accent_us_full"),
                                selectedColor = c.success,
                                selectedContainerColor = c.successContainer,
                                selectedContentColor = c.onSuccessContainer
                            )
                        }
                    }
                    ClaySwitchRow(
                        title = s.get("settings_autoplay_reveal"),
                        checked = settings.autoPlayPronunciation,
                        onCheckedChange = { viewModel.setAutoPlayPronunciation(it) }
                    )
                    ClaySwitchRow(
                        title = s.get("settings_sound_effects"),
                        checked = settings.soundEffectsEnabled,
                        onCheckedChange = { viewModel.setSoundEffects(it) }
                    )
                    Text(
                        text = s.format("settings_voice_speed", "rate" to String.format("%.2f", settings.speechRate)),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary
                    )
                    Slider(
                        value = settings.speechRate,
                        onValueChange = { viewModel.setSpeechRate(it) },
                        valueRange = 0.65f..1.35f,
                        colors = SliderDefaults.colors(
                            thumbColor = c.primary,
                            activeTrackColor = c.primary,
                            inactiveTrackColor = c.surfaceSecondary
                        )
                    )
                }

                // Audio Mixer & Ambient Soundscape (v2.2.0)
                SettingsSectionCard(title = s.get("settings_mixer_section")) {
                    ClaySwitchRow(
                        title = s.get("settings_mute_all"),
                        checked = settings.muteAllAudio,
                        onCheckedChange = { viewModel.setMuteAllAudio(it) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (settings.muteAllAudio) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (settings.muteAllAudio) c.error else c.primary
                            )
                        },
                        modifier = Modifier.testTag("settings_mute_all_switch")
                    )

                    MixerSliderRow(
                        label = s.get("settings_master_volume"),
                        value = settings.masterVolume,
                        onValueChange = { viewModel.setMasterVolume(it) }
                    )

                    MixerChannelRow(
                        title = s.get("settings_channel_bgm"),
                        checked = settings.bgmEnabled,
                        onCheckedChange = { viewModel.setBgmEnabled(it) },
                        volume = settings.bgmVolume,
                        onVolumeChange = { viewModel.setBgmVolume(it) },
                        onPreview = { viewModel.previewAudioChannel(AudioChannel.BGM) },
                        previewTestTag = "audio_preview_bgm"
                    )
                    MixerChannelRow(
                        title = s.get("settings_channel_ui"),
                        checked = settings.uiSfxEnabled,
                        onCheckedChange = { viewModel.setUiSfxEnabled(it) },
                        volume = settings.uiSfxVolume,
                        onVolumeChange = { viewModel.setUiSfxVolume(it) },
                        onPreview = { viewModel.previewAudioChannel(AudioChannel.UI_SFX) },
                        previewTestTag = "audio_preview_ui"
                    )
                    MixerChannelRow(
                        title = s.get("settings_channel_gameplay"),
                        checked = settings.gameplaySfxEnabled,
                        onCheckedChange = { viewModel.setGameplaySfxEnabled(it) },
                        volume = settings.gameplaySfxVolume,
                        onVolumeChange = { viewModel.setGameplaySfxVolume(it) },
                        onPreview = { viewModel.previewAudioChannel(AudioChannel.GAMEPLAY_SFX) },
                        previewTestTag = "audio_preview_gameplay"
                    )
                    MixerChannelRow(
                        title = s.get("settings_channel_mascot"),
                        checked = settings.mascotAudioEnabled,
                        onCheckedChange = { viewModel.setMascotAudioEnabled(it) },
                        volume = settings.mascotAudioVolume,
                        onVolumeChange = { viewModel.setMascotAudioVolume(it) },
                        onPreview = { viewModel.previewAudioChannel(AudioChannel.MASCOT_AUDIO) },
                        previewTestTag = "audio_preview_mascot"
                    )
                    MixerChannelRow(
                        title = s.get("settings_channel_ambient"),
                        checked = settings.ambientAudioEnabled,
                        onCheckedChange = { viewModel.setAmbientAudioEnabled(it) },
                        volume = settings.ambientVolume,
                        onVolumeChange = { viewModel.setAmbientVolume(it) },
                        onPreview = { viewModel.previewAudioChannel(AudioChannel.AMBIENT) },
                        previewTestTag = "audio_preview_ambient"
                    )

                    Text(
                        text = s.get("settings_ambient_soundscape_label"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary
                    )
                    val isThai = settings.language == AppLanguage.THAI
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AmbientSoundId.entries.take(5).forEach { amb ->
                            ClayFilterChip(
                                selected = settings.activeAmbientSound == amb,
                                onClick = { viewModel.setActiveAmbientSound(amb) },
                                label = if (isThai) amb.labelTh else amb.labelEn,
                                leadingIcon = {
                                    Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("ambient_chip_${amb.name.lowercase()}")
                            )
                        }
                    }
                }

                // Updates & Notifications
                SettingsSectionCard(title = s.get("settings_updates_section")) {
                    ClaySwitchRow(
                        title = s.get("settings_auto_check"),
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = { viewModel.setAutoCheckUpdates(it) }
                    )
                    ClaySwitchRow(
                        title = s.get("settings_wifi_only"),
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = { viewModel.setWifiOnlyDownloads(it) }
                    )
                    ClaySwitchRow(
                        title = s.get("settings_mobile_data_updates"),
                        checked = settings.allowMobileDataUpdates,
                        onCheckedChange = { viewModel.setAllowMobileDataUpdates(it) },
                        modifier = Modifier.testTag("settings_mobile_data_switch")
                    )
                    ClaySwitchRow(
                        title = s.get("settings_auto_download"),
                        checked = settings.autoDownloadUpdates,
                        onCheckedChange = { viewModel.setAutoDownloadUpdates(it) }
                    )
                    ClaySwitchRow(
                        title = s.get("settings_notifications"),
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.setNotificationsEnabled(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                viewModel.setNotificationsEnabled(enabled)
                            }
                        }
                    )
                }

                // Storage & Media Cache
                SettingsSectionCard(title = s.get("settings_storage_section")) {
                    Text(
                        text = s.format(
                            "settings_storage_usage",
                            "dbKb" to (state.databaseBytes / 1024),
                            "mediaKb" to (state.cachedMediaBytes / 1024)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Text(
                        text = s.format(
                            "settings_source_storage_usage",
                            "sourceKb" to (state.sourceGameStorageBytes / 1024)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    ClayButton(
                        text = s.get("settings_clear_cache"),
                        onClick = { viewModel.clearMediaCache() },
                        style = ClayButtonStyle.OUTLINE,
                        minHeight = 48.dp,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = c.textPrimary
                            )
                        }
                    )
                }

                // Manual JSON Backup & Restore
                SettingsSectionCard(title = s.get("settings_backup_section")) {
                    Text(
                        text = s.get("settings_backup_desc"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClayButton(
                            text = s.get("settings_export"),
                            onClick = { exportLauncher.launch("vocabloom-backup.json") },
                            style = ClayButtonStyle.SECONDARY,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button"),
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Upload,
                                    contentDescription = null,
                                    tint = c.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                        ClayButton(
                            text = s.get("settings_restore"),
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            style = ClayButtonStyle.OUTLINE,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_backup_button"),
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = c.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }

                // Version Info & Attribution
                SettingsSectionCard(title = s.get("settings_about_section")) {
                    Text(
                        text = s.format("settings_app_version", "version" to appVersion),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary
                    )
                    Text(
                        text = s.format(
                            "settings_dataset_version",
                            "version" to (state.installedDataset?.version ?: "2.0.0"),
                            "count" to (state.installedDataset?.entryCount ?: 0)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary
                    )
                    Text(
                        text = s.get("settings_about_footer"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Restore Confirmation Clay Dialog
    val validation = state.pendingRestoreValidation
    if (validation != null) {
        ClayDialog(
            onDismissRequest = { viewModel.cancelPendingRestore() },
            title = s.get("settings_restore_title"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = c.warning,
                    modifier = Modifier.size(28.dp)
                )
            },
            dismissButton = {
                ClayButton(
                    text = s.get("common_cancel"),
                    onClick = { viewModel.cancelPendingRestore() },
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 46.dp
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayButton(
                        text = s.get("settings_restore_merge"),
                        onClick = { viewModel.confirmRestore(RestoreStrategy.MERGE) },
                        style = ClayButtonStyle.SUCCESS,
                        minHeight = 46.dp
                    )
                    ClayButton(
                        text = s.get("settings_restore_replace"),
                        onClick = { viewModel.confirmRestore(RestoreStrategy.REPLACE) },
                        style = ClayButtonStyle.ERROR,
                        minHeight = 46.dp
                    )
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = s.format(
                        "settings_restore_meta",
                        "backupVer" to validation.backupFormatVersion,
                        "datasetVer" to validation.installedDatasetVersion
                    ),
                    color = c.textPrimary
                )
                Text(
                    text = s.format("settings_restore_reviews", "count" to validation.reviewCount),
                    color = c.textSecondary
                )
                Text(
                    text = s.format(
                        "settings_restore_favs_decks",
                        "favs" to validation.favoriteCount,
                        "decks" to validation.collectionCount
                    ),
                    color = c.textSecondary
                )
                Text(
                    text = s.format("settings_restore_achievements", "count" to validation.achievementCount),
                    color = c.textSecondary
                )
                if (validation.orphanedWordIds.isNotEmpty()) {
                    Text(
                        text = s.format("settings_restore_orphans", "count" to validation.orphanedWordIds.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.warning
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = s.get("settings_restore_choose"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.textPrimary
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val c = ClayTheme.colors
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            content()
        }
    }
}

@Composable
private fun MixerSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    val c = ClayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c.primary)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = c.primary,
                activeTrackColor = c.primary,
                inactiveTrackColor = c.surfaceSecondary
            )
        )
    }
}

@Composable
private fun MixerChannelRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onPreview: () -> Unit,
    previewTestTag: String
) {
    val c = ClayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ClaySwitchRow(
                    title = title,
                    checked = checked,
                    onCheckedChange = onCheckedChange
                )
            }
            IconButton(
                onClick = onPreview,
                modifier = Modifier.testTag(previewTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = title,
                    tint = c.primary
                )
            }
        }
        if (checked) {
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = c.secondary,
                    activeTrackColor = c.secondary,
                    inactiveTrackColor = c.surfaceSecondary
                )
            )
        }
    }
}

