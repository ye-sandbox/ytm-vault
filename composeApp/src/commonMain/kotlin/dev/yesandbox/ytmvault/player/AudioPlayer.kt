package dev.yesandbox.ytmvault.player

import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import kotlinx.coroutines.flow.StateFlow

/**
 * Low-level playback lifecycle state emitted by a platform [AudioPlayer] backend.
 */
enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR,
}

/**
 * Queue repeat policy for [PlayerController].
 */
enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

/**
 * Immutable queue item rendered by Mini-Player, Full Player, and Up Next drawer.
 */
@Immutable
data class PlayerQueueItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationSec: Int,
    val localAudioPath: String?,
    val localCoverPath: String?,
    val thumbnailUrl: String?,
    val isTombstoned: Boolean = false,
) {
    val isVaulted: Boolean
        get() = !localAudioPath.isNullOrBlank()
}

/**
 * Converts a local vault [Track] into a [PlayerQueueItem].
 */
fun Track.toQueueItem(): PlayerQueueItem =
    PlayerQueueItem(
        videoId = replacementVideoId ?: videoId,
        title = title,
        artist = artists.joinToString(", ").ifBlank { "Unknown Artist" },
        album = album,
        durationSec = durationSec,
        localAudioPath = localAudioPath,
        localCoverPath = localCoverPath,
        thumbnailUrl = thumbnailUrl,
        isTombstoned = remoteStatus == dev.yesandbox.ytmvault.domain.RemoteStatus.UNAVAILABLE_ON_YT,
    )

/**
 * Converts an upstream [RemoteTrack] into a streamable [PlayerQueueItem].
 */
fun RemoteTrack.toQueueItem(): PlayerQueueItem =
    PlayerQueueItem(
        videoId = videoId,
        title = title,
        artist = artists.joinToString(", ").ifBlank { "Unknown Artist" },
        album = album,
        durationSec = durationSec,
        localAudioPath = null,
        localCoverPath = null,
        thumbnailUrl = thumbnailUrl,
        isTombstoned = false,
    )

/**
 * Raw state snapshot from a platform [AudioPlayer] backend.
 */
@Immutable
data class AudioBackendState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
    val isBackendAvailable: Boolean = true,
)

/**
 * Cross-platform audio playback engine implemented via Media3/ExoPlayer on Android
 * and `mpv` IPC on Desktop JVM.
 */
interface AudioPlayer {
    val state: StateFlow<AudioBackendState>

    @Suppress("LongParameterList")
    suspend fun playSource(
        source: String,
        title: String,
        artist: String,
        cacheKey: String? = null,
        album: String? = null,
        artworkUri: String? = null,
    )

    suspend fun pause()

    suspend fun resume()

    suspend fun seekTo(positionMs: Long)

    suspend fun stop()

    fun release()
}
