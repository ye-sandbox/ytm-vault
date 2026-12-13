package dev.yesandbox.ytmvault.catalog

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Metadata enrichment payload resolved from MusicBrainz WS2 recording queries.
 */
data class MusicBrainzMatch(
    val recordingMbid: String,
    val releaseMbid: String? = null,
    val album: String? = null,
    val releaseYear: Int? = null,
    val genre: String? = null,
    val isrc: String? = null,
)

/**
 * MusicBrainz WS2 metadata enricher resolving MBIDs, album, release year, genre tags, and ISRCs.
 */
class MusicBrainzEnricher(
    private val httpClient: HttpClient,
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val userAgent: String = DEFAULT_USER_AGENT,
) {
    suspend fun enrichByIsrc(isrc: String): MusicBrainzMatch? {
        val normalized = isrc.trim().uppercase()
        if (normalized.isEmpty()) return null
        return queryRecording("isrc:$normalized", preferredIsrc = normalized)
    }

    suspend fun searchRecording(
        title: String,
        artist: String?,
        album: String? = null,
    ): MusicBrainzMatch? {
        val cleanTitle = escapeLucene(title.trim())
        if (cleanTitle.isEmpty()) return null
        val terms =
            buildList {
                add("recording:\"$cleanTitle\"")
                artist?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    add("artist:\"${escapeLucene(it)}\"")
                }
                album?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    add("release:\"${escapeLucene(it)}\"")
                }
            }
        return queryRecording(terms.joinToString(" AND "), preferredIsrc = null)
    }

    private suspend fun queryRecording(
        luceneQuery: String,
        preferredIsrc: String?,
    ): MusicBrainzMatch? {
        val response =
            httpClient.get("$baseUrl/recording") {
                header(HttpHeaders.UserAgent, userAgent)
                parameter("query", luceneQuery)
                parameter("fmt", "json")
                parameter("limit", SEARCH_LIMIT)
            }
        val parsed =
            if (response.status.isSuccess()) {
                runCatching { json.decodeFromString<MusicBrainzSearchResponse>(response.bodyAsText()) }.getOrNull()
            } else {
                null
            }
        val best = parsed?.recordings?.firstOrNull { it.id.isNotBlank() } ?: return null
        val firstRelease = best.releases.firstOrNull()
        val year =
            (best.firstReleaseDate ?: firstRelease?.date)
                ?.take(4)
                ?.toIntOrNull()
                ?.takeIf { it in MIN_YEAR..MAX_YEAR }
        val topGenre =
            best.tags
                .filter { it.name.isNotBlank() }
                .maxByOrNull { it.count }
                ?.name
                ?.trim()
                ?.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
        return MusicBrainzMatch(
            recordingMbid = best.id,
            releaseMbid = firstRelease?.id?.takeIf { it.isNotBlank() },
            album = firstRelease?.title?.takeIf { it.isNotBlank() },
            releaseYear = year,
            genre = topGenre,
            isrc = preferredIsrc ?: best.isrcs.firstOrNull()?.takeIf { it.isNotBlank() },
        )
    }

    private fun escapeLucene(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")

    companion object {
        const val DEFAULT_BASE_URL = "https://musicbrainz.org/ws/2"
        const val DEFAULT_USER_AGENT = "ytm-vault/1.0 (https://github.com/ye-sandbox/ytm-vault)"
        private const val SEARCH_LIMIT = 3
        private const val MIN_YEAR = 1900
        private const val MAX_YEAR = 2100
    }
}

@Serializable
internal data class MusicBrainzSearchResponse(
    val recordings: List<MusicBrainzRecordingDto> = emptyList(),
)

@Serializable
internal data class MusicBrainzRecordingDto(
    val id: String = "",
    val title: String = "",
    @SerialName("first-release-date")
    val firstReleaseDate: String? = null,
    val releases: List<MusicBrainzReleaseDto> = emptyList(),
    val tags: List<MusicBrainzTagDto> = emptyList(),
    val isrcs: List<String> = emptyList(),
)

@Serializable
internal data class MusicBrainzReleaseDto(
    val id: String = "",
    val title: String? = null,
    val date: String? = null,
)

@Serializable
internal data class MusicBrainzTagDto(
    val name: String = "",
    val count: Int = 0,
)
