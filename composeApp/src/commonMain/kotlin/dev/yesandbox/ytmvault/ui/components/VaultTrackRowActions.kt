package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_auto_heal_short
import ytm_vault.composeapp.generated.resources.action_healing
import ytm_vault.composeapp.generated.resources.action_replace_short
import ytm_vault.composeapp.generated.resources.track_menu_auto_heal
import ytm_vault.composeapp.generated.resources.track_menu_download
import ytm_vault.composeapp.generated.resources.track_menu_manual_replace
import ytm_vault.composeapp.generated.resources.track_menu_remove_local
import ytm_vault.composeapp.generated.resources.track_missing_local_audio

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun TrackOverflowMenuAnchor(
    track: Track,
    expanded: Boolean,
    isHealing: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onEnqueueDownload: (() -> Unit)?,
    onHealTrack: (() -> Unit)?,
    onBindManualReplacement: (() -> Unit)?,
    onRemoveFromPlaylist: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    Box(modifier = modifier) {
        IconButton(
            onClick = onOpen,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("track_overflow_${track.videoId}"),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.MORE_VERT,
                size = 20.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = "More actions for ${track.title}",
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.testTag("track_overflow_menu_${track.videoId}"),
        ) {
            if (!track.isVaulted && !track.isTombstoned && onEnqueueDownload != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.track_menu_download)) },
                    leadingIcon = {
                        VaultIcon(
                            glyph = VaultIconGlyph.DOWNLOAD,
                            size = 18.dp,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        onDismiss()
                        onEnqueueDownload()
                    },
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_download_${track.videoId}"),
                )
            }
            if (onHealTrack != null) {
                val healTint = if (track.isTombstoned) semantics.tombstoned else MaterialTheme.colorScheme.onSurface
                DropdownMenuItem(
                    text = {
                        Text(
                            text =
                                if (isHealing) {
                                    stringResource(Res.string.action_healing)
                                } else {
                                    stringResource(Res.string.track_menu_auto_heal)
                                },
                            color = healTint,
                        )
                    },
                    leadingIcon = {
                        if (isHealing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            VaultIcon(glyph = VaultIconGlyph.HEAL, size = 18.dp, tint = healTint)
                        }
                    },
                    enabled = !isHealing,
                    onClick = {
                        onDismiss()
                        onHealTrack()
                    },
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_heal_${track.videoId}"),
                )
            }
            if (onBindManualReplacement != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.track_menu_manual_replace)) },
                    leadingIcon = {
                        VaultIcon(glyph = VaultIconGlyph.LINK, size = 18.dp, tint = semantics.info)
                    },
                    onClick = {
                        onDismiss()
                        onBindManualReplacement()
                    },
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_replace_${track.videoId}"),
                )
            }
            if (onRemoveFromPlaylist != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.track_menu_remove_local),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingIcon = {
                        VaultIcon(glyph = VaultIconGlyph.TRASH, size = 18.dp, tint = MaterialTheme.colorScheme.error)
                    },
                    onClick = {
                        onDismiss()
                        onRemoveFromPlaylist()
                    },
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_remove_${track.videoId}"),
                )
            }
        }
    }
}

@Suppress("LongMethod")
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TombstoneRecoveryStrip(
    track: Track,
    isHealing: Boolean,
    onHealTrack: (() -> Unit)?,
    onBindManualReplacement: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        shape = RoundedCornerShape(VaultRadii.Small),
        color = semantics.tombstonedContainer,
        border =
            BorderStroke(
                chrome.borderWidth,
                semantics.tombstoned.copy(alpha = if (chrome.highContrast) 0.75f else 0.30f),
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("tombstone_recovery_strip_${track.videoId}"),
    ) {
        FlowRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier =
                    Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 4.dp),
            ) {
                VaultIcon(glyph = VaultIconGlyph.WARNING, size = 14.dp, tint = semantics.tombstoned)
                Text(
                    text = stringResource(Res.string.track_missing_local_audio),
                    style = MaterialTheme.typography.labelMedium,
                    color = semantics.tombstoned,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onHealTrack != null) {
                OutlinedButton(
                    onClick = onHealTrack,
                    enabled = !isHealing,
                    shape = RoundedCornerShape(VaultRadii.Small),
                    border = BorderStroke(chrome.borderWidth, semantics.tombstoned.copy(alpha = 0.55f)),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = semantics.tombstoned,
                        ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("inline_auto_heal_${track.videoId}"),
                ) {
                    if (isHealing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        VaultIcon(glyph = VaultIconGlyph.HEAL, size = 14.dp, tint = semantics.tombstoned)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text =
                            if (isHealing) {
                                stringResource(Res.string.action_healing)
                            } else {
                                stringResource(Res.string.action_auto_heal_short)
                            },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            if (onBindManualReplacement != null) {
                OutlinedButton(
                    onClick = onBindManualReplacement,
                    shape = RoundedCornerShape(VaultRadii.Small),
                    border = BorderStroke(chrome.borderWidth, semantics.info.copy(alpha = 0.55f)),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = semantics.info,
                        ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("inline_replace_${track.videoId}"),
                ) {
                    VaultIcon(glyph = VaultIconGlyph.LINK, size = 14.dp, tint = semantics.info)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.action_replace_short), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
