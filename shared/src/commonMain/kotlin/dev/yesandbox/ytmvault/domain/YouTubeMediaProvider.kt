package dev.yesandbox.ytmvault.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Upstream track metadata returned by a media provider adapter.
 */
data class RemoteTrack(
    val videoId: String,
    val title: String,
    val artists: ImmutableList<String>,
    val album: String?,
    val durationSec: Int,
    val thumbnailUrl: String?,
)

/**
 * Upstream account playlist summary returned from the authenticated YouTube Music library.
 */
data class RemoteAccountPlaylist(
    val browseId: String,
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
)

/**
 * Upstream playlist snapshot returned by a media provider adapter.
 */
data class RemotePlaylistSnapshot(
    val browseId: String,
    val title: String,
    val description: String?,
    val tracks: ImmutableList<RemoteTrack>,
)

/**
 * Resolved audio stream descriptor ready for playback or vault download.
 */
data class AudioStream(
    val videoId: String,
    val streamUrl: String,
    val codec: String,
    val bitrateKbps: Int,
    val requiresAuthSession: Boolean,
)

/**
 * Pluggable boundary isolating InnerTube/extractor implementations from domain logic.
 */
interface YouTubeMediaProvider {
    suspend fun searchTracks(
        query: String,
        limit: Int = 20,
    ): ImmutableList<RemoteTrack>

    suspend fun fetchAccountPlaylists(): ImmutableList<RemoteAccountPlaylist> = persistentListOf()

    suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot

    suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream?
}
