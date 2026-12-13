package dev.yesandbox.ytmvault.lyrics

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs

private const val DEFAULT_LRCLIB_BASE_URL = "https://lrclib.net"
private const val USER_AGENT = "ytm-vault/1.0 (https://github.com/ye-sandbox/ytm-vault)"

@Serializable
internal data class LrclibTrackDto(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

/**
 * LRCLIB (`https://lrclib.net`) client implementing [LyricsProvider].
 */
class LrclibClient(
    private val httpClient: HttpClient,
    private val json: Json,
    private val baseUrl: String = DEFAULT_LRCLIB_BASE_URL,
) : LyricsProvider {
    override suspend fun fetchLyrics(query: LyricsLookupQuery): LyricsProviderResult? {
        val title = query.trackTitle.trim()
        val artist = query.artistName.trim()
        if (title.isEmpty() || artist.isEmpty()) return null

        val exact = fetchExact(query.copy(trackTitle = title, artistName = artist))?.toProviderResult()
        return exact ?: selectBestCandidate(
            candidates = searchCandidates(title = title, artist = artist),
            targetDurationSec = query.durationSec,
        )?.toProviderResult()
    }

    private suspend fun fetchExact(query: LyricsLookupQuery): LrclibTrackDto? {
        val response =
            httpClient.get("$baseUrl/api/get") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                parameter("track_name", query.trackTitle)
                parameter("artist_name", query.artistName)
                if (!query.albumName.isNullOrBlank()) {
                    parameter("album_name", query.albumName.trim())
                }
                val duration = query.durationSec
                if (duration != null && duration > 0) {
                    parameter("duration", duration)
                }
            }
        if (response.status == HttpStatusCode.NotFound) {
            return null
        }
        if (!response.status.isSuccess()) {
            error("LRCLIB /api/get failed with HTTP ${response.status.value}")
        }
        val body = response.bodyAsText()
        return json.decodeFromString<LrclibTrackDto>(body)
    }

    private suspend fun searchCandidates(
        title: String,
        artist: String,
    ): List<LrclibTrackDto> {
        val response =
            httpClient.get("$baseUrl/api/search") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                parameter("track_name", title)
                parameter("artist_name", artist)
            }
        if (response.status == HttpStatusCode.NotFound) {
            return emptyList()
        }
        if (!response.status.isSuccess()) {
            error("LRCLIB /api/search failed with HTTP ${response.status.value}")
        }
        val body = response.bodyAsText()
        return json.decodeFromString<List<LrclibTrackDto>>(body)
    }

    private fun selectBestCandidate(
        candidates: List<LrclibTrackDto>,
        targetDurationSec: Int?,
    ): LrclibTrackDto? {
        val nonEmpty =
            candidates.filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
        val pool = nonEmpty.filter { !it.syncedLyrics.isNullOrBlank() }.ifEmpty { nonEmpty }
        return when {
            pool.isEmpty() -> null
            targetDurationSec == null || targetDurationSec <= 0 -> pool.first()
            else ->
                pool.minByOrNull { candidate ->
                    val candidateDuration = candidate.duration?.toInt()
                    if (candidateDuration != null && candidateDuration > 0) {
                        abs(candidateDuration - targetDurationSec)
                    } else {
                        Int.MAX_VALUE
                    }
                }
        }
    }

    private fun LrclibTrackDto.toProviderResult(): LyricsProviderResult? {
        val synced = syncedLyrics?.takeIf { it.isNotBlank() }
        val plain = plainLyrics?.takeIf { it.isNotBlank() }
        if (synced == null && plain == null) return null
        return LyricsProviderResult(
            syncedLrc = synced,
            plainLyrics = plain,
            source = "LRCLIB",
            language = null,
        )
    }
}
