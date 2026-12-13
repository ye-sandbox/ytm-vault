package dev.yesandbox.ytmvault.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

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
 * Bridges both [CatalogProvider] and [AudioSourceProvider] for backwards compatibility.
 */
interface YouTubeMediaProvider :
    CatalogProvider,
    AudioSourceProvider {
    override val sourceName: String
        get() = "youtube_music"

    suspend fun searchTracks(
        query: String,
        limit: Int = 20,
    ): ImmutableList<RemoteTrack>

    suspend fun fetchAccountPlaylists(): ImmutableList<RemoteAccountPlaylist> = persistentListOf()

    suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot

    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream?

    override suspend fun searchCatalogTracks(
        query: String,
        limit: Int,
    ): ImmutableList<CatalogTrack> =
        searchTracks(query = query, limit = limit)
            .map { it.toCatalogTrack(sourceName) }
            .toImmutableList()

    override suspend fun fetchCatalogPlaylist(playlistId: String): CatalogPlaylist? =
        fetchPlaylist(playlistId).toCatalogPlaylist(sourceName)

    override suspend fun searchAudioSources(
        query: String,
        limit: Int,
    ): ImmutableList<RemoteTrack> = searchTracks(query = query, limit = limit)
}
