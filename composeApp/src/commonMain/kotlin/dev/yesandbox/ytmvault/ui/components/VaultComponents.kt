package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.vaultSemanticColors

/**
 * Formats a duration in seconds as `M:SS` or `H:MM:SS`.
 */
fun formatDurationSec(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    val secStr = secs.toString().padStart(2, '0')
    return if (hours > 0) {
        val minStr = mins.toString().padStart(2, '0')
        "$hours:$minStr:$secStr"
    } else {
        "$mins:$secStr"
    }
}

/**
 * Formats a duration in milliseconds as `M:SS`.
 */
fun formatDurationMs(millis: Long): String = formatDurationSec((millis / 1_000L).toInt())

@Composable
fun VaultStatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun TrackArtworkThumb(
    localCoverPath: String?,
    thumbnailUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    sizeDp: Int = 48,
) {
    val model = localCoverPath?.takeIf { it.isNotBlank() } ?: thumbnailUrl
    Box(
        modifier =
            modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title.firstOrNull()?.uppercaseChar()?.toString() ?: "♪",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!model.isNullOrBlank()) {
            AsyncImage(
                model = model,
                contentDescription = title,
                modifier = Modifier.size(sizeDp.dp),
            )
        }
    }
}

@Composable
fun VaultTrackRow(
    track: Track,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDownloadClick: (() -> Unit)? = null,
) {
    val isVaulted = !track.localAudioPath.isNullOrBlank()
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clickable(onClick = onPlayClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackArtworkThumb(
                localCoverPath = track.localCoverPath,
                thumbnailUrl = track.thumbnailUrl,
                title = track.title,
            )
            VaultTrackMetadata(track = track, modifier = Modifier.weight(1f))
            if (!isVaulted && onDownloadClick != null) {
                IconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    DownloadIcon(tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun VaultTrackMetadata(
    track: Track,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text =
                buildString {
                    append(track.artists.joinToString(", ").ifBlank { "Unknown Artist" })
                    if (track.durationSec > 0) {
                        append(" · ")
                        append(formatDurationSec(track.durationSec))
                    }
                },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        VaultTrackBadges(
            isVaulted = !track.localAudioPath.isNullOrBlank(),
            audioCodec = track.audioCodec,
            isTombstoned = track.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT,
        )
    }
}

@Composable
private fun VaultTrackBadges(
    isVaulted: Boolean,
    audioCodec: String?,
    isTombstoned: Boolean,
) {
    val semantic = vaultSemanticColors()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (isVaulted) {
            VaultStatusBadge(
                label = audioCodec?.uppercase() ?: "VAULTED",
                containerColor = semantic.vaultedContainer,
                contentColor = semantic.vaulted,
            )
        } else {
            VaultStatusBadge(
                label = "STREAM",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isTombstoned) {
            VaultStatusBadge(
                label = "TOMBSTONED",
                containerColor = semantic.tombstonedContainer,
                contentColor = semantic.tombstoned,
            )
        }
    }
}

@Composable
fun VaultEmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
