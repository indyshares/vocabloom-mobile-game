package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DriverVerificationStatus
import com.example.domain.model.GpuVendorFamily
import com.example.domain.model.GraphicsDiagnosticsReport
import com.example.domain.model.GraphicsProfileMode
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphicsPerformanceControls(
    selectedMode: GraphicsProfileMode,
    language: AppLanguage,
    onSelectMode: (GraphicsProfileMode) -> Unit,
    buildReport: () -> GraphicsDiagnosticsReport,
    onNotifyAction: (String) -> Unit
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val gfx = ClayTheme.graphics
    val isThai = language == AppLanguage.THAI
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var activeReport by remember { mutableStateOf<GraphicsDiagnosticsReport?>(null) }

    val exportReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val report = activeReport ?: buildReport()
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(report.toDiagnosticJson().toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            if (ok) {
                onNotifyAction(s.get("diagnostics_exported_banner"))
            }
        }
    }

    val initialSnapshot = remember { buildReport() }
    val activeLabel = if (isThai) gfx.activeProfile.labelTh else gfx.activeProfile.labelEn

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = s.get("settings_graphics_profile_label"),
            style = MaterialTheme.typography.labelLarge,
            color = c.textSecondary
        )
        Text(
            text = s.format(
                "settings_graphics_active_hint",
                "active" to activeLabel,
                "gpu" to initialSnapshot.capabilities.renderer
            ),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphicsProfileMode.entries.forEach { mode ->
                ClayFilterChip(
                    selected = selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = if (isThai) mode.labelTh else mode.labelEn,
                    leadingIcon = {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("graphics_profile_chip_${mode.name.lowercase()}")
                )
            }
        }
        ClayButton(
            text = s.get("settings_graphics_diagnostics_btn"),
            onClick = { activeReport = buildReport() },
            style = ClayButtonStyle.OUTLINE,
            minHeight = 48.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_graphics_diagnostics_button"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = c.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
    }

    val report = activeReport
    if (report != null) {
        ClayDialog(
            onDismissRequest = { activeReport = null },
            title = s.get("diagnostics_dialog_title"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(26.dp)
                )
            },
            dismissButton = {
                ClayButton(
                    text = s.get("common_close"),
                    onClick = { activeReport = null },
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 46.dp,
                    modifier = Modifier.testTag("close_graphics_diagnostics_button")
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayButton(
                        text = s.get("diagnostics_copy_json"),
                        onClick = {
                            clipboard.setText(AnnotatedString(report.toDiagnosticJson()))
                            onNotifyAction(s.get("diagnostics_copied_banner"))
                        },
                        style = ClayButtonStyle.SECONDARY,
                        minHeight = 46.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_graphics_report_button"),
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentCopy, null, tint = c.onSecondary, modifier = Modifier.size(16.dp))
                        }
                    )
                    ClayButton(
                        text = s.get("diagnostics_export_json"),
                        onClick = { exportReportLauncher.launch("vocabloom-graphics-diagnostics.json") },
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 46.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_graphics_report_button"),
                        leadingIcon = {
                            Icon(Icons.Rounded.Download, null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = report.toReadableSummary(isThai),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary
                )
                if (report.capabilities.detectedFamily == GpuVendorFamily.POWERVR ||
                    report.capabilities.powerVrPhysicalStatus == DriverVerificationStatus.UNVERIFIED
                ) {
                    Text(
                        text = s.get("diagnostics_powervr_unverified"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = c.warning
                    )
                }
                if (report.capabilities.selectionReasons.isNotEmpty()) {
                    Text(
                        text = report.capabilities.selectionReasons.joinToString("\n• ", prefix = "• "),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                if (report.recentGraphicsIssues.isNotEmpty()) {
                    Text(
                        text = report.recentGraphicsIssues.joinToString("\n"),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.error
                    )
                }
            }
        }
    }
}
