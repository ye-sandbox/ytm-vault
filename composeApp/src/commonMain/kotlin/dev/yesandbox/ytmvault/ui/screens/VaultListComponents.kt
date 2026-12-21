package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.badge_auto_offline
import ytm_vault.composeapp.generated.resources.badge_manual
import ytm_vault.composeapp.generated.resources.cd_clear_search
import ytm_vault.composeapp.generated.resources.library_continue_listening
import ytm_vault.composeapp.generated.resources.library_search_placeholder
import ytm_vault.composeapp.generated.resources.library_sync_action
import ytm_vault.composeapp.generated.resources.library_tombstone_chip
import ytm_vault.composeapp.generated.resources.nav_pinned_playlists

@Composable
fun LibrarySearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSyncSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val syncInteraction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(Res.string.library_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                VaultIcon(
                    glyph = VaultIconGlyph.SEARCH,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("clear_library_search"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.CLOSE,
                            contentDescription = stringResource(Res.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 18.dp,
                        )
                    }
                }
            },
            shape = RoundedCornerShape(VaultRadii.Medium),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier =
                Modifier
                    .weight(1f)
                    .testTag("library_search_input"),
        )

        Surface(
            onClick = onOpenSyncSheet,
            interactionSource = syncInteraction,
            shape = RoundedCornerShape(VaultRadii.Medium),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                    .vaultTactilePress(syncInteraction, reduceMotion = chrome.reduceMotion)
                    .testTag("open_sync_sheet_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.SYNC,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    size = 18.dp,
                )
                Text(
                    text = stringResource(Res.string.library_sync_action),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun ContinueListeningRow(
    playlists: List<Playlist>,
    onOpenPlaylist: (Playlist) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.library_continue_listening),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(playlists, key = { "continue_${it.id}" }) { playlist ->
                val interaction = remember { MutableInteractionSource() }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier =
                        Modifier
                            .width(140.dp)
                            .clip(RoundedCornerShape(VaultRadii.Medium))
                            .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                            .clickable(
                                interactionSource = interaction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onOpenPlaylist(playlist) },
                            ).semantics(mergeDescendants = true) {}
                            .testTag("continue_card_${playlist.id}"),
                ) {
                    TrackArtworkThumb(
                        coverResKey = playlist.coverResKey,
                        thumbnailUrl = null,
                        size = 140.dp,
                        contentDescription = null,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            playlist.description?.takeIf { it.isNotBlank() }
                                ?: if (playlist.syncMode == SyncMode.AUTO_OFFLINE) {
                                    stringResource(Res.string.badge_auto_offline)
                                } else {
                                    stringResource(Res.string.badge_manual)
                                },
                        style = vaultMetricNumberStyle(sizeSp = 11f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun DiscreetTombstoneChip(
    unavailableCount: Int,
    activeFilter: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = if (activeFilter) semantics.tombstoned.copy(alpha = 0.22f) else semantics.tombstonedContainer,
        border = BorderStroke(chrome.borderWidth, semantics.tombstoned.copy(alpha = 0.45f)),
        modifier =
            modifier
                .defaultMinSize(minHeight = 48.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .testTag("tombstone_contextual_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.TOMBSTONE,
                contentDescription = null,
                tint = semantics.tombstoned,
                size = 16.dp,
            )
            Text(
                text = stringResource(Res.string.library_tombstone_chip, unavailableCount),
                style = MaterialTheme.typography.labelLarge,
                color = semantics.tombstoned,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier,
    isPinned: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val interaction = remember { MutableInteractionSource() }

    val containerBg =
        if (isSelected) {
            semantics.selected.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val borderColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Large),
        color = containerBg,
        border = BorderStroke(chrome.borderWidth, borderColor),
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .semantics(mergeDescendants = true) {}
                .testTag("playlist_card_${playlist.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            TrackArtworkThumb(
                coverResKey = playlist.coverResKey,
                thumbnailUrl = null,
                size = 52.dp,
                contentDescription = null,
                cornerRadius = VaultRadii.Small,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VaultStatusBadge(
                        label =
                            if (playlist.syncMode == SyncMode.AUTO_OFFLINE) {
                                stringResource(Res.string.badge_auto_offline)
                            } else {
                                stringResource(Res.string.badge_manual)
                            },
                        tone =
                            if (playlist.syncMode == SyncMode.AUTO_OFFLINE) {
                                VaultBadgeTone.VAULTED
                            } else {
                                VaultBadgeTone.NEUTRAL
                            },
                    )
                    val subtitleLabel =
                        playlist.description?.takeIf { it.isNotBlank() }
                            ?: if (playlist.ytBrowseId != null) "YouTube Music" else "Local Vault"
                    Text(
                        text = subtitleLabel,
                        style = vaultMetricNumberStyle(sizeSp = 11f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("pin_playlist_${playlist.id}"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.PIN,
                    contentDescription = stringResource(Res.string.nav_pinned_playlists),
                    tint =
                        if (isPinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    size = 18.dp,
                )
            }
        }
    }
}
