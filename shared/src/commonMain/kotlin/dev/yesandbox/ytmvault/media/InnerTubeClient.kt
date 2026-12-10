package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.domain.AudioStream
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

/**
 * Pure JSON parser translating InnerTube payloads into domain models.
 */
internal object InnerTubeParser {
    fun parseSearchTracks(
        root: JsonObject,
        limit: Int,
    ): ImmutableList<RemoteTrack> {
        val items = collectResponsiveListItems(root)
        return items
            .mapNotNull(::parseResponsiveListItem)
            .distinctBy { it.videoId }
            .take(limit)
            .toImmutableList()
    }

    fun parsePlaylistSnapshot(
        root: JsonObject,
        requestedBrowseId: String,
    ): RemotePlaylistSnapshot {
        val headerObj =
            root["header"]?.objOrNull()?.let { header ->
                header["musicDetailHeaderRenderer"]?.objOrNull()
                    ?: header["musicResponsiveHeaderRenderer"]?.objOrNull()
            } ?: findFirstObject(root, "musicResponsiveHeaderRenderer")

        val title =
            extractRunsText(headerObj?.get("title"))
                ?.takeIf { it.isNotBlank() }
                ?: "YouTube Music Playlist"
        val description = extractRunsText(headerObj?.get("description"))

        val tracks =
            collectResponsiveListItems(root)
                .mapNotNull(::parseResponsiveListItem)
                .distinctBy { it.videoId }
                .toImmutableList()

        return RemotePlaylistSnapshot(
            browseId = requestedBrowseId,
            title = title,
            description = description,
            tracks = tracks,
        )
    }

    fun parseAudioStream(
        root: JsonObject,
        videoId: String,
        requiresAuthSession: Boolean,
    ): AudioStream? {
        val playabilityStatus =
            root["playabilityStatus"]
                ?.objOrNull()
                ?.get("status")
                ?.primitiveContentOrNull()
        val adaptiveFormats =
            if (playabilityStatus == null || playabilityStatus == "OK") {
                root["streamingData"]
                    ?.objOrNull()
                    ?.get("adaptiveFormats")
                    ?.arrayOrNull()
            } else {
                null
            }

        val candidates =
            adaptiveFormats
                ?.mapNotNull { element ->
                    val obj = element.objOrNull()
                    val url = obj?.get("url")?.primitiveContentOrNull()?.takeIf { it.isNotBlank() }
                    val mimeType = obj?.get("mimeType")?.primitiveContentOrNull().orEmpty()
                    if (obj == null || url == null || !mimeType.startsWith("audio/")) {
                        null
                    } else {
                        val bitrateBps = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
                        val codec = extractCodec(mimeType)
                        val isOpus = codec.equals("opus", ignoreCase = true)
                        Triple(
                            AudioStream(
                                videoId = videoId,
                                streamUrl = url,
                                codec = codec,
                                bitrateKbps = (bitrateBps / 1000).coerceAtLeast(1),
                                requiresAuthSession = requiresAuthSession,
                            ),
                            isOpus,
                            bitrateBps,
                        )
                    }
                }.orEmpty()

        val comparator =
            compareByDescending<Triple<AudioStream, Boolean, Int>> { it.second }
                .thenByDescending { it.third }
        return candidates
            .sortedWith(comparator)
            .firstOrNull()
            ?.first
    }

    private fun parseResponsiveListItem(item: JsonObject): RemoteTrack? {
        val videoId = extractVideoId(item)
        val flexColumns = item["flexColumns"]?.arrayOrNull().orEmpty()
        val title =
            flexColumns
                .getOrNull(0)
                ?.let(::extractFlexColumnText)
                ?.takeIf { it.isNotBlank() }

        return if (videoId == null || title == null) {
            null
        } else {
            val secondaryRuns =
                flexColumns
                    .getOrNull(1)
                    ?.let(::extractFlexColumnRuns)
                    .orEmpty()
            RemoteTrack(
                videoId = videoId,
                title = title,
                artists = extractArtists(secondaryRuns).toImmutableList(),
                album = extractAlbum(secondaryRuns),
                durationSec = extractDurationSec(secondaryRuns) ?: extractDurationFromFixedColumns(item) ?: 0,
                thumbnailUrl = extractThumbnailUrl(item),
            )
        }
    }

    private fun extractVideoId(item: JsonObject): String? =
        item["playlistItemData"]?.objOrNull()?.get("videoId")?.primitiveContentOrNull()
            ?: item["overlay"]
                ?.objOrNull()
                ?.get("musicItemThumbnailOverlayRenderer")
                ?.objOrNull()
                ?.get("content")
                ?.objOrNull()
                ?.get("musicPlayButtonRenderer")
                ?.objOrNull()
                ?.get("playNavigationEndpoint")
                ?.objOrNull()
                ?.get("watchEndpoint")
                ?.objOrNull()
                ?.get("videoId")
                ?.primitiveContentOrNull()

    private fun extractThumbnailUrl(item: JsonObject): String? =
        item["thumbnail"]
            ?.objOrNull()
            ?.get("musicThumbnailRenderer")
            ?.objOrNull()
            ?.get("thumbnail")
            ?.objOrNull()
            ?.get("thumbnails")
            ?.arrayOrNull()
            ?.lastOrNull()
            ?.objOrNull()
            ?.get("url")
            ?.primitiveContentOrNull()

    private fun extractArtists(runs: List<JsonObject>): List<String> {
        val linkedArtists =
            runs.mapNotNull { run ->
                val text = run["text"]?.primitiveContentOrNull()?.trim() ?: return@mapNotNull null
                val pageType =
                    run["navigationEndpoint"]
                        ?.objOrNull()
                        ?.get("browseEndpoint")
                        ?.objOrNull()
                        ?.get("browseEndpointContextSupportedConfigs")
                        ?.objOrNull()
                        ?.get("browseEndpointContextMusicConfig")
                        ?.objOrNull()
                        ?.get("pageType")
                        ?.primitiveContentOrNull()
                if (pageType == "MUSIC_PAGE_TYPE_ARTIST") text else null
            }
        if (linkedArtists.isNotEmpty()) return linkedArtists

        val fallback =
            runs
                .firstOrNull { run ->
                    val text = run["text"]?.primitiveContentOrNull()?.trim().orEmpty()
                    text.isNotEmpty() && text != "•" && parseDurationText(text) == null
                }?.get("text")
                ?.primitiveContentOrNull()
                ?.trim()
        return listOfNotNull(fallback)
    }

    private fun extractAlbum(runs: List<JsonObject>): String? =
        runs.firstNotNullOfOrNull { run ->
            val pageType =
                run["navigationEndpoint"]
                    ?.objOrNull()
                    ?.get("browseEndpoint")
                    ?.objOrNull()
                    ?.get("browseEndpointContextSupportedConfigs")
                    ?.objOrNull()
                    ?.get("browseEndpointContextMusicConfig")
                    ?.objOrNull()
                    ?.get("pageType")
                    ?.primitiveContentOrNull()
            if (pageType == "MUSIC_PAGE_TYPE_ALBUM") {
                run["text"]?.primitiveContentOrNull()?.trim()
            } else {
                null
            }
        }

    private fun extractDurationSec(runs: List<JsonObject>): Int? =
        runs
            .lastOrNull()
            ?.get("text")
            ?.primitiveContentOrNull()
            ?.let(::parseDurationText)

    private fun extractDurationFromFixedColumns(item: JsonObject): Int? {
        val fixedColumns = item["fixedColumns"]?.arrayOrNull() ?: return null
        return fixedColumns.firstNotNullOfOrNull { column ->
            val text =
                extractRunsText(
                    column
                        .objOrNull()
                        ?.get("musicResponsiveListItemFixedColumnRenderer")
                        ?.objOrNull()
                        ?.get("text"),
                )
            text?.let(::parseDurationText)
        }
    }
}

private fun extractFlexColumnText(column: JsonElement): String? =
    extractRunsText(
        column
            .objOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")
            ?.objOrNull()
            ?.get("text"),
    )

private fun extractFlexColumnRuns(column: JsonElement): List<JsonObject> =
    column
        .objOrNull()
        ?.get("musicResponsiveListItemFlexColumnRenderer")
        ?.objOrNull()
        ?.get("text")
        ?.objOrNull()
        ?.get("runs")
        ?.arrayOrNull()
        ?.mapNotNull { it.objOrNull() }
        .orEmpty()

private fun parseDurationText(raw: String): Int? {
    val trimmed = raw.trim()
    if (!trimmed.contains(':')) return null
    val parts = trimmed.split(':').mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> null
    }
}

private fun extractCodec(mimeType: String): String {
    val codecsParam =
        mimeType
            .substringAfter("codecs=\"", missingDelimiterValue = "")
            .substringBefore("\"")
            .trim()
    return when {
        codecsParam.contains("opus", ignoreCase = true) -> "opus"
        codecsParam.contains("mp4a", ignoreCase = true) -> "aac"
        mimeType.contains("webm", ignoreCase = true) -> "opus"
        mimeType.contains("mp4", ignoreCase = true) -> "aac"
        else -> codecsParam.ifBlank { "audio" }
    }
}

private fun collectResponsiveListItems(root: JsonElement): List<JsonObject> {
    val result = mutableListOf<JsonObject>()

    fun visit(element: JsonElement) {
        when (element) {
            is JsonObject -> {
                element["musicResponsiveListItemRenderer"]?.objOrNull()?.let(result::add)
                element.values.forEach(::visit)
            }
            is JsonArray -> element.forEach(::visit)
            else -> Unit
        }
    }
    visit(root)
    return result
}

private fun findFirstObject(
    root: JsonElement,
    key: String,
): JsonObject? =
    when (root) {
        is JsonObject ->
            root[key]?.objOrNull()
                ?: root.values.firstNotNullOfOrNull { child -> findFirstObject(child, key) }
        is JsonArray -> root.firstNotNullOfOrNull { child -> findFirstObject(child, key) }
        else -> null
    }

private fun extractRunsText(element: JsonElement?): String? {
    val obj = element?.objOrNull()
    val simple = obj?.get("simpleText")?.primitiveContentOrNull()
    val runs = obj?.get("runs")?.arrayOrNull()
    return simple ?: runs?.mapNotNull { it.objOrNull()?.get("text")?.primitiveContentOrNull() }?.joinToString("")
}

private fun JsonElement.objOrNull(): JsonObject? = this as? JsonObject

private fun JsonElement.arrayOrNull(): JsonArray? = this as? JsonArray

private fun JsonElement.primitiveContentOrNull(): String? = runCatching { jsonPrimitive.contentOrNull }.getOrNull()
