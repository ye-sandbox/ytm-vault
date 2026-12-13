package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.domain.CatalogPlaylist
import dev.yesandbox.ytmvault.domain.CatalogProvider
import dev.yesandbox.ytmvault.domain.CatalogTrack
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Unauthenticated public Deezer API client implementing [CatalogProvider]
 * for track search, ISRC lookup, and public playlist metadata.
 */
class DeezerPublicCatalogClient(
    private val httpClient: HttpClient,
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : CatalogProvider {
    override val sourceName: String = SOURCE_NAME

    override suspend fun searchCatalogTracks(
        query: String,
        limit: Int,
    ): ImmutableList<CatalogTrack> {
        val trimmed = query.trim()
        val response =
            if (trimmed.isEmpty()) {
                null
            } else {
                httpClient.get("$baseUrl/search") {
                    parameter("q", trimmed)
                    parameter("limit", limit.coerceIn(1, MAX_LIMIT))
                }
            }
        val payload =
            if (response != null && response.status.isSuccess()) {
                runCatching { json.decodeFromString<DeezerSearchResponse>(response.bodyAsText()) }.getOrNull()
            } else {
                null
            }
        return payload?.data?.map { it.toCatalogTrack() }?.toImmutableList() ?: persistentListOf()
    }

    override suspend fun lookupByIsrc(isrc: String): CatalogTrack? {
        val normalized = isrc.trim().uppercase()
        val response =
            if (normalized.isEmpty()) {
                null
            } else {
                httpClient.get("$baseUrl/track/isrc:$normalized")
            }
        val track =
            if (response != null && response.status.isSuccess()) {
                runCatching { json.decodeFromString<DeezerTrackDto>(response.bodyAsText()) }.getOrNull()
            } else {
                null
            }
        return track?.takeIf { it.id > 0 && it.title.isNotBlank() }?.toCatalogTrack()
    }

    override suspend fun fetchCatalogPlaylist(playlistId: String): CatalogPlaylist? {
        val trimmed = playlistId.trim()
        val response =
            if (trimmed.isEmpty()) {
                null
            } else {
                httpClient.get("$baseUrl/playlist/$trimmed")
            }
        val dto =
            if (response != null && response.status.isSuccess()) {
                runCatching { json.decodeFromString<DeezerPlaylistDto>(response.bodyAsText()) }.getOrNull()
            } else {
                null
            }
        return dto
            ?.takeIf { it.id > 0 && it.title.isNotBlank() }
            ?.let { valid ->
                CatalogPlaylist(
                    sourceId = valid.id.toString(),
                    sourceName = SOURCE_NAME,
                    title = valid.title,
                    description = valid.description?.takeIf { it.isNotBlank() },
                    coverUrl = valid.pictureXl ?: valid.pictureBig ?: valid.pictureMedium,
                    tracks =
                        valid.tracks
                            ?.data
                            ?.map { it.toCatalogTrack() }
                            ?.toImmutableList() ?: persistentListOf(),
                )
            }
    }

    private fun DeezerTrackDto.toCatalogTrack(): CatalogTrack {
        val artistList =
            contributors
                .orEmpty()
                .mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }
                .ifEmpty { listOfNotNull(artist?.name?.takeIf { it.isNotBlank() }) }
                .distinct()
                .toImmutableList()
        val year = releaseDate?.take(4)?.toIntOrNull()?.takeIf { it in MIN_YEAR..MAX_YEAR }
        val cover = album?.coverXl ?: album?.coverBig ?: album?.coverMedium
        return CatalogTrack(
            sourceId = id.toString(),
            sourceName = SOURCE_NAME,
            title = title,
            artists = artistList,
            album = album?.title?.takeIf { it.isNotBlank() },
            durationSec = duration,
            isrc = isrc?.takeIf { it.isNotBlank() },
            releaseYear = year,
            coverUrl = cover,
        )
    }

    companion object {
        const val SOURCE_NAME = "deezer"
        const val DEFAULT_BASE_URL = "https://api.deezer.com"
        private const val MAX_LIMIT = 50
        private const val MIN_YEAR = 1900
        private const val MAX_YEAR = 2100
    }
}

@Serializable
internal data class DeezerSearchResponse(
    val data: List<DeezerTrackDto> = emptyList(),
)

@Serializable
internal data class DeezerPlaylistDto(
    val id: Long = 0L,
    val title: String = "",
    val description: String? = null,
    @SerialName("picture_xl")
    val pictureXl: String? = null,
    @SerialName("picture_big")
    val pictureBig: String? = null,
    @SerialName("picture_medium")
    val pictureMedium: String? = null,
    val tracks: DeezerSearchResponse? = null,
)

@Serializable
internal data class DeezerTrackDto(
    val id: Long = 0L,
    val title: String = "",
    val duration: Int = 0,
    val isrc: String? = null,
    @SerialName("release_date")
    val releaseDate: String? = null,
    val artist: DeezerArtistDto? = null,
    val contributors: List<DeezerArtistDto>? = null,
    val album: DeezerAlbumDto? = null,
)

@Serializable
internal data class DeezerArtistDto(
    val name: String? = null,
)

@Serializable
internal data class DeezerAlbumDto(
    val title: String? = null,
    @SerialName("cover_xl")
    val coverXl: String? = null,
    @SerialName("cover_big")
    val coverBig: String? = null,
    @SerialName("cover_medium")
    val coverMedium: String? = null,
)
