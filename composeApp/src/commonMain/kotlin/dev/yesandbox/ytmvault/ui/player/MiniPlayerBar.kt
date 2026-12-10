package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.ui.components.PauseIcon
import dev.yesandbox.ytmvault.ui.components.PlayIcon
import dev.yesandbox.ytmvault.ui.components.SkipNextIcon
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb

/**
 * Persistent thumb-first Mini-Player docked above navigation controls.
 */
@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = playerState.currentItem ?: return
    val progress =
        if (playerState.durationMs > 0L) {
            (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable(onClick = onOpenFullPlayer),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MiniPlayerRow(
                active = active,
                playerState = playerState,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
            )
        }
    }
}

@Composable
private fun MiniPlayerRow(
    active: PlayerQueueItem,
    playerState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TrackArtworkThumb(
            localCoverPath = active.localCoverPath,
            thumbnailUrl = active.thumbnailUrl,
            title = active.title,
            sizeDp = 44,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = active.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                playerState.errorMessage
                    ?: if (active.isVaulted) "${active.artist} · Vaulted" else "${active.artist} · Stream"
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (playerState.errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MiniPlayerControls(
            status = playerState.status,
            hasNext = playerState.hasNext,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
        )
    }
}

@Composable
private fun MiniPlayerControls(
    status: PlaybackStatus,
    hasNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            if (status == PlaybackStatus.PLAYING || status == PlaybackStatus.BUFFERING) {
                PauseIcon(tint = MaterialTheme.colorScheme.primary)
            } else {
                PlayIcon(tint = MaterialTheme.colorScheme.primary)
            }
        }
        IconButton(
            onClick = onSkipNext,
            enabled = hasNext,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            SkipNextIcon(
                tint =
                    if (hasNext) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    },
            )
        }
    }
}
