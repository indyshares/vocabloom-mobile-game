package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.AssetPartStatus
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.GamificationAndContentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AudioCreditsScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    var query by remember { mutableStateOf("") }
    var licenseFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(state.audioCreditsCatalog, query, licenseFilter) {
        state.audioCreditsCatalog.filter { meta ->
            val q = query.trim()
            val matchQuery = q.isBlank() ||
                meta.assetName.contains(q, ignoreCase = true) ||
                meta.assetId.contains(q, ignoreCase = true) ||
                meta.creator.contains(q, ignoreCase = true)
            val matchLic = when (licenseFilter) {
                "CC0" -> meta.licenseName.contains("CC0", ignoreCase = true)
                "CCBY" -> meta.licenseId.contains("CC-BY", ignoreCase = true) ||
                    meta.licenseName.contains("CC BY", ignoreCase = true) ||
                    meta.licenseName.contains("By Attribution", ignoreCase = true)
                else -> true
            }
            matchQuery && matchLic
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("credits_title"),
                onBack = onBack,
                backTestTag = "audio_credits_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("audio_credits_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ClayElevatedCard(
                        containerColor = c.successContainer.copy(alpha = if (c.isDark) 0.45f else 0.72f),
                        borderColor = c.success.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = c.onSuccessContainer, modifier = Modifier.size(28.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = s.format("credits_verified_summary", "count" to state.audioCreditsCatalog.size),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSuccessContainer
                                )
                                Text(
                                    text = s.get("credits_policy_note"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSuccessContainer.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
                item {
                    ClaySearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = s.get("credits_search_hint"),
                        inputTestTag = "audio_credits_search_input"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to s.get("progress_filter_all"), "CC0" to "CC0 1.0", "CCBY" to "CC BY 4.0").forEach { (k, label) ->
                            ClayFilterChip(
                                selected = licenseFilter == k,
                                onClick = { licenseFilter = k },
                                label = label,
                                modifier = Modifier.testTag("credits_filter_$k")
                            )
                        }
                    }
                }
                items(filtered, key = { it.assetId }) { meta ->
                    ClayCard(
                        containerColor = c.surface,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meta.assetName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = "${meta.channel.name} • ${meta.creator}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )
                                }
                                ClayIconButton(
                                    onClick = { viewModel.previewCosmeticSound(meta.assetId) },
                                    size = 44.dp
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = s.get("credits_preview"), tint = c.primary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ClayStatPill(text = "${meta.licenseName} ${meta.licenseVersion}", accentColor = c.success, containerColor = c.successContainer)
                                ClayStatPill(text = meta.verificationStatus, accentColor = c.secondary, containerColor = c.secondaryContainer)
                            }
                            Text(text = meta.attributionText, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                            Text(
                                text = "SHA-256: ${meta.fileHash.take(20)}… • ${meta.sourceUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun AssetManagerScreen(
    viewModel: GamificationAndContentViewModel,
    onOpenUpdates: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    var filter by remember { mutableStateOf("ALL") }

    val readyAudioCount = remember(state.assetReadinessList) {
        state.assetReadinessList.count { it.audioStatus == AssetPartStatus.READY_LOCAL }
    }
    val proceduralImgCount = remember(state.assetReadinessList) {
        state.assetReadinessList.count { it.imageStatus == AssetPartStatus.FALLBACK_PROCEDURAL }
    }
    val missingOptionalCount = remember(state.assetReadinessList) {
        state.assetReadinessList.count { it.audioStatus == AssetPartStatus.MISSING_OPTIONAL }
    }

    val filtered = remember(state.assetReadinessList, filter) {
        when (filter) {
            "READY_LOCAL" -> state.assetReadinessList.filter { it.audioStatus == AssetPartStatus.READY_LOCAL }
            "FALLBACK_PROCEDURAL" -> state.assetReadinessList.filter {
                it.imageStatus == AssetPartStatus.FALLBACK_PROCEDURAL || it.animationStatus == AssetPartStatus.FALLBACK_PROCEDURAL
            }
            "MISSING_OPTIONAL" -> state.assetReadinessList.filter { it.audioStatus == AssetPartStatus.MISSING_OPTIONAL }
            else -> state.assetReadinessList
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("asset_manager_title"),
                onBack = onBack,
                backTestTag = "asset_manager_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("asset_manager_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ClayElevatedCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.FolderZip, null, tint = c.primary)
                                    Text(s.get("asset_manager_summary"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                                }
                                Text(
                                    text = String.format(Locale.US, "%.2f MB", state.sourceGameStorageBytes / (1024f * 1024f)),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.primary
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClayStatPill(text = s.format("asset_stat_audio_ready", "count" to readyAudioCount), accentColor = c.success, containerColor = c.successContainer)
                                ClayStatPill(text = s.format("asset_stat_vector_fallback", "count" to proceduralImgCount), accentColor = c.secondary, containerColor = c.secondaryContainer)
                                ClayStatPill(text = s.format("asset_stat_optional_missing", "count" to missingOptionalCount), accentColor = c.warning, containerColor = c.warningContainer)
                            }
                            if (missingOptionalCount > 0) {
                                ClayButton(
                                    text = s.get("asset_open_updates_cta"),
                                    onClick = onOpenUpdates,
                                    style = ClayButtonStyle.PRIMARY,
                                    minHeight = 46.dp,
                                    leadingIcon = { Icon(Icons.Rounded.CloudDownload, null, tint = c.onPrimary) },
                                    modifier = Modifier.fillMaxWidth().testTag("asset_manager_open_updates")
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to s.get("progress_filter_all"),
                            "READY_LOCAL" to s.get("asset_filter_ready"),
                            "FALLBACK_PROCEDURAL" to s.get("asset_filter_fallback"),
                            "MISSING_OPTIONAL" to s.get("asset_filter_missing")
                        ).forEach { (key, label) ->
                            ClayFilterChip(
                                selected = filter == key,
                                onClick = { filter = key },
                                label = label,
                                modifier = Modifier.testTag("asset_filter_$key")
                            )
                        }
                    }
                }
                items(filtered, key = { it.itemId }) { item ->
                    ClayCard(containerColor = c.surface, contentPadding = PaddingValues(13.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isThai) item.nameTh else item.nameEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(item.rarity, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                            Text(
                                text = "${item.category} • ${item.moduleId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusMiniBadge("IMG", item.imageStatus)
                                StatusMiniBadge("ANIM", item.animationStatus)
                                StatusMiniBadge("AUDIO", item.audioStatus)
                            }
                            if (item.missingDetails.isNotBlank()) {
                                Text(item.missingDetails, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun StatusMiniBadge(prefix: String, status: AssetPartStatus) {
    val c = ClayTheme.colors
    val (bg, fg, label) = when (status) {
        AssetPartStatus.READY_LOCAL -> Triple(c.successContainer, c.onSuccessContainer, "$prefix: Ready")
        AssetPartStatus.FALLBACK_PROCEDURAL -> Triple(c.secondaryContainer, c.onSecondaryContainer, "$prefix: Vector/Compose")
        AssetPartStatus.MISSING_OPTIONAL -> Triple(c.warningContainer, c.onWarningContainer, "$prefix: Optional Pack")
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ContentUpdateHistoryScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    var targetFilter by remember { mutableStateOf("ALL") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    val filtered = remember(state.updateHistory, targetFilter) {
        if (targetFilter == "ALL") state.updateHistory
        else state.updateHistory.filter { it.targetType == targetFilter }
    }
    val rollbackableIds = remember(state.installedPackages) {
        state.installedPackages.filter { !it.previousVersion.isNullOrBlank() && !it.previousDirPath.isNullOrBlank() }
            .map { it.moduleId }
            .toSet()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("history_title"),
                onBack = onBack,
                backTestTag = "update_history_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("update_history_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.feedbackMessage?.let { msg ->
                    item {
                        ClayCard(containerColor = c.successContainer, borderColor = c.success.copy(alpha = 0.5f)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg, color = c.onSuccessContainer, modifier = Modifier.weight(1f))
                                ClayButton(text = s.get("common_ok"), onClick = { viewModel.dismissFeedback() }, minHeight = 40.dp)
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to s.get("progress_filter_all"),
                            "VOCABULARY" to s.get("history_filter_vocab"),
                            "SOURCE_GAME" to s.get("history_filter_source")
                        ).forEach { (key, label) ->
                            ClayFilterChip(
                                selected = targetFilter == key,
                                onClick = { targetFilter = key },
                                label = label,
                                modifier = Modifier.testTag("history_filter_$key")
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        ClayCard(containerColor = c.surface, contentPadding = PaddingValues(20.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, null, tint = c.textSecondary)
                                Text(s.get("history_empty"), color = c.textSecondary)
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { entry ->
                        ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.packageId} (${entry.fromVersion} → ${entry.toVersion})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (entry.status == "FAILED") c.errorContainer else c.successContainer
                                    ) {
                                        Text(
                                            text = entry.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (entry.status == "FAILED") c.onErrorContainer else c.onSuccessContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "+${entry.newAudioCount} Audio • ~${entry.updatedAudioCount} Updated Audio • +${entry.newAnimationCount} Anim • ~${entry.updatedAnimationCount} Updated Anim",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primary
                                )
                                Text(entry.releaseNotes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dateFormatter.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                    if (entry.targetType == "SOURCE_GAME" && entry.packageId in rollbackableIds && entry.status == "INSTALLED") {
                                        ClayButton(
                                            text = s.get("history_rollback_cta"),
                                            onClick = { viewModel.rollbackPackage(entry.packageId) },
                                            style = ClayButtonStyle.OUTLINE,
                                            minHeight = 40.dp,
                                            leadingIcon = { Icon(Icons.Rounded.RestartAlt, null, tint = c.textPrimary, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
