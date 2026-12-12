@file:Suppress("MatchingDeclarationName", "CyclomaticComplexMethod")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.VaultExportFormat
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_cancel
import ytm_vault.composeapp.generated.resources.settings_portability_badge
import ytm_vault.composeapp.generated.resources.settings_portability_confirm_export
import ytm_vault.composeapp.generated.resources.settings_portability_confirm_import
import ytm_vault.composeapp.generated.resources.settings_portability_default_body
import ytm_vault.composeapp.generated.resources.settings_portability_dest_path_hint
import ytm_vault.composeapp.generated.resources.settings_portability_dest_path_label
import ytm_vault.composeapp.generated.resources.settings_portability_export_title
import ytm_vault.composeapp.generated.resources.settings_portability_export_trigger
import ytm_vault.composeapp.generated.resources.settings_portability_import_title
import ytm_vault.composeapp.generated.resources.settings_portability_import_trigger
import ytm_vault.composeapp.generated.resources.settings_portability_no_playlists_hint
import ytm_vault.composeapp.generated.resources.settings_portability_select_format
import ytm_vault.composeapp.generated.resources.settings_portability_select_playlist
import ytm_vault.composeapp.generated.resources.settings_portability_source_path_label
import ytm_vault.composeapp.generated.resources.settings_portability_title

enum class PortabilitySheetMode { EXPORT, IMPORT }

@Composable
fun PortabilitySummaryCard(
    uiState: VaultUiState,
    onOpenExportSheet: () -> Unit,
    onOpenImportSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPlaylists = uiState.playlists.isNotEmpty()
    val statusText =
        uiState.portabilityStatusMessage
            ?: stringResource(Res.string.settings_portability_default_body)

    VaultCard(modifier = modifier.fillMaxWidth().testTag("portability_card"), contentPadding = 16.dp) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.settings_portability_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(stringResource(Res.string.settings_portability_badge), VaultBadgeTone.VAULTED)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("portability_status_msg"),
        )
        if (uiState.isPortabilityBusy) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth().testTag("portability_busy_indicator"))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            VaultPrimaryButton(
                onClick = onOpenExportSheet,
                enabled = !uiState.isPortabilityBusy && hasPlaylists,
                modifier = Modifier.weight(1f).testTag("open_export_sheet_btn"),
            ) {
                VaultIcon(VaultIconGlyph.EXPORT, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.settings_portability_export_trigger),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            VaultSecondaryButton(
                onClick = onOpenImportSheet,
                enabled = !uiState.isPortabilityBusy,
                modifier = Modifier.weight(1f).testTag("open_import_sheet_btn"),
            ) {
                VaultIcon(VaultIconGlyph.IMPORT, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.settings_portability_import_trigger),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!hasPlaylists) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.settings_portability_no_playlists_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("portability_no_playlists_hint"),
            )
        }
    }
}

@Suppress("LongMethod", "LongParameterList")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PortabilityModalSheet(
    mode: PortabilitySheetMode,
    playlists: List<Playlist>,
    isExpandedLayout: Boolean,
    isBusy: Boolean,
    onConfirmExport: (playlistId: String, format: VaultExportFormat, destinationPath: String) -> Unit,
    onConfirmImport: (format: VaultExportFormat, sourcePath: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExport = mode == PortabilitySheetMode.EXPORT
    var selectedPlaylistId by rememberSaveable(playlists) { mutableStateOf(playlists.firstOrNull()?.id.orEmpty()) }
    var selectedFormat by rememberSaveable(mode) { mutableStateOf(VaultExportFormat.JSON) }
    var customPathEdited by rememberSaveable(mode) { mutableStateOf(false) }
    var pathInput by rememberSaveable(mode, selectedPlaylistId, selectedFormat) {
        mutableStateOf(
            if (isExport) {
                "/vault/exports/${selectedPlaylistId.ifBlank { "playlist" }.lowercase()}${selectedFormat.extension}"
            } else {
                ""
            },
        )
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("portability_modal_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text =
                    stringResource(
                        if (isExport) {
                            Res.string.settings_portability_export_title
                        } else {
                            Res.string.settings_portability_import_title
                        },
                    ),
                style = MaterialTheme.typography.headlineSmall,
            )
            if (isExport) {
                Text(
                    stringResource(Res.string.settings_portability_select_playlist),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    playlists.forEach { playlist ->
                        PortabilityOptionChip(
                            title = playlist.title,
                            subtitle = playlist.syncMode.name,
                            selected = selectedPlaylistId == playlist.id,
                            onClick = {
                                selectedPlaylistId = playlist.id
                                if (!customPathEdited) {
                                    pathInput = "/vault/exports/${playlist.id.lowercase()}${selectedFormat.extension}"
                                }
                            },
                            testTag = "export_playlist_${playlist.id}",
                        )
                    }
                }
            }
            Text(
                stringResource(Res.string.settings_portability_select_format),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VaultExportFormat.entries.forEach { format ->
                    PortabilityOptionChip(
                        title = format.label,
                        subtitle = format.extension,
                        selected = selectedFormat == format,
                        onClick = {
                            selectedFormat = format
                            if (isExport && !customPathEdited) {
                                val slug = selectedPlaylistId.ifBlank { "playlist" }.lowercase()
                                pathInput = "/vault/exports/$slug${format.extension}"
                            }
                        },
                        testTag = "portability_format_${format.name}",
                    )
                }
            }
            OutlinedTextField(
                value = pathInput,
                onValueChange = {
                    pathInput = it
                    customPathEdited = true
                },
                enabled = !isBusy,
                label = {
                    Text(
                        stringResource(
                            if (isExport) {
                                Res.string.settings_portability_dest_path_label
                            } else {
                                Res.string.settings_portability_source_path_label
                            },
                        ),
                    )
                },
                placeholder = { Text("/vault/exports/backup${selectedFormat.extension}") },
                supportingText =
                    if (isExport) {
                        { Text(stringResource(Res.string.settings_portability_dest_path_hint)) }
                    } else {
                        null
                    },
                singleLine = true,
                shape = RoundedCornerShape(VaultRadii.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag(if (isExport) "portability_dest_path_input" else "portability_source_path_input"),
            )
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                VaultSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.action_cancel))
                }
                VaultPrimaryButton(
                    onClick = {
                        if (isExport) {
                            onConfirmExport(selectedPlaylistId, selectedFormat, pathInput)
                        } else {
                            onConfirmImport(selectedFormat, pathInput)
                        }
                        onDismiss()
                    },
                    enabled = !isBusy && (!isExport || selectedPlaylistId.isNotBlank()) && pathInput.isNotBlank(),
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag(
                                if (isExport) "portability_confirm_export_btn" else "portability_confirm_import_btn",
                            ),
                ) {
                    Text(
                        stringResource(
                            if (isExport) {
                                Res.string.settings_portability_confirm_export
                            } else {
                                Res.string.settings_portability_confirm_import
                            },
                        ),
                    )
                }
            }
        }
    }

    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            confirmButton = {},
            text = { body() },
        )
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                body()
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PortabilityOptionChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        border =
            BorderStroke(
                chrome.borderWidth,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag(testTag),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
