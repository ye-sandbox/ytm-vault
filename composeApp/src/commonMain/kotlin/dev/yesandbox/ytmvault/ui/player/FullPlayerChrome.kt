package dev.yesandbox.ytmvault.ui.player
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.components.isVaulted
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_collapse_player
import ytm_vault.composeapp.generated.resources.cd_toggle_lyrics
import ytm_vault.composeapp.generated.resources.cd_toggle_queue
import ytm_vault.composeapp.generated.resources.player_queue_chip_count
import ytm_vault.composeapp.generated.resources.player_source_stream
import ytm_vault.composeapp.generated.resources.player_source_tombstoned
import ytm_vault.composeapp.generated.resources.player_source_vault
import ytm_vault.composeapp.generated.resources.player_tab_lyrics

@Composable
fun PlayerSourceBadge(
    item: PlayerQueueItem,
    modifier: Modifier = Modifier,
    showSecondaryTombstone: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        when {
            item.isTombstoned && !item.isVaulted -> {
                VaultStatusBadge(
                    label = stringResource(Res.string.player_source_tombstoned),
                    tone = VaultBadgeTone.TOMBSTONED,
                )
            }
            item.isVaulted -> {
                VaultStatusBadge(
                    label = stringResource(Res.string.player_source_vault),
                    tone = VaultBadgeTone.VAULTED,
                )
                if (showSecondaryTombstone && item.isTombstoned) {
                    VaultStatusBadge(
                        label = stringResource(Res.string.player_source_tombstoned),
                        tone = VaultBadgeTone.TOMBSTONED,
                    )
                }
            }
            else -> {
                VaultStatusBadge(
                    label = stringResource(Res.string.player_source_stream),
                    tone = VaultBadgeTone.INFO,
                )
            }
        }
    }
}

@Composable
fun FullPlayerHeader(
    currentItem: PlayerQueueItem,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showLyricsChip: Boolean = false,
    isLyricsSelected: Boolean = false,
    onToggleLyrics: (() -> Unit)? = null,
    showQueueChip: Boolean = false,
    queueCount: Int = 0,
    isQueueSelected: Boolean = false,
    onToggleQueue: (() -> Unit)? = null,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val closeInteraction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        IconButton(
            onClick = onClose,
            interactionSource = closeInteraction,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .vaultTactilePress(closeInteraction, reduceMotion = chrome.reduceMotion)
                    .testTag("full_player_collapse"),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.CHEVRON_DOWN,
                contentDescription = stringResource(Res.string.cd_collapse_player),
                tint = MaterialTheme.colorScheme.onSurface,
                size = 24.dp,
            )
        }

        PlayerSourceBadge(
            item = currentItem,
            showSecondaryTombstone = !showQueueChip,
            modifier = Modifier.testTag("full_player_source_badge"),
        )

        Spacer(Modifier.weight(1f))

        if (showQueueChip && onToggleQueue != null) {
            QueueToggleChip(
                count = queueCount,
                selected = isQueueSelected,
                onClick = onToggleQueue,
            )
        }

        if (showLyricsChip && onToggleLyrics != null) {
            LyricsToggleChip(
                selected = isLyricsSelected,
                onClick = onToggleLyrics,
            )
        }

        if (!showLyricsChip && !showQueueChip) {
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
fun LyricsToggleChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    val cd = stringResource(Res.string.cd_toggle_lyrics)

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        border =
            BorderStroke(
                width = chrome.borderWidth,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .semantics {
                    this.contentDescription = cd
                    this.selected = selected
                }.testTag("full_player_lyrics_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.LYRICS,
                contentDescription = null,
                tint =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                size = 16.dp,
            )
            Text(
                text = stringResource(Res.string.player_tab_lyrics),
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun QueueToggleChip(
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    val cd = stringResource(Res.string.cd_toggle_queue)

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        border =
            BorderStroke(
                width = chrome.borderWidth,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .semantics {
                    this.contentDescription = cd
                    this.selected = selected
                }.testTag("full_player_queue_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.QUEUE,
                contentDescription = null,
                tint =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                size = 16.dp,
            )
            Text(
                text = stringResource(Res.string.player_queue_chip_count, count),
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
