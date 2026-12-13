package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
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
 * Outcome of importing recent listens from ListenBrainz (`GET /1/user/{username}/listens`).
 */
sealed interface ListenBrainzImportResult {
    data class Imported(
        val fetchedCount: Int,
        val importedCount: Int,
        val skippedCount: Int,
    ) : ListenBrainzImportResult

    data object InvalidUsername : ListenBrainzImportResult

    data class HttpError(
        val statusCode: Int,
        val message: String,
    ) : ListenBrainzImportResult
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

    /**
     * Imports recent listens from `GET /1/user/{username}/listens` into `listening_events`
     * with `source = LISTENBRAINZ_IMPORT`, deduplicating against existing events by
     * `(artist, track, timestamp window)`.
     */
    @Suppress("LongParameterList", "CyclomaticComplexMethod", "ReturnCount", "LongMethod")
    suspend fun importRecentListens(
        username: String,
        repository: VaultRepository,
        count: Int = DEFAULT_IMPORT_COUNT,
        minTs: Long? = null,
        maxTs: Long? = null,
        dedupWindowSec: Long = DEFAULT_DEDUP_WINDOW_SEC,
        nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    ): ListenBrainzImportResult {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty()) return ListenBrainzImportResult.InvalidUsername
        val token = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }
        val response =
            httpClient.get("$baseUrl/1/user/${cleanUser.encodeURLPathPart()}/listens") {
                parameter("count", count.coerceIn(1, MAX_IMPORT_COUNT))
                if (minTs != null) parameter("min_ts", minTs)
                if (maxTs != null) parameter("max_ts", maxTs)
                if (token != null) {
                    header(HttpHeaders.Authorization, "Token $token")
                }
            }
        if (!response.status.isSuccess()) {
            return ListenBrainzImportResult.HttpError(
                statusCode = response.status.value,
                message = response.bodyAsText().take(MAX_ERROR_LENGTH),
            )
        }
        val envelope = json.decodeFromString<ListenBrainzListensEnvelope>(response.bodyAsText())
        val rawItems = envelope.payload.listens
        if (rawItems.isEmpty()) {
            return ListenBrainzImportResult.Imported(fetchedCount = 0, importedCount = 0, skippedCount = 0)
        }

        val nowMs = nowProvider()
        val nowIso = Instant.fromEpochMilliseconds(nowMs).toString()
        val parsed =
            rawItems.mapNotNull { item ->
                val ts = item.listenedAt ?: return@mapNotNull null
                val artist = item.trackMetadata.artistName.trim()
                val title = item.trackMetadata.trackName.trim()
                if (artist.isEmpty() || title.isEmpty()) return@mapNotNull null
                val durationSec =
                    item.trackMetadata.additionalInfo
                        ?.durationMs
                        ?.takeIf { it > 0 }
                        ?.div(MS_PER_SECOND)
                val playedAtIso = Instant.fromEpochSeconds(ts).toString()
                val mbid =
                    item.trackMetadata.additionalInfo
                        ?.recordingMbid
                        ?.takeIf { it.isNotBlank() }
                ts to
                    ListeningEvent(
                        id = VaultIds.newUuidV7(nowMs),
                        videoId = null,
                        trackTitle = title,
                        artistName = artist,
                        albumTitle = item.trackMetadata.releaseName?.takeIf { it.isNotBlank() },
                        durationSec = durationSec,
                        durationListenedSec = durationSec ?: DEFAULT_LISTEN_DURATION_SEC,
                        mbid = mbid,
                        source = ListeningEventSource.LISTENBRAINZ_IMPORT,
                        playedAt = playedAtIso,
                    )
            }
        if (parsed.isEmpty()) {
            return ListenBrainzImportResult.Imported(
                fetchedCount = rawItems.size,
                importedCount = 0,
                skippedCount = rawItems.size,
            )
        }

        val minEpoch = parsed.minOf { it.first }
        val maxEpoch = parsed.maxOf { it.first }
        val windowFromIso = Instant.fromEpochSeconds(minEpoch).minus(dedupWindowSec.seconds).toString()
        val windowToIso = Instant.fromEpochSeconds(maxEpoch).plus(dedupWindowSec.seconds).toString()
        val existingByKey =
            repository
                .getListeningEventsBetween(fromIso = windowFromIso, toIso = windowToIso)
                .mapNotNull { ev ->
                    val epoch =
                        runCatching { Instant.parse(ev.playedAt).epochSeconds }.getOrNull()
                            ?: return@mapNotNull null
                    (ev.artistName.trim().lowercase() to ev.trackTitle.trim().lowercase()) to epoch
                }.groupBy(keySelector = { it.first }, valueTransform = { it.second })
                .mapValues { it.value.toMutableList() }
                .toMutableMap()

        val toInsert = mutableListOf<ListeningEvent>()
        for ((epoch, event) in parsed) {
            val key = event.artistName.lowercase() to event.trackTitle.lowercase()
            val epochs = existingByKey.getOrPut(key) { mutableListOf() }
            val isDuplicate = epochs.any { existingEpoch -> abs(existingEpoch - epoch) <= dedupWindowSec }
            if (!isDuplicate) {
                epochs += epoch
                toInsert += event
            }
        }

        val inserted = repository.importListeningEventsBatch(toInsert, createdAtIso = nowIso)
        val skipped = (rawItems.size - inserted).coerceAtLeast(0)
        return ListenBrainzImportResult.Imported(
            fetchedCount = rawItems.size,
            importedCount = inserted,
            skippedCount = skipped,
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.listenbrainz.org"
        private const val MS_PER_SECOND = 1000
        private const val MAX_ERROR_LENGTH = 200
        private const val DEFAULT_IMPORT_COUNT = 100
        private const val MAX_IMPORT_COUNT = 200
        private const val DEFAULT_DEDUP_WINDOW_SEC = 120L
        private const val DEFAULT_LISTEN_DURATION_SEC = 180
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

@Serializable
internal data class ListenBrainzListensEnvelope(
    val payload: ListenBrainzListensPayload = ListenBrainzListensPayload(),
)

@Serializable
internal data class ListenBrainzListensPayload(
    val listens: List<ListenBrainzPayloadItem> = emptyList(),
)
