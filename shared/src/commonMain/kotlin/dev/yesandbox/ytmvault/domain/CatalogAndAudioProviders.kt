package dev.yesandbox.ytmvault.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * Rich catalog track metadata returned by metadata-first providers (Deezer, Spotify, MusicBrainz).
 */
data class CatalogTrack(
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val artists: ImmutableList<String>,
    val album: String? = null,
    val durationSec: Int = 0,
    val isrc: String? = null,
    val releaseYear: Int? = null,
    val genre: String? = null,
    val coverUrl: String? = null,
    val mbid: String? = null,
)

/**
 * Rich catalog playlist returned by a [CatalogProvider].
 */
data class CatalogPlaylist(
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val description: String? = null,
    val coverUrl: String? = null,
    val tracks: ImmutableList<CatalogTrack> = persistentListOf(),
)

/**
 * Metadata-only catalog provider (playlists, track search, ISRC lookup) decoupled from audio streaming.
 */
interface CatalogProvider {
    val sourceName: String

    suspend fun searchCatalogTracks(
        query: String,
        limit: Int = 20,
    ): ImmutableList<CatalogTrack>

    suspend fun fetchCatalogPlaylist(playlistId: String): CatalogPlaylist? = null

    suspend fun lookupByIsrc(isrc: String): CatalogTrack? = null
}

/**
 * Audio stream source provider responsible for resolving playable audio streams.
 */
interface AudioSourceProvider {
    suspend fun searchAudioSources(
        query: String,
        limit: Int = 20,
    ): ImmutableList<RemoteTrack>

    suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream?
}

/**
 * Maps a YouTube Music [RemoteTrack] into a [CatalogTrack].
 */
fun RemoteTrack.toCatalogTrack(sourceName: String = "youtube_music"): CatalogTrack =
    CatalogTrack(
        sourceId = videoId,
        sourceName = sourceName,
        title = title,
        artists = artists,
        album = album,
        durationSec = durationSec,
        coverUrl = thumbnailUrl,
    )

/**
 * Maps a [RemotePlaylistSnapshot] into a [CatalogPlaylist].
 */
fun RemotePlaylistSnapshot.toCatalogPlaylist(sourceName: String = "youtube_music"): CatalogPlaylist =
    CatalogPlaylist(
        sourceId = browseId,
        sourceName = sourceName,
        title = title,
        description = description,
        tracks = tracks.map { it.toCatalogTrack(sourceName) }.toImmutableList(),
    )
