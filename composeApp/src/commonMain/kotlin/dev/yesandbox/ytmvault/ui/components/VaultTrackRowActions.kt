package dev.yesandbox.ytmvault.ui.components
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.components.isVaulted
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_auto_heal
import ytm_vault.composeapp.generated.resources.action_enqueue_download
import ytm_vault.composeapp.generated.resources.action_healing
import ytm_vault.composeapp.generated.resources.action_manual_replace
import ytm_vault.composeapp.generated.resources.action_more_options
import ytm_vault.composeapp.generated.resources.action_remove_local

/**
 * Trailing contextual action button and overflow menu for [VaultTrackRow].
 * Kept outside the row's merged semantics container so every button remains
 * an independent >= 48.dp accessible touch target.
 */
@Composable
fun VaultTrackRowActions(
    track: Track,
    isHealing: Boolean,
    isHealingAny: Boolean,
    onEnqueueDownload: () -> Unit,
    onAutoHeal: () -> Unit,
    onManualReplace: () -> Unit,
    onRemoveLocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (track.isTombstoned) {
            if (isHealing) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("healing_spinner_${track.videoId}"),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = semantics.tombstoned,
                    )
                }
            } else {
                IconButton(
                    onClick = onAutoHeal,
                    enabled = !isHealingAny,
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("heal_track_${track.videoId}"),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.HEAL,
                        contentDescription = stringResource(Res.string.action_auto_heal),
                        tint =
                            if (isHealingAny) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            } else {
                                semantics.tombstoned
                            },
                        size = 18.dp,
                    )
                }
            }
        } else if (!track.isVaulted) {
            IconButton(
                onClick = onEnqueueDownload,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("download_track_${track.videoId}"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.DOWNLOAD,
                    contentDescription = stringResource(Res.string.action_enqueue_download),
                    tint = MaterialTheme.colorScheme.primary,
                    size = 18.dp,
                )
            }
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("more_track_${track.videoId}"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.MORE,
                    contentDescription = stringResource(Res.string.action_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                if (!track.isVaulted && !track.isTombstoned) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.action_enqueue_download)) },
                        leadingIcon = { VaultIcon(VaultIconGlyph.DOWNLOAD, null, size = 18.dp) },
                        onClick = {
                            menuExpanded = false
                            onEnqueueDownload()
                        },
                    )
                }
                if (track.isTombstoned) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isHealing) {
                                    stringResource(Res.string.action_healing)
                                } else {
                                    stringResource(Res.string.action_auto_heal)
                                },
                            )
                        },
                        enabled = !isHealingAny,
                        leadingIcon = { VaultIcon(VaultIconGlyph.HEAL, null, size = 18.dp) },
                        onClick = {
                            menuExpanded = false
                            onAutoHeal()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_manual_replace)) },
                    enabled = !isHealingAny,
                    leadingIcon = { VaultIcon(VaultIconGlyph.REPLACE, null, size = 18.dp) },
                    onClick = {
                        menuExpanded = false
                        onManualReplace()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.action_remove_local),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingIcon = {
                        VaultIcon(
                            glyph = VaultIconGlyph.TRASH,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            size = 18.dp,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRemoveLocal()
                    },
                )
            }
        }
    }
}

/**
 * Prominent recovery action strip rendered under unvaulted tombstoned tracks
 * (isTombstoned && !isVaulted) so users can immediately Auto-Heal or Manual Replace.
 */
@Composable
fun VaultTombstoneRecoveryBar(
    videoId: String,
    isHealing: Boolean,
    isHealingAny: Boolean,
    onAutoHeal: () -> Unit,
    onManualReplace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 68.dp, end = 8.dp, bottom = 8.dp),
    ) {
        FilledTonalButton(
            onClick = onAutoHeal,
            enabled = !isHealingAny,
            shape = RoundedCornerShape(VaultRadii.Small),
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = semantics.tombstonedContainer,
                    contentColor = semantics.tombstoned,
                ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("tombstone_auto_heal_$videoId"),
        ) {
            if (isHealing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = semantics.tombstoned,
                )
            } else {
                VaultIcon(
                    glyph = VaultIconGlyph.HEAL,
                    contentDescription = null,
                    tint = semantics.tombstoned,
                    size = 15.dp,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text =
                    if (isHealing) {
                        stringResource(Res.string.action_healing)
                    } else {
                        stringResource(Res.string.action_auto_heal)
                    },
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        OutlinedButton(
            onClick = onManualReplace,
            enabled = !isHealingAny,
            shape = RoundedCornerShape(VaultRadii.Small),
            border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            colors =
                ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("tombstone_manual_replace_$videoId"),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.REPLACE,
                contentDescription = null,
                size = 15.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.action_manual_replace),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
