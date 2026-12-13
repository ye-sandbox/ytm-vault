package dev.yesandbox.ytmvault.ui.player
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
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
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.formatDurationSec
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.badge_playing
import ytm_vault.composeapp.generated.resources.player_queue_empty
import ytm_vault.composeapp.generated.resources.player_queue_item_active_cd
import ytm_vault.composeapp.generated.resources.player_queue_item_cd
import ytm_vault.composeapp.generated.resources.player_queue_remove_cd
import ytm_vault.composeapp.generated.resources.player_up_next_count

@Composable
fun UpNextQueuePanel(
    playerState: PlayerUiState,
    onJumpTo: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
) {
    val chrome = LocalVaultThemeChromeConfig.current

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .testTag("up_next_queue_panel"),
    ) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.player_up_next_count, playerState.queue.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("up_next_header_title"),
                )
                if (playerState.queue.isNotEmpty() && playerState.currentIndex >= 0) {
                    Text(
                        text = "${playerState.currentIndex + 1} / ${playerState.queue.size}",
                        style = vaultMetricNumberStyle(sizeSp = 11f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(
                thickness = chrome.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        if (playerState.queue.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp)
                        .testTag("up_next_empty"),
            ) {
                Text(
                    text = stringResource(Res.string.player_queue_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("up_next_list"),
        ) {
            itemsIndexed(
                items = playerState.queue,
                key = { index, item -> "${index}_${item.videoId}" },
            ) { index, item ->
                QueueItemRow(
                    index = index,
                    item = item,
                    isActive = index == playerState.currentIndex,
                    onJumpTo = { onJumpTo(index) },
                    onRemove = { onRemoveAt(index) },
                )
            }
        }
    }
}

@Composable
private fun QueueItemRow(
    index: Int,
    item: PlayerQueueItem,
    isActive: Boolean,
    onJumpTo: () -> Unit,
    onRemove: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val rowInteraction = remember { MutableInteractionSource() }
    val removeInteraction = remember { MutableInteractionSource() }
    val durationLabel = remember(item.durationSec) { formatDurationSec(item.durationSec) }
    val artworkModel =
        remember(item.localCoverPath, item.thumbnailUrl) {
            item.localCoverPath?.takeIf { it.isNotBlank() } ?: item.thumbnailUrl
        }
    val rowCd =
        stringResource(
            if (isActive) Res.string.player_queue_item_active_cd else Res.string.player_queue_item_cd,
            item.title,
            item.artist,
            durationLabel,
        )
    val removeCd = stringResource(Res.string.player_queue_remove_cd, item.title)

    val rowBackground =
        when {
            !isActive -> Color.Transparent
            chrome.highContrast -> MaterialTheme.colorScheme.secondaryContainer
            else -> semantics.selected.copy(alpha = 0.48f)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(rowBackground)
                .testTag("queue_item_$index"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 56.dp)
                    .clip(RoundedCornerShape(VaultRadii.Small))
                    .vaultTactilePress(rowInteraction, reduceMotion = chrome.reduceMotion)
                    .clickable(
                        interactionSource = rowInteraction,
                        indication = ripple(),
                        onClick = onJumpTo,
                    ).semantics(mergeDescendants = true) { contentDescription = rowCd }
                    .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        ) {
            TrackArtworkThumb(
                coverResKey = item.coverResKey,
                thumbnailUrl = artworkModel,
                size = 40.dp,
                contentDescription = null,
                cornerRadius = chrome.artworkRadius,
            )
            Spacer(Modifier.width(10.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color =
                            if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isActive) {
                        VaultStatusBadge(
                            label = stringResource(Res.string.badge_playing),
                            tone = VaultBadgeTone.VAULTED,
                        )
                    }
                }
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = durationLabel,
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(
            onClick = onRemove,
            interactionSource = removeInteraction,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .vaultTactilePress(removeInteraction, reduceMotion = chrome.reduceMotion)
                    .testTag("queue_item_remove_$index"),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.CLOSE,
                contentDescription = removeCd,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 16.dp,
            )
        }
    }
}
