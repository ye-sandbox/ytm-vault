package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.domain.ListeningEvent
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * Outcome of submitting listens to ListenBrainz.
 */
sealed interface ListenBrainzResult {
    data class Submitted(
        val count: Int,
    ) : ListenBrainzResult

    data object MissingToken : ListenBrainzResult

    data class HttpError(
        val statusCode: Int,
        val message: String,
    ) : ListenBrainzResult
}

/**
 * Optional ListenBrainz v1 scrobble client (`POST /1/submit-listens`) supporting
 * `playing_now` and batched `import`/`single` submissions with user token auth.
 */
class ListenBrainzScrobbleClient(
    private val httpClient: HttpClient,
    private val json: Json,
    private val tokenProvider: suspend () -> String? = { null },
    private val baseUrl: String = DEFAULT_BASE_URL,
) {
    @Suppress("LongParameterList")
    suspend fun submitNowPlaying(
        trackTitle: String,
        artistName: String,
        albumTitle: String? = null,
        durationSec: Int? = null,
        mbid: String? = null,
        isrc: String? = null,
    ): ListenBrainzResult {
        val token =
            tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }
                ?: return ListenBrainzResult.MissingToken
        val payload =
            ListenBrainzSubmitRequest(
                listenType = "playing_now",
                payload =
                    listOf(
                        ListenBrainzPayloadItem(
                            listenedAt = null,
                            trackMetadata =
                                ListenBrainzTrackMetadata(
                                    artistName = artistName,
                                    trackName = trackTitle,
                                    releaseName = albumTitle,
                                    additionalInfo =
                                        buildAdditionalInfo(
                                            durationSec = durationSec,
                                            mbid = mbid,
                                            isrc = isrc,
                                        ),
                                ),
                        ),
                    ),
            )
        return postSubmitListens(token = token, request = payload, count = 1)
    }

    suspend fun submitListens(events: List<ListeningEvent>): ListenBrainzResult {
        val token = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }
        val items =
            if (events.isEmpty() || token == null) {
                emptyList()
            } else {
                events.mapNotNull { event ->
                    runCatching { Instant.parse(event.playedAt).epochSeconds }
                        .getOrNull()
                        ?.let { epochSec ->
                            ListenBrainzPayloadItem(
                                listenedAt = epochSec,
                                trackMetadata =
                                    ListenBrainzTrackMetadata(
                                        artistName = event.artistName,
                                        trackName = event.trackTitle,
                                        releaseName = event.albumTitle,
                                        additionalInfo =
                                            buildAdditionalInfo(
                                                durationSec = event.durationSec,
                                                mbid = event.mbid,
                                                isrc = null,
                                            ),
                                    ),
                            )
                        }
                }
            }
        return when {
            events.isEmpty() -> ListenBrainzResult.Submitted(0)
            token == null -> ListenBrainzResult.MissingToken
            items.isEmpty() -> ListenBrainzResult.Submitted(0)
            else -> {
                val listenType = if (events.size == 1) "single" else "import"
                val payload = ListenBrainzSubmitRequest(listenType = listenType, payload = items)
                postSubmitListens(token = token, request = payload, count = items.size)
            }
        }
    }

    private suspend fun postSubmitListens(
        token: String,
        request: ListenBrainzSubmitRequest,
        count: Int,
    ): ListenBrainzResult {
        val response =
            httpClient.post("$baseUrl/1/submit-listens") {
                header(HttpHeaders.Authorization, "Token $token")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(request))
            }
        return if (response.status.isSuccess()) {
            ListenBrainzResult.Submitted(count)
        } else {
            ListenBrainzResult.HttpError(
                statusCode = response.status.value,
                message = response.bodyAsText().take(MAX_ERROR_LENGTH),
            )
        }
    }

    private fun buildAdditionalInfo(
        durationSec: Int?,
        mbid: String?,
        isrc: String?,
    ): ListenBrainzAdditionalInfo? {
        val hasAny = durationSec != null || !mbid.isNullOrBlank() || !isrc.isNullOrBlank()
        return if (!hasAny) {
            null
        } else {
            ListenBrainzAdditionalInfo(
                durationMs = durationSec?.takeIf { it > 0 }?.times(MS_PER_SECOND),
                recordingMbid = mbid?.takeIf { it.isNotBlank() },
                isrc = isrc?.takeIf { it.isNotBlank() },
                mediaPlayer = "ytm-vault",
            )
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.listenbrainz.org"
        private const val MS_PER_SECOND = 1000
        private const val MAX_ERROR_LENGTH = 200
    }
}

@Serializable
internal data class ListenBrainzSubmitRequest(
    @SerialName("listen_type")
    val listenType: String,
    val payload: List<ListenBrainzPayloadItem>,
)

@Serializable
internal data class ListenBrainzPayloadItem(
    @SerialName("listened_at")
    val listenedAt: Long? = null,
    @SerialName("track_metadata")
    val trackMetadata: ListenBrainzTrackMetadata,
)

@Serializable
internal data class ListenBrainzTrackMetadata(
    @SerialName("artist_name")
    val artistName: String,
    @SerialName("track_name")
    val trackName: String,
    @SerialName("release_name")
    val releaseName: String? = null,
    @SerialName("additional_info")
    val additionalInfo: ListenBrainzAdditionalInfo? = null,
)

@Serializable
internal data class ListenBrainzAdditionalInfo(
    @SerialName("duration_ms")
    val durationMs: Int? = null,
    @SerialName("recording_mbid")
    val recordingMbid: String? = null,
    val isrc: String? = null,
    @SerialName("media_player")
    val mediaPlayer: String? = null,
)
