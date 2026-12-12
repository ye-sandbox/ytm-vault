package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_badge_playing
import ytm_vault.composeapp.generated.resources.track_playable_offline

@Composable
fun TrackArtworkThumb(
    coverPath: String?,
    fallbackTitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = VaultRadii.Small,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (!coverPath.isNullOrBlank()) {
            AsyncImage(
                model = coverPath,
                contentDescription = "$fallbackTitle artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape),
            )
        } else {
            val initials =
                fallbackTitle
                    .trim()
                    .split(" ")
                    .take(2)
                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                    .joinToString("")
                    .ifBlank { "YV" }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultTrackRow(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    activeVideoId: String? = null,
    isHealing: Boolean = false,
    onEnqueueDownload: (() -> Unit)? = null,
    onHealTrack: (() -> Unit)? = null,
    onBindManualReplacement: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    val shape = RoundedCornerShape(VaultRadii.Medium)
    val highlighted = isActive || (activeVideoId != null && activeVideoId == track.videoId)
    val bgColor = if (highlighted) semantics.selected else MaterialTheme.colorScheme.surfaceContainer
    val hasOverflowActions = onBindManualReplacement != null || onRemoveFromPlaylist != null
    val needsRecovery = track.isTombstoned && !track.isVaulted
    var menuExpanded by remember(track.videoId) { mutableStateOf(false) }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .testTag("track_row_${track.videoId}"),
        shape = shape,
        color = bgColor,
        border =
            BorderStroke(
                chrome.borderWidth,
                if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtworkThumb(
                    coverPath = track.coverPath,
                    fallbackTitle = track.title,
                    size = 48.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (highlighted) {
                            VaultIcon(
                                glyph = VaultIconGlyph.PLAY,
                                size = 13.dp,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(Res.string.player_badge_playing),
                            )
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color =
                                if (highlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Text(
                        text = "${track.artistsLabel} · ${formatDuration(track.durationSec)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (track.isVaulted) {
                            VaultStatusBadge(
                                label = track.audioCodec?.uppercase() ?: "VAULTED",
                                tone = VaultBadgeTone.VAULTED,
                            )
                        } else if (!track.isTombstoned) {
                            VaultStatusBadge(label = "STREAM", tone = VaultBadgeTone.NEUTRAL)
                        }
                        if (track.isTombstoned) {
                            VaultStatusBadge(label = "TOMBSTONED", tone = VaultBadgeTone.TOMBSTONED)
                        }
                        if (track.isReplaced) {
                            VaultStatusBadge(label = "REPLACED", tone = VaultBadgeTone.INFO)
                        }
                        if (track.isTombstoned && track.isVaulted) {
                            Text(
                                text = stringResource(Res.string.track_playable_offline),
                                style = MaterialTheme.typography.labelSmall,
                                color = semantics.vaulted,
                                modifier =
                                    Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("track_playable_offline_${track.videoId}"),
                            )
                        }
                    }
                }
                if (!track.isVaulted && !track.isTombstoned && onEnqueueDownload != null) {
                    IconButton(
                        onClick = onEnqueueDownload,
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("download_track_${track.videoId}"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.DOWNLOAD,
                            size = 20.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = "Queue offline download for ${track.title}",
                        )
                    }
                } else if (!hasOverflowActions && track.isTombstoned && onHealTrack != null) {
                    IconButton(
                        onClick = onHealTrack,
                        enabled = !isHealing,
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("heal_track_${track.videoId}"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.HEAL,
                            size = 20.dp,
                            tint = semantics.tombstoned,
                            contentDescription = "Heal tombstoned track ${track.title}",
                        )
                    }
                }
                if (hasOverflowActions) {
                    TrackOverflowMenuAnchor(
                        track = track,
                        expanded = menuExpanded,
                        isHealing = isHealing,
                        onOpen = { menuExpanded = true },
                        onDismiss = { menuExpanded = false },
                        onEnqueueDownload = onEnqueueDownload,
                        onHealTrack = onHealTrack,
                        onBindManualReplacement = onBindManualReplacement,
                        onRemoveFromPlaylist = onRemoveFromPlaylist,
                    )
                }
            }
            if (needsRecovery && (onHealTrack != null || onBindManualReplacement != null)) {
                Spacer(modifier = Modifier.height(8.dp))
                TombstoneRecoveryStrip(
                    track = track,
                    isHealing = isHealing,
                    onHealTrack = onHealTrack,
                    onBindManualReplacement = onBindManualReplacement,
                )
            }
        }
    }
}
