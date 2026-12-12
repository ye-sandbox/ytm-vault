package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_sync_playlist
import ytm_vault.composeapp.generated.resources.playlist_default_subtitle
import ytm_vault.composeapp.generated.resources.vault_search_placeholder

@Composable
internal fun VaultSearchAndSyncHeader(
    query: String,
    isSyncing: Boolean,
    onQueryChange: (String) -> Unit,
    onOpenSyncSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(Res.string.vault_search_placeholder)) },
            singleLine = true,
            shape = RoundedCornerShape(VaultRadii.Medium),
            leadingIcon = {
                VaultIcon(
                    glyph = VaultIconGlyph.SEARCH,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier =
                            Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("clear_vault_search"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.CLOSE,
                            size = 16.dp,
                            contentDescription = "Clear search query",
                        )
                    }
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("vault_search_input"),
        )
        VaultPrimaryButton(
            onClick = onOpenSyncSheet,
            enabled = !isSyncing,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("sync_playlist_cta"),
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Syncing Playlist…")
            } else {
                VaultIcon(glyph = VaultIconGlyph.SYNC, size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.action_sync_playlist))
            }
        }
    }
}

@Composable
internal fun PlaylistCard(
    playlist: Playlist,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    VaultCard(
        onClick = onClick,
        containerColor = if (isSelected) semantics.selected else MaterialTheme.colorScheme.surfaceContainer,
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        contentPadding = 14.dp,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("playlist_card_${playlist.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkThumb(
                coverPath = playlist.coverLocalPath,
                fallbackTitle = playlist.title,
                size = 60.dp,
                cornerRadius = VaultRadii.Small,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    playlist.lastSyncedAt?.takeIf { it.isNotBlank() }?.let { syncedAt ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = syncedAt.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = playlist.description ?: stringResource(Res.string.playlist_default_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultStatusBadge(
                        label = playlist.syncMode.name,
                        tone =
                            if (playlist.syncMode == SyncMode.AUTO_OFFLINE) {
                                VaultBadgeTone.VAULTED
                            } else {
                                VaultBadgeTone.NEUTRAL
                            },
                    )
                    if (playlist.autoHealEnabled) {
                        VaultStatusBadge(label = "AUTO-HEAL", tone = VaultBadgeTone.INFO)
                    }
                }
            }
        }
    }
}
