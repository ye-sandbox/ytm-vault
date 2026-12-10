package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.RepeatMode
import dev.yesandbox.ytmvault.theme.vaultSemanticColors
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.components.PauseIcon
import dev.yesandbox.ytmvault.ui.components.PlayIcon
import dev.yesandbox.ytmvault.ui.components.SkipNextIcon
import dev.yesandbox.ytmvault.ui.components.SkipPreviousIcon
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.formatDurationMs

/**
 * Thumb-first Full Player overlay with artwork, scrubbable progress, transport controls,
 * and Up Next queue.
 */
@Composable
fun FullPlayerSheet(
    playerState: PlayerUiState,
    actions: FullPlayerActions,
    modifier: Modifier = Modifier,
) {
    val active = playerState.currentItem
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FullPlayerHeader(active = active, onClose = actions.onClose)
            if (active == null) {
                Text(text = "Nothing playing", style = MaterialTheme.typography.titleLarge)
                return@Surface
            }
            FullPlayerArtwork(active = active)
            if (playerState.errorMessage != null) {
                FullPlayerErrorBanner(message = playerState.errorMessage)
            }
            PlayerScrubber(
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                onSeekTo = actions.onSeekTo,
            )
            PlayerTransportRow(playerState = playerState, actions = actions)
            Text(
                text = "Up Next (${playerState.queue.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            UpNextQueueList(
                playerState = playerState,
                onSelectQueueIndex = actions.onSelectQueueIndex,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FullPlayerHeader(
    active: PlayerQueueItem?,
    onClose: () -> Unit,
) {
    val semantic = vaultSemanticColors()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onClose,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text("Close")
        }
        if (active != null) {
            VaultStatusBadge(
                label = if (active.isVaulted) "OFFLINE VAULT" else "STREAM",
                containerColor =
                    if (active.isVaulted) {
                        semantic.vaultedContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                contentColor =
                    if (active.isVaulted) {
                        semantic.vaulted
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

@Composable
private fun FullPlayerArtwork(active: PlayerQueueItem) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TrackArtworkThumb(
            localCoverPath = active.localCoverPath,
            thumbnailUrl = active.thumbnailUrl,
            title = active.title,
            sizeDp = 196,
        )
        Text(
            text = active.title,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text =
                listOfNotNull(active.artist, active.album)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FullPlayerErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
    }
}

@Composable
private fun UpNextQueueList(
    playerState: PlayerUiState,
    onSelectQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(
            items = playerState.queue,
            key = { index, item -> "${index}_${item.videoId}" },
        ) { index, item ->
            UpNextQueueRow(
                index = index,
                item = item,
                isCurrent = index == playerState.currentIndex,
                onClick = { onSelectQueueIndex(index) },
            )
        }
    }
}

@Composable
private fun UpNextQueueRow(
    index: Int,
    item: PlayerQueueItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isCurrent) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ).clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = if (isCurrent) "PLAYING" else "#${index + 1}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayerScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
) {
    val maxDuration = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / maxDuration.toFloat()).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = fraction,
            onValueChange = { newFraction ->
                onSeekTo((newFraction * maxDuration).toLong())
            },
            enabled = durationMs > 0L,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMs(positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlayerTransportRow(
    playerState: PlayerUiState,
    actions: FullPlayerActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(
            onClick = actions.onToggleShuffle,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(if (playerState.shuffleEnabled) "Shuffle On" else "Shuffle")
        }
        IconButton(
            onClick = actions.onSkipPrevious,
            enabled = playerState.hasPrevious,
            modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 52.dp),
        ) {
            SkipPreviousIcon(size = 28.dp)
        }
        Button(
            onClick = actions.onTogglePlayPause,
            shape = CircleShape,
            modifier = Modifier.size(64.dp),
        ) {
            if (playerState.status == PlaybackStatus.PLAYING ||
                playerState.status == PlaybackStatus.BUFFERING
            ) {
                PauseIcon(tint = MaterialTheme.colorScheme.onPrimary, size = 26.dp)
            } else {
                PlayIcon(tint = MaterialTheme.colorScheme.onPrimary, size = 26.dp)
            }
        }
        IconButton(
            onClick = actions.onSkipNext,
            enabled = playerState.hasNext,
            modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 52.dp),
        ) {
            SkipNextIcon(size = 28.dp)
        }
        FilledTonalButton(
            onClick = actions.onCycleRepeat,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(
                when (playerState.repeatMode) {
                    RepeatMode.OFF -> "Repeat Off"
                    RepeatMode.ALL -> "Repeat All"
                    RepeatMode.ONE -> "Repeat 1"
                },
            )
        }
    }
}
