package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.domain.CatalogPlaylist
import dev.yesandbox.ytmvault.domain.CatalogTrack
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * OAuth2 PKCE token payload returned by Spotify Accounts API.
 */
@Serializable
data class SpotifyTokenResponse(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("token_type")
    val tokenType: String = "Bearer",
    @SerialName("expires_in")
    val expiresInSec: Int = 3600,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
    val scope: String? = null,
)

/**
 * Summary of importing a Spotify playlist into the local vault via YouTube Music resolution.
 */
data class SpotifyImportResult(
    val playlistId: String,
    val spotifyPlaylistId: String,
    val title: String,
    val totalTracks: Int,
    val resolvedTracks: Int,
    val unresolvedTitles: List<String>,
)

/**
 * Spotify OAuth2 PKCE + Web API playlist client and cross-platform importer resolving tracks
 * to YouTube Music video IDs via [YouTubeMediaProvider] and [AutoHealMatcher].
 */
@Suppress("LongParameterList")
class SpotifyPlaylistImporter(
    private val httpClient: HttpClient,
    private val json: Json,
    private val mediaProvider: YouTubeMediaProvider,
    private val autoHealMatcher: AutoHealMatcher,
    private val repository: VaultRepository,
    private val accountsBaseUrl: String = DEFAULT_ACCOUNTS_BASE_URL,
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
) {
    /**
     * Builds the Spotify OAuth2 PKCE authorization URL.
     */
    fun buildAuthorizeUrl(
        clientId: String,
        redirectUri: String,
        codeChallenge: String,
        state: String,
        scopes: List<String> = DEFAULT_SCOPES,
    ): String {
        val builder = URLBuilder("$accountsBaseUrl/authorize")
        builder.parameters.append("client_id", clientId)
        builder.parameters.append("response_type", "code")
        builder.parameters.append("redirect_uri", redirectUri)
        builder.parameters.append("code_challenge_method", "S256")
        builder.parameters.append("code_challenge", codeChallenge)
        builder.parameters.append("state", state)
        if (scopes.isNotEmpty()) {
            builder.parameters.append("scope", scopes.joinToString(" "))
        }
        return builder.buildString()
    }

    /**
     * Exchanges an authorization [code] + PKCE [codeVerifier] for an access/refresh token pair.
     */
    suspend fun exchangeAuthorizationCode(
        clientId: String,
        code: String,
        redirectUri: String,
        codeVerifier: String,
    ): SpotifyTokenResponse? {
        val response =
            httpClient.submitForm(
                url = "$accountsBaseUrl/api/token",
                formParameters =
                    parameters {
                        append("grant_type", "authorization_code")
                        append("client_id", clientId)
                        append("code", code)
                        append("redirect_uri", redirectUri)
                        append("code_verifier", codeVerifier)
                    },
            )
        if (!response.status.isSuccess()) return null
        return runCatching { json.decodeFromString<SpotifyTokenResponse>(response.bodyAsText()) }.getOrNull()
    }

    /**
     * Fetches a Spotify playlist and all paginated tracks as a [CatalogPlaylist].
     */
    suspend fun fetchSpotifyPlaylist(
        playlistId: String,
        accessToken: String,
    ): CatalogPlaylist? {
        val cleanId = extractPlaylistId(playlistId)
        val playlistDto =
            if (cleanId.isEmpty() || accessToken.isBlank()) {
                null
            } else {
                val metaResponse =
                    httpClient.get("$apiBaseUrl/v1/playlists/$cleanId") {
                        header(HttpHeaders.Authorization, "Bearer $accessToken")
                        parameter("fields", "id,name,description,images")
                    }
                if (metaResponse.status.isSuccess()) {
                    runCatching { json.decodeFromString<SpotifyPlaylistDto>(metaResponse.bodyAsText()) }.getOrNull()
                } else {
                    null
                }
            }
        return playlistDto?.let { dto ->
            val tracks = fetchAllPlaylistTracks(cleanId = cleanId, accessToken = accessToken)
            CatalogPlaylist(
                sourceId = dto.id.ifBlank { cleanId },
                sourceName = SOURCE_NAME,
                title = dto.name.ifBlank { "Spotify Playlist $cleanId" },
                description = dto.description?.takeIf { it.isNotBlank() },
                coverUrl = dto.images.firstOrNull()?.url,
                tracks = tracks.toImmutableList(),
            )
        }
    }

    private suspend fun fetchAllPlaylistTracks(
        cleanId: String,
        accessToken: String,
    ): List<CatalogTrack> {
        val tracks = mutableListOf<CatalogTrack>()
        var offset = 0
        var hasMore = true
        while (hasMore) {
            val pageResponse =
                httpClient.get("$apiBaseUrl/v1/playlists/$cleanId/tracks") {
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                    parameter("limit", PAGE_LIMIT)
                    parameter("offset", offset)
                }
            val page =
                if (pageResponse.status.isSuccess()) {
                    runCatching { json.decodeFromString<SpotifyTracksPageDto>(pageResponse.bodyAsText()) }.getOrNull()
                } else {
                    null
                }
            if (page == null) {
                hasMore = false
            } else {
                page.items.mapNotNull { it.track?.toCatalogTrack() }.forEach { tracks += it }
                offset += page.items.size
                hasMore = page.next != null && page.items.isNotEmpty()
            }
        }
        return tracks
    }

    /**
     * Imports a Spotify playlist into the local vault by resolving each [CatalogTrack] against
     * [YouTubeMediaProvider] + [AutoHealMatcher.findBestMatch] and persisting enriched metadata.
     */
    suspend fun importPlaylist(
        playlistId: String,
        accessToken: String,
    ): SpotifyImportResult? {
        val catalogPlaylist = fetchSpotifyPlaylist(playlistId, accessToken) ?: return null
        val nowIso = isoTimestampFormatter(nowProvider())
        val resolvedEntries = mutableListOf<ImportedTrackEntry>()
        val enrichedMetadata = mutableListOf<Pair<String, CatalogTrack>>()
        val unresolvedTitles = mutableListOf<String>()

        catalogPlaylist.tracks.forEach { catalogTrack ->
            val matched = resolveCatalogTrackToYouTube(catalogTrack)
            if (matched == null) {
                unresolvedTitles += catalogTrack.title
            } else {
                resolvedEntries +=
                    buildImportedEntry(
                        position = resolvedEntries.size,
                        catalogTrack = catalogTrack,
                        matched = matched,
                    )
                enrichedMetadata += matched.videoId to catalogTrack
            }
        }

        val savedPlaylistId =
            persistImportedSpotifyPlaylist(
                catalogPlaylist = catalogPlaylist,
                resolvedEntries = resolvedEntries,
                enrichedMetadata = enrichedMetadata,
                nowIso = nowIso,
            )

        return SpotifyImportResult(
            playlistId = savedPlaylistId,
            spotifyPlaylistId = catalogPlaylist.sourceId,
            title = catalogPlaylist.title,
            totalTracks = catalogPlaylist.tracks.size,
            resolvedTracks = resolvedEntries.size,
            unresolvedTitles = unresolvedTitles,
        )
    }

    private suspend fun resolveCatalogTrackToYouTube(catalogTrack: CatalogTrack): RemoteTrack? {
        val query =
            listOf(catalogTrack.title, catalogTrack.artists.firstOrNull().orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" ")
        val candidates =
            if (query.isBlank()) {
                persistentListOf()
            } else {
                mediaProvider.searchTracks(query = query, limit = SEARCH_LIMIT)
            }
        return autoHealMatcher.findBestMatch(
            title = catalogTrack.title,
            artists = catalogTrack.artists,
            durationSec = catalogTrack.durationSec,
            candidates = candidates,
        )
    }

    private fun buildImportedEntry(
        position: Int,
        catalogTrack: CatalogTrack,
        matched: RemoteTrack,
    ): ImportedTrackEntry =
        ImportedTrackEntry(
            position = position,
            videoId = matched.videoId,
            replacementVideoId = null,
            title = catalogTrack.title,
            artists = catalogTrack.artists.ifEmpty { matched.artists },
            album = catalogTrack.album ?: matched.album,
            durationSec = if (catalogTrack.durationSec > 0) catalogTrack.durationSec else matched.durationSec,
            remoteStatus = RemoteStatus.AVAILABLE,
            removedFromRemoteAt = null,
            localAudioPath = null,
            localCoverPath = null,
            audioCodec = null,
            bitrateKbps = null,
            fileSha256 = null,
            downloadedAt = null,
        )

    private suspend fun persistImportedSpotifyPlaylist(
        catalogPlaylist: CatalogPlaylist,
        resolvedEntries: List<ImportedTrackEntry>,
        enrichedMetadata: List<Pair<String, CatalogTrack>>,
        nowIso: String,
    ): String {
        val savedPlaylistId =
            repository.saveImportedPlaylist(
                playlist =
                    Playlist(
                        id = idGenerator(),
                        ytBrowseId = null,
                        title = catalogPlaylist.title,
                        description = catalogPlaylist.description,
                        coverLocalPath = null,
                        syncMode = SyncMode.MANUAL,
                        autoHealEnabled = true,
                        lastSyncedAt = null,
                        createdAt = nowIso,
                        updatedAt = nowIso,
                    ),
                tracks = resolvedEntries,
                nowIso = nowIso,
                idGenerator = idGenerator,
            )

        enrichedMetadata.forEach { (videoId, catalogTrack) ->
            repository.updateTrackEnrichedMetadata(
                videoId = videoId,
                album = catalogTrack.album,
                releaseYear = catalogTrack.releaseYear,
                genre = catalogTrack.genre,
                isrc = catalogTrack.isrc,
                mbid = null,
                hdCoverUrl = catalogTrack.coverUrl,
                metadataSource = SOURCE_NAME,
                enrichedAtIso = nowIso,
            )
        }
        return savedPlaylistId
    }

    private fun extractPlaylistId(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("spotify:playlist:") -> trimmed.substringAfter("spotify:playlist:")
            trimmed.contains("open.spotify.com/playlist/") ->
                trimmed.substringAfter("open.spotify.com/playlist/").substringBefore('?').substringBefore('/')
            else -> trimmed
        }
    }

    private fun SpotifyTrackDto.toCatalogTrack(): CatalogTrack? {
        if (name.isBlank()) return null
        val artistNames = artists.mapNotNull { it.name.takeIf { n -> n.isNotBlank() } }.toImmutableList()
        val year =
            album
                ?.releaseDate
                ?.take(4)
                ?.toIntOrNull()
                ?.takeIf { it in MIN_YEAR..MAX_YEAR }
        return CatalogTrack(
            sourceId = id.ifBlank { name },
            sourceName = SOURCE_NAME,
            title = name,
            artists = artistNames,
            album = album?.name?.takeIf { it.isNotBlank() },
            durationSec = (durationMs / MS_PER_SEC).coerceAtLeast(0),
            isrc = externalIds?.isrc?.takeIf { it.isNotBlank() },
            releaseYear = year,
            coverUrl = album?.images?.firstOrNull()?.url,
        )
    }

    companion object {
        const val SOURCE_NAME = "spotify"
        const val DEFAULT_ACCOUNTS_BASE_URL = "https://accounts.spotify.com"
        const val DEFAULT_API_BASE_URL = "https://api.spotify.com"
        val DEFAULT_SCOPES = listOf("playlist-read-private", "playlist-read-collaborative")
        private const val PAGE_LIMIT = 100
        private const val SEARCH_LIMIT = 10
        private const val MS_PER_SEC = 1000
        private const val MIN_YEAR = 1900
        private const val MAX_YEAR = 2100
    }
}

@Serializable
internal data class SpotifyPlaylistDto(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val images: List<SpotifyImageDto> = emptyList(),
)

@Serializable
internal data class SpotifyTracksPageDto(
    val items: List<SpotifyPlaylistItemDto> = emptyList(),
    val next: String? = null,
)

@Serializable
internal data class SpotifyPlaylistItemDto(
    val track: SpotifyTrackDto? = null,
)

@Serializable
internal data class SpotifyTrackDto(
    val id: String = "",
    val name: String = "",
    @SerialName("duration_ms")
    val durationMs: Int = 0,
    val artists: List<SpotifyArtistDto> = emptyList(),
    val album: SpotifyAlbumDto? = null,
    @SerialName("external_ids")
    val externalIds: SpotifyExternalIdsDto? = null,
)

@Serializable
internal data class SpotifyArtistDto(
    val name: String = "",
)

@Serializable
internal data class SpotifyAlbumDto(
    val name: String? = null,
    @SerialName("release_date")
    val releaseDate: String? = null,
    val images: List<SpotifyImageDto> = emptyList(),
)

@Serializable
internal data class SpotifyImageDto(
    val url: String = "",
)

@Serializable
internal data class SpotifyExternalIdsDto(
    val isrc: String? = null,
)
