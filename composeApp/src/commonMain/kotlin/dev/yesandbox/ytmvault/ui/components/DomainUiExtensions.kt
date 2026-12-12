package dev.yesandbox.ytmvault.ui.components

import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState

val Track.isVaulted: Boolean
    get() = !localAudioPath.isNullOrBlank()

val Track.isTombstoned: Boolean
    get() = remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT

val Track.isReplaced: Boolean
    get() = remoteStatus == RemoteStatus.REPLACED || replacementVideoId != null

val Track.artistsLabel: String
    get() = artists.joinToString(", ").ifBlank { "Unknown Artist" }

val Track.coverPath: String?
    get() = localCoverPath ?: thumbnailUrl

val PlayerQueueItem.artistsLabel: String
    get() = artist.ifBlank { "Unknown Artist" }

val PlayerQueueItem.coverPath: String?
    get() = localCoverPath ?: thumbnailUrl

val PlayerUiState.isPlaying: Boolean
    get() = status == PlaybackStatus.PLAYING

val PlayerUiState.progress: Float
    get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

val VaultHealthSummary.offlineRatio: Float
    get() = if (totalTracks == 0) 0f else (downloadedTracks.toFloat() / totalTracks.toFloat()).coerceIn(0f, 1f)

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
