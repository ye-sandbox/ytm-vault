package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import dev.yesandbox.ytmvault.ui.components.coverPath
import dev.yesandbox.ytmvault.ui.components.formatDuration
import dev.yesandbox.ytmvault.ui.components.progress
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun PlayerStageContent(
    active: PlayerQueueItem,
    playerState: PlayerUiState,
    actions: FullPlayerActions,
    resolvedError: String?,
    artworkSize: Dp,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val durationSec =
        if (playerState.durationMs > 0L) {
            (playerState.durationMs / 1000L).toInt()
        } else {
            active.durationSec
        }
    val positionSec = (playerState.positionMs / 1000L).toInt()
    val subtitle =
        buildString {
            append(active.artistsLabel)
            if (!active.album.isNullOrBlank()) {
                append(" · ")
                append(active.album)
            }
        }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        TrackArtworkThumb(
            coverPath = active.coverPath,
            fallbackTitle = active.title,
            size = artworkSize,
            cornerRadius = VaultRadii.Sheet,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = active.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("full_player_title"),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("full_player_subtitle"),
            )
        }
        if (resolvedError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            PlayerErrorBanner(message = resolvedError)
        }
        Spacer(modifier = Modifier.height(12.dp))
        PlayerScrubber(
            videoId = active.videoId,
            positionSec = positionSec,
            durationSec = durationSec,
            progress = playerState.progress,
            onSeekTo = { fraction ->
                val targetMs = (durationSec * 1000L * fraction).roundToLong().coerceAtLeast(0L)
                actions.onSeekTo(targetMs)
            },
        )
        Spacer(modifier = Modifier.height(12.dp))
        PlayerTransportBar(playerState = playerState, actions = actions, reducedMotion = reducedMotion)
    }
}

@Composable
internal fun PlayerScrubber(
    videoId: String,
    positionSec: Int,
    durationSec: Int,
    progress: Float,
    onSeekTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember(videoId) { mutableStateOf(false) }
    var dragFraction by remember(videoId) { mutableFloatStateOf(progress) }
    val displayedProgress = if (isDragging) dragFraction else progress
    val displayedPositionSec =
        if (isDragging) {
            (durationSec * dragFraction).roundToInt().coerceIn(0, durationSec.coerceAtLeast(0))
        } else {
            positionSec
        }

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = displayedProgress,
            onValueChange = { next ->
                isDragging = true
                dragFraction = next.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                val committed = dragFraction
                isDragging = false
                onSeekTo(committed)
            },
            colors =
                SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            modifier = Modifier.fillMaxWidth().testTag("player_seek_slider"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(displayedPositionSec),
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (isDragging) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.testTag("player_position_time"),
            )
            Text(
                text = formatDuration(durationSec),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("player_duration_time"),
            )
        }
    }
}
