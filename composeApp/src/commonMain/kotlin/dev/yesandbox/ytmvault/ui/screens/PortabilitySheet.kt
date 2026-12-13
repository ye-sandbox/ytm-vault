package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.PortabilitySheetMode
import dev.yesandbox.ytmvault.ui.VaultExportFormat
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.label
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.advanced_portability_title
import ytm_vault.composeapp.generated.resources.portability_all_playlists
import ytm_vault.composeapp.generated.resources.portability_busy
import ytm_vault.composeapp.generated.resources.portability_confirm_export
import ytm_vault.composeapp.generated.resources.portability_confirm_import
import ytm_vault.composeapp.generated.resources.portability_export_path_label
import ytm_vault.composeapp.generated.resources.portability_export_playlist
import ytm_vault.composeapp.generated.resources.portability_import_playlist
import ytm_vault.composeapp.generated.resources.portability_import_source_label
import ytm_vault.composeapp.generated.resources.portability_import_source_placeholder
import ytm_vault.composeapp.generated.resources.portability_select_format
import ytm_vault.composeapp.generated.resources.portability_select_playlist
import ytm_vault.composeapp.generated.resources.portability_sheet_export_title
import ytm_vault.composeapp.generated.resources.portability_sheet_import_title
import ytm_vault.composeapp.generated.resources.portability_summary_body
import ytm_vault.composeapp.generated.resources.sync_cancel

@Composable
fun PortabilitySummaryCard(
    portabilityStatusMessage: String?,
    onOpenExport: () -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current

    VaultCard(modifier = modifier.fillMaxWidth().testTag("portability_summary_card")) {
        Text(
            text = stringResource(Res.string.advanced_portability_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.portability_summary_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!portabilityStatusMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = portabilityStatusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(semantics.infoContainer)
                        .border(
                            chrome.borderWidth,
                            semantics.info.copy(
                                alpha =
                                0.45f,
                            ),
                            RoundedCornerShape(VaultRadii.Small),
                        ).padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("portability_status_message"),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VaultPrimaryButton(
                text = stringResource(Res.string.portability_export_playlist),
                leadingGlyph = VaultIconGlyph.EXPORT,
                onClick = onOpenExport,
                modifier = Modifier.weight(1f).testTag("portability_open_export"),
            )
            VaultSecondaryButton(
                text = stringResource(Res.string.portability_import_playlist),
                leadingGlyph = VaultIconGlyph.DOWNLOAD,
                onClick = onOpenImport,
                modifier = Modifier.weight(1f).testTag("portability_open_import"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortabilityModalSheet(
    mode: PortabilitySheetMode,
    playlists: List<Playlist>,
    manifestPreviewJson: String,
    isExpandedLayout: Boolean,
    isPortabilityBusy: Boolean,
    onExecuteExport: (playlistId: String?, format: VaultExportFormat, destinationPath: String) -> Unit,
    onExecuteImport: (format: VaultExportFormat, sourceInput: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val titleText =
        stringResource(
            if (mode ==
                PortabilitySheetMode.EXPORT
            ) {
                Res.string.portability_sheet_export_title
            } else {
                Res.string.portability_sheet_import_title
            },
        )
    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(titleText, style = MaterialTheme.typography.titleLarge) },
            text = {
                PortabilityModalBody(
                    mode,
                    playlists,
                    manifestPreviewJson,
                    isPortabilityBusy,
                    onExecuteExport,
                    onExecuteImport,
                    onDismiss,
                )
            },
            confirmButton = {},
            modifier = modifier,
        )
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    titleText,
                    style =
                        MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                PortabilityModalBody(
                    mode,
                    playlists,
                    manifestPreviewJson,
                    isPortabilityBusy,
                    onExecuteExport,
                    onExecuteImport,
                    onDismiss,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Suppress("CyclomaticComplexMethod")
@Composable
internal fun PortabilityModalBody(
    mode: PortabilitySheetMode,
    playlists: List<Playlist>,
    manifestPreviewJson: String,
    isBusy: Boolean,
    onExecuteExport: (playlistId: String?, format: VaultExportFormat, destinationPath: String) -> Unit,
    onExecuteImport: (format: VaultExportFormat, sourceInput: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPlaylistId by remember(playlists) { mutableStateOf<String?>(playlists.firstOrNull()?.id) }
    var selectedFormat by remember { mutableStateOf(VaultExportFormat.JSON) }
    var pathOrPayload by remember(mode, manifestPreviewJson, selectedFormat) {
        mutableStateOf(
            if (mode == PortabilitySheetMode.EXPORT) {
                "exports/ytm_vault_export${selectedFormat.extension}"
            } else {
                manifestPreviewJson
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        if (mode == PortabilitySheetMode.EXPORT) {
            Text(stringResource(Res.string.portability_select_playlist), style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = selectedPlaylistId == null,
                    onClick = { selectedPlaylistId = null },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    label = { Text(stringResource(Res.string.portability_all_playlists)) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
                playlists.forEach { playlist ->
                    FilterChip(
                        selected = selectedPlaylistId == playlist.id,
                        onClick = { selectedPlaylistId = playlist.id },
                        shape = RoundedCornerShape(VaultRadii.Small),
                        label = { Text(playlist.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }

        Text(stringResource(Res.string.portability_select_format), style = MaterialTheme.typography.titleSmall)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            VaultExportFormat.entries.forEach { format ->
                FilterChip(
                    selected = selectedFormat == format,
                    onClick = {
                        selectedFormat = format
                        if (mode == PortabilitySheetMode.EXPORT) {
                            pathOrPayload = "exports/ytm_vault_export${format.extension}"
                        }
                    },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    label =
                        { Text("${format.label} (${format.extension})") },
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("portability_format_${format.name.lowercase()}"),
                )
            }
        }

        OutlinedTextField(
            value = pathOrPayload,
            onValueChange = { pathOrPayload = it },
            enabled = !isBusy,
            minLines = if (mode == PortabilitySheetMode.IMPORT) 4 else 1,
            maxLines = if (mode == PortabilitySheetMode.IMPORT) 6 else 2,
            textStyle = vaultMetricNumberStyle(sizeSp = 11f),
            label = {
                Text(
                    stringResource(
                        if (mode ==
                            PortabilitySheetMode.EXPORT
                        ) {
                            Res.string.portability_export_path_label
                        } else {
                            Res.string.portability_import_source_label
                        },
                    ),
                )
            },
            placeholder = { Text(stringResource(Res.string.portability_import_source_placeholder)) },
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.fillMaxWidth().testTag("portability_path_or_payload_input"),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultSecondaryButton(
                text = stringResource(Res.string.sync_cancel),
                enabled = !isBusy,
                onClick = onDismiss,
                modifier =
                    Modifier.weight(1f).testTag(
                        "portability_cancel_button",
                    ),
            )
            VaultPrimaryButton(
                text =
                    when {
                        isBusy -> stringResource(Res.string.portability_busy)
                        mode == PortabilitySheetMode.EXPORT -> stringResource(Res.string.portability_confirm_export)
                        else -> stringResource(Res.string.portability_confirm_import)
                    },
                leadingGlyph =
                    if (mode == PortabilitySheetMode.EXPORT) {
                        VaultIconGlyph.EXPORT
                    } else {
                        VaultIconGlyph.DOWNLOAD
                    },
                isLoading = isBusy,
                enabled = !isBusy && (mode == PortabilitySheetMode.EXPORT || pathOrPayload.isNotBlank()),
                onClick = {
                    if (mode == PortabilitySheetMode.EXPORT) {
                        onExecuteExport(selectedPlaylistId, selectedFormat, pathOrPayload)
                    } else {
                        onExecuteImport(selectedFormat, pathOrPayload)
                    }
                },
                modifier = Modifier.weight(1.3f).testTag("portability_confirm_button"),
            )
        }
    }
}
