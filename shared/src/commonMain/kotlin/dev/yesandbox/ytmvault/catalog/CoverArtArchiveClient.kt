package dev.yesandbox.ytmvault.catalog

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Cover Art Archive client resolving high-resolution front cover URLs from a MusicBrainz release MBID.
 */
class CoverArtArchiveClient(
    private val httpClient: HttpClient,
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val userAgent: String = MusicBrainzEnricher.DEFAULT_USER_AGENT,
) {
    suspend fun fetchFrontCoverUrl(releaseMbid: String): String? {
        val trimmed = releaseMbid.trim()
        val response =
            if (trimmed.isEmpty()) {
                null
            } else {
                httpClient.get("$baseUrl/release/$trimmed") {
                    header(HttpHeaders.UserAgent, userAgent)
                }
            }
        val dto =
            if (response != null && response.status.isSuccess()) {
                runCatching { json.decodeFromString<CoverArtArchiveResponse>(response.bodyAsText()) }.getOrNull()
            } else {
                null
            }
        val front = dto?.images?.firstOrNull { it.front } ?: dto?.images?.firstOrNull()
        return front?.thumbnails?.size1200
            ?: front?.thumbnails?.large
            ?: front?.thumbnails?.size500
            ?: front?.image?.takeIf { it.isNotBlank() }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://coverartarchive.org"
    }
}

@Serializable
internal data class CoverArtArchiveResponse(
    val images: List<CoverArtImageDto> = emptyList(),
)

@Serializable
internal data class CoverArtImageDto(
    val front: Boolean = false,
    val image: String? = null,
    val thumbnails: CoverArtThumbnailsDto? = null,
)

@Serializable
internal data class CoverArtThumbnailsDto(
    @SerialName("1200")
    val size1200: String? = null,
    @SerialName("500")
    val size500: String? = null,
    val large: String? = null,
)
