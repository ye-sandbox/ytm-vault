package dev.yesandbox.ytmvault.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.Serializable

/**
 * Synchronization policy configured for a local playlist.
 */
@Serializable
enum class SyncMode {
    MANUAL,
    AUTO_OFFLINE,
}

/**
 * Upstream availability state of a YouTube Music video.
 */
@Serializable
enum class RemoteStatus {
    AVAILABLE,
    UNAVAILABLE_ON_YT,
    REPLACED,
}

/**
 * Origin of a track entry within a playlist.
 */
@Serializable
enum class TrackOrigin {
    REMOTE_SYNC,
    LOCAL_USER,
    IMPORTED,
}

/**
 * Execution state of a lazy background audio download job.
 */
@Serializable
enum class DownloadStatus {
    PENDING,
    RUNNING,
    DONE,
    FAILED,
    PAUSED,
}

/**
 * Persistent background audio download job queued for a track.
 */
data class DownloadJob(
    val id: String,
    val videoId: String,
    val status: DownloadStatus,
    val priority: Int,
    val attempts: Int,
    val lastError: String?,
    val nextRetryAt: String?,
    val createdAt: String,
    val updatedAt: String,
)

/**
 * Local representation of a music playlist in the immutable vault.
 */
data class Playlist(
    val id: String,
    val ytBrowseId: String?,
    val title: String,
    val description: String?,
    val coverLocalPath: String?,
    val syncMode: SyncMode,
    val autoHealEnabled: Boolean,
    val lastSyncedAt: String?,
    val createdAt: String,
    val updatedAt: String,
)

/**
 * Local representation of an audio track and its permanent vault file metadata.
 */
data class Track(
    val videoId: String,
    val replacementVideoId: String?,
    val title: String,
    val artists: ImmutableList<String>,
    val album: String?,
    val durationSec: Int,
    val thumbnailUrl: String?,
    val remoteStatus: RemoteStatus,
    val localAudioPath: String?,
    val localCoverPath: String?,
    val audioCodec: String?,
    val bitrateKbps: Int?,
    val fileSha256: String?,
    val downloadedAt: String?,
    val createdAt: String,
    val updatedAt: String,
)

/**
 * Membership record linking a track to a playlist while preserving tombstones.
 */
data class PlaylistItem(
    val id: String,
    val playlistId: String,
    val videoId: String,
    val position: Int,
    val origin: TrackOrigin,
    val addedAt: String,
    val removedFromRemoteAt: String?,
    val deletedByUserLocally: Boolean,
)
