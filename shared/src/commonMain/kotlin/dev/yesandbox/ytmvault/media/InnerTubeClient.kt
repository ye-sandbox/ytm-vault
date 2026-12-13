package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Configuration for YouTube Music InnerTube API requests.
 */
data class InnerTubeClientConfig(
    val baseUrl: String = "https://music.youtube.com/youtubei/v1",
    val clientName: String = "WEB_REMIX",
    val clientVersion: String = "1.20250310.01.00",
    val hl: String = "en",
    val gl: String = "US",
)

/**
 * Ktor-based YouTube Music InnerTube API client with optional [AuthSessionVault] signing.
 */
class InnerTubeClient(
    private val httpClient: HttpClient,
    private val authSessionVault: AuthSessionVault,
    private val json: Json,
    private val config: InnerTubeClientConfig = InnerTubeClientConfig(),
) {
    /**
     * Searches YouTube Music songs for [query], capped at [limit] items.
     */
    suspend fun searchTracks(
        query: String,
        limit: Int = 20,
        useAuth: Boolean = false,
    ): ImmutableList<RemoteTrack> {
        if (query.isBlank() || limit <= 0) return emptyList<RemoteTrack>().toImmutableList()

        val payload =
            buildJsonObject {
                put("context", buildClientContext())
                put("query", query)
                put("params", SONGS_SEARCH_PARAMS)
            }
        val root = postEndpoint(endpoint = "search", body = payload, useAuth = useAuth)
        return InnerTubeParser.parseSearchTracks(root = root, limit = limit)
    }

    /**
     * Fetches the authenticated account's library playlists (`FEmusic_liked_playlists`).
     */
    suspend fun fetchAccountPlaylists(): ImmutableList<RemoteAccountPlaylist> {
        if (authSessionVault.buildAuthHeaders().isEmpty()) {
            throw InnerTubeException(
                statusCode = 401,
                endpoint = "browse",
                message = "YouTube Music account session is required to load account playlists.",
            )
        }
        val payload =
            buildJsonObject {
                put("context", buildClientContext())
                put("browseId", ACCOUNT_PLAYLISTS_BROWSE_ID)
            }
        val root = postEndpoint(endpoint = "browse", body = payload, useAuth = true)
        return InnerTubeAccountPlaylistParser.parseAccountPlaylists(root)
    }

    /**
     * Fetches playlist metadata and tracks for [browseId].
     */
    suspend fun fetchPlaylist(
        browseId: String,
        useAuth: Boolean = true,
    ): RemotePlaylistSnapshot {
        val normalizedBrowseId =
            if (browseId.startsWith("PL") || browseId.startsWith("OLAK") || browseId.startsWith("RD")) {
                "VL$browseId"
            } else {
                browseId
            }

        val payload =
            buildJsonObject {
                put("context", buildClientContext())
                put("browseId", normalizedBrowseId)
            }
        val root = postEndpoint(endpoint = "browse", body = payload, useAuth = useAuth)
        return InnerTubeParser.parsePlaylistSnapshot(root = root, requestedBrowseId = browseId)
    }

    /**
     * Resolves an audio-only [AudioStream] for [videoId] from InnerTube `/player`.
     */
    suspend fun resolveAudioStream(
        videoId: String,
        useAuth: Boolean,
    ): AudioStream? {
        val payload =
            buildJsonObject {
                put("context", buildClientContext())
                put("videoId", videoId)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("signatureTimestamp", DEFAULT_STS)
                    }
                }
            }
        val root = postEndpoint(endpoint = "player", body = payload, useAuth = useAuth)
        return InnerTubeParser.parseAudioStream(
            root = root,
            videoId = videoId,
            requiresAuthSession = useAuth,
        )
    }

    private suspend fun postEndpoint(
        endpoint: String,
        body: JsonObject,
        useAuth: Boolean,
    ): JsonObject {
        val authHeaders =
            if (useAuth) {
                authSessionVault.buildAuthHeaders()
            } else {
                emptyMap()
            }

        val response =
            httpClient.post("${config.baseUrl}/$endpoint") {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.AcceptLanguage, config.hl)
                authHeaders.forEach { (name, value) ->
                    header(name, value)
                }
                setBody(body.toString())
            }

        val responseText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw InnerTubeException(
                statusCode = response.status.value,
                endpoint = endpoint,
                message = "InnerTube $endpoint failed with HTTP ${response.status.value}",
            )
        }
        return json.parseToJsonElement(responseText).jsonObject
    }

    private fun buildClientContext(): JsonObject =
        buildJsonObject {
            putJsonObject("client") {
                put("clientName", config.clientName)
                put("clientVersion", config.clientVersion)
                put("hl", config.hl)
                put("gl", config.gl)
            }
        }

    private companion object {
        const val ACCOUNT_PLAYLISTS_BROWSE_ID = "FEmusic_liked_playlists"
        const val SONGS_SEARCH_PARAMS = "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"
        const val DEFAULT_STS = 20050
    }
}

/**
 * Exception raised when an InnerTube endpoint returns a non-success HTTP status.
 */
class InnerTubeException(
    val statusCode: Int,
    val endpoint: String,
    override val message: String,
) : IllegalStateException(message)
