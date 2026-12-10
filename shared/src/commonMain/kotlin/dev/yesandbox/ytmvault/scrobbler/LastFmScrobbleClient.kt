package dev.yesandbox.ytmvault.scrobbler

import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.PendingScrobble
import dev.yesandbox.ytmvault.domain.ScrobbleOutboxStatus
import dev.yesandbox.ytmvault.repository.ScrobbleOutboxUpdate
import dev.yesandbox.ytmvault.repository.VaultRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Outcome of flushing queued plays from `scrobble_outbox` to Last.fm.
 */
data class ScrobbleFlushResult(
    val sentCount: Int,
    val expiredCount: Int,
    val failedCount: Int,
)

/**
 * Progress snapshot emitted during paginated `user.getRecentTracks` import.
 */
data class LastFmImportProgress(
    val page: Int,
    val totalPages: Int,
    val importedCount: Int,
    val skippedCount: Int,
)

/**
 * Final summary of a paginated Last.fm historical import.
 */
data class LastFmImportResult(
    val pagesFetched: Int,
    val totalImported: Int,
    val totalSkipped: Int,
)

/**
 * Exception raised when the Last.fm API returns an HTTP or protocol error.
 */
class LastFmApiException(
    val errorCode: Int?,
    override val message: String,
) : Exception(message)

/**
 * Ktor-based Last.fm API 2.0 client supporting Web/Desktop auth, `track.updateNowPlaying`,
 * batched `track.scrobble` outbox flushing (`<= 50/batch`, 14-day window), and paginated
 * idempotent `user.getRecentTracks` (`<= 200/page`) historical import.
 */
@Suppress("TooManyFunctions")
class LastFmScrobbleClient(
    private val httpClient: HttpClient,
    private val sessionVault: LastFmSessionVault,
    private val repository: VaultRepository,
    private val json: Json,
    private val baseUrl: String = DEFAULT_API_BASE_URL,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /**
     * Requests a temporary Last.fm auth token via `auth.getToken`.
     */
    suspend fun fetchAuthToken(
        apiKey: String,
        apiSecret: String,
    ): String {
        val params =
            linkedMapOf(
                "method" to "auth.getToken",
                "api_key" to apiKey,
                "format" to "json",
            )
        val root = getSignedJson(params, apiSecret)
        return root["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw LastFmApiException(null, "Missing token in auth.getToken response")
    }

    /**
     * Builds the browser approval URL for a fetched Last.fm auth [token].
     */
    fun buildAuthApprovalUrl(
        apiKey: String,
        token: String,
    ): String = "https://www.last.fm/api/auth/?api_key=$apiKey&token=$token"

    /**
     * Exchanges an approved [token] for a permanent `session_key` via `auth.getSession`
     * and persists it in the OS Keystore/Keychain via [LastFmSessionVault].
     */
    suspend fun createSession(
        apiKey: String,
        apiSecret: String,
        token: String,
    ): LastFmSession {
        val params =
            linkedMapOf(
                "method" to "auth.getSession",
                "api_key" to apiKey,
                "token" to token,
                "format" to "json",
            )
        val root = getSignedJson(params, apiSecret)
        val sessionObj =
            root["session"]?.jsonObject
                ?: throw LastFmApiException(null, "Missing session object in auth.getSession response")
        val username =
            sessionObj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val sessionKey =
            sessionObj["key"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (username.isBlank() || sessionKey.isBlank()) {
            throw LastFmApiException(null, "Incomplete session credentials in auth.getSession response")
        }
        val session =
            LastFmSession(
                username = username,
                sessionKey = sessionKey,
                apiKey = apiKey,
                apiSecret = apiSecret,
                updatedAtIso = Instant.fromEpochMilliseconds(nowProvider()).toString(),
            )
        sessionVault.saveSession(session)
        return session
    }

    /**
     * Sends `track.updateNowPlaying` for live online playback. Returns failure if not connected
     * or if the Last.fm API call fails.
     */
    suspend fun updateNowPlaying(
        trackTitle: String,
        artistName: String,
        albumTitle: String? = null,
        durationSec: Int? = null,
    ): Result<Unit> =
        runCatching {
            val session =
                sessionVault.loadSession()
                    ?: error("Last.fm session is not connected")
            val params =
                linkedMapOf(
                    "method" to "track.updateNowPlaying",
                    "artist" to artistName,
                    "track" to trackTitle,
                    "api_key" to session.apiKey,
                    "sk" to session.sessionKey,
                    "format" to "json",
                )
            if (!albumTitle.isNullOrBlank()) {
                params["album"] = albumTitle
            }
            if (durationSec != null && durationSec > 0) {
                params["duration"] = durationSec.toString()
            }
            postSignedForm(params, session.apiSecret)
        }

    /**
     * Flushes pending and retryable items from `scrobble_outbox` in batches of up to 50 tracks,
     * expiring entries older than Last.fm's 14-day scrobble window.
     */
    suspend fun flushOutbox(nowEpochSeconds: Long = nowProvider() / MILLIS_PER_SECOND): ScrobbleFlushResult {
        val session = sessionVault.loadSession() ?: return ScrobbleFlushResult(0, 0, 0)
        val nowIso = Instant.fromEpochSeconds(nowEpochSeconds).toString()

        var sentTotal = 0
        var expiredTotal = 0
        var failedTotal = 0
        var keepFlushing = true

        while (keepFlushing) {
            val pending = repository.getPendingScrobbles(nowIso = nowIso, limit = MAX_SCROBBLE_BATCH_SIZE)
            if (pending.isEmpty()) {
                keepFlushing = false
            } else {
                val batchOutcome = flushSingleBatch(session, pending, nowEpochSeconds, nowIso)
                sentTotal += batchOutcome.result.sentCount
                expiredTotal += batchOutcome.result.expiredCount
                failedTotal += batchOutcome.result.failedCount
                keepFlushing = batchOutcome.shouldContinue
            }
        }

        return ScrobbleFlushResult(
            sentCount = sentTotal,
            expiredCount = expiredTotal,
            failedCount = failedTotal,
        )
    }

    private suspend fun flushSingleBatch(
        session: LastFmSession,
        pending: List<PendingScrobble>,
        nowEpochSeconds: Long,
        nowIso: String,
    ): BatchFlushStep {
        val (expired, valid) =
            pending.partition { item ->
                val playedEpoch = parseIsoEpochSeconds(item.playedAtIso)
                playedEpoch == null || (nowEpochSeconds - playedEpoch) > SCROBBLE_WINDOW_SECONDS
            }

        for (item in expired) {
            repository.updateScrobbleOutboxStatus(
                ScrobbleOutboxUpdate(
                    outboxId = item.outboxId,
                    status = ScrobbleOutboxStatus.EXPIRED,
                    attempts = item.attempts,
                    lastError = "Exceeded 14-day Last.fm scrobble window",
                    updatedAtIso = nowIso,
                ),
            )
        }

        if (valid.isEmpty()) {
            return BatchFlushStep(ScrobbleFlushResult(0, expired.size, 0), shouldContinue = true)
        }

        val batchResult = runCatching { submitScrobbleBatch(session, valid) }
        return if (batchResult.isSuccess) {
            for (item in valid) {
                repository.updateScrobbleOutboxStatus(
                    ScrobbleOutboxUpdate(
                        outboxId = item.outboxId,
                        status = ScrobbleOutboxStatus.SENT,
                        attempts = item.attempts + 1,
                        sentAtIso = nowIso,
                        updatedAtIso = nowIso,
                    ),
                )
            }
            BatchFlushStep(ScrobbleFlushResult(valid.size, expired.size, 0), shouldContinue = true)
        } else {
            val errorMessage = batchResult.exceptionOrNull()?.message ?: "Scrobble request failed"
            for (item in valid) {
                val nextAttempts = item.attempts + 1
                val retryEpoch = nowEpochSeconds + computeBackoffSeconds(nextAttempts)
                val retryIso = Instant.fromEpochSeconds(retryEpoch).toString()
                repository.updateScrobbleOutboxStatus(
                    ScrobbleOutboxUpdate(
                        outboxId = item.outboxId,
                        status = ScrobbleOutboxStatus.FAILED,
                        attempts = nextAttempts,
                        lastError = errorMessage,
                        nextRetryAtIso = retryIso,
                        updatedAtIso = nowIso,
                    ),
                )
            }
            BatchFlushStep(ScrobbleFlushResult(0, expired.size, valid.size), shouldContinue = false)
        }
    }

    private data class BatchFlushStep(
        val result: ScrobbleFlushResult,
        val shouldContinue: Boolean,
    )

    /**
     * Imports historical scrobbles from `user.getRecentTracks` (`<= 200/page`) into `listening_events`
     * with `source = LASTFM_IMPORT`, deduplicated idempotently by `(played_at, artist_name, track_title)`.
     */
    @Suppress("LongParameterList")
    suspend fun importRecentTracks(
        username: String? = null,
        apiKey: String? = null,
        fromEpochSeconds: Long? = null,
        toEpochSeconds: Long? = null,
        maxPages: Int = Int.MAX_VALUE,
        onProgress: ((LastFmImportProgress) -> Unit)? = null,
    ): LastFmImportResult {
        val (resolvedUser, resolvedApiKey) = resolveImportCredentials(username, apiKey)

        var currentPage = 1
        var totalPages = 1
        var pagesFetched = 0
        var totalImported = 0
        var totalSkipped = 0
        val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()

        while (currentPage <= totalPages && pagesFetched < maxPages) {
            val response =
                fetchRecentTracksPage(
                    username = resolvedUser,
                    apiKey = resolvedApiKey,
                    page = currentPage,
                    fromEpochSeconds = fromEpochSeconds,
                    toEpochSeconds = toEpochSeconds,
                )
            val recentTracks =
                response["recenttracks"]?.jsonObject
                    ?: throw LastFmApiException(null, "Missing recenttracks object in Last.fm response")

            val attr = recentTracks["@attr"]?.jsonObject
            totalPages = attr
                ?.get("totalPages")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.toIntOrNull()
                ?.coerceAtLeast(1) ?: 1

            val parsedEvents = parseRecentTrackEvents(recentTracks["track"])
            val inserted = repository.importListeningEventsBatch(parsedEvents, createdAtIso = nowIso)
            val skipped = (parsedEvents.size - inserted).coerceAtLeast(0)

            pagesFetched++
            totalImported += inserted
            totalSkipped += skipped

            onProgress?.invoke(
                LastFmImportProgress(
                    page = currentPage,
                    totalPages = totalPages,
                    importedCount = totalImported,
                    skippedCount = totalSkipped,
                ),
            )
            currentPage++
        }

        return LastFmImportResult(
            pagesFetched = pagesFetched,
            totalImported = totalImported,
            totalSkipped = totalSkipped,
        )
    }

    private suspend fun submitScrobbleBatch(
        session: LastFmSession,
        items: List<PendingScrobble>,
    ) {
        val params =
            linkedMapOf(
                "method" to "track.scrobble",
                "api_key" to session.apiKey,
                "sk" to session.sessionKey,
                "format" to "json",
            )
        items.forEachIndexed { index, item ->
            val playedEpoch =
                parseIsoEpochSeconds(item.playedAtIso)
                    ?: error("Invalid played_at timestamp: ${item.playedAtIso}")
            params["artist[$index]"] = item.artistName
            params["track[$index]"] = item.trackTitle
            params["timestamp[$index]"] = playedEpoch.toString()
            item.albumTitle?.takeIf { it.isNotBlank() }?.let { params["album[$index]"] = it }
            item.durationSec?.takeIf { it > 0 }?.let { params["duration[$index]"] = it.toString() }
            item.mbid?.takeIf { it.isNotBlank() }?.let { params["mbid[$index]"] = it }
        }
        postSignedForm(params, session.apiSecret)
    }

    private suspend fun fetchRecentTracksPage(
        username: String,
        apiKey: String,
        page: Int,
        fromEpochSeconds: Long?,
        toEpochSeconds: Long?,
    ): JsonObject {
        val response =
            httpClient.get(baseUrl) {
                parameter("method", "user.getRecentTracks")
                parameter("user", username)
                parameter("api_key", apiKey)
                parameter("limit", MAX_RECENT_TRACKS_PAGE_SIZE)
                parameter("page", page)
                parameter("format", "json")
                if (fromEpochSeconds != null) {
                    parameter("from", fromEpochSeconds)
                }
                if (toEpochSeconds != null) {
                    parameter("to", toEpochSeconds)
                }
            }
        return parseLastFmJson(response.status.value, response.status.isSuccess(), response.bodyAsText())
    }

    private suspend fun resolveImportCredentials(
        username: String?,
        apiKey: String?,
    ): Pair<String, String> {
        val session = sessionVault.loadSession()
        val resolvedUser = username?.takeIf { it.isNotBlank() } ?: session?.username
        val resolvedApiKey = apiKey?.takeIf { it.isNotBlank() } ?: session?.apiKey
        if (resolvedUser.isNullOrBlank() || resolvedApiKey.isNullOrBlank()) {
            throw LastFmApiException(null, "Username and API key are required for Last.fm history import")
        }
        return resolvedUser to resolvedApiKey
    }

    private fun parseRecentTrackEvents(trackElement: kotlinx.serialization.json.JsonElement?): List<ListeningEvent> {
        val trackArray =
            when (trackElement) {
                is JsonArray -> trackElement
                is JsonObject -> JsonArray(listOf(trackElement))
                else -> return emptyList()
            }
        return trackArray.mapNotNull(::parseRecentTrackElement)
    }

    private fun parseRecentTrackElement(element: kotlinx.serialization.json.JsonElement): ListeningEvent? {
        val obj = element as? JsonObject
        val isNowPlaying = obj?.get("@attr")?.jsonObject?.stringProp("nowplaying") == "true"
        val uts =
            if (isNowPlaying) {
                null
            } else {
                obj
                    ?.get("date")
                    ?.jsonObject
                    ?.stringProp("uts")
                    ?.toLongOrNull()
            }
        val trackTitle = obj?.stringProp("name")?.trim().orEmpty()
        val artistName = obj?.nestedText("artist").orEmpty()

        return if (uts == null || trackTitle.isBlank() || artistName.isBlank()) {
            null
        } else {
            val playedAtIso = Instant.fromEpochSeconds(uts).toString()
            val dedupHash = LastFmSignature.md5Hex("$playedAtIso|$artistName|$trackTitle").take(EVENT_HASH_LEN)
            ListeningEvent(
                id = "lfm_${uts}_$dedupHash",
                videoId = null,
                trackTitle = trackTitle,
                artistName = artistName,
                albumTitle = obj?.nestedText("album")?.takeIf { it.isNotBlank() },
                durationSec = null,
                durationListenedSec = 0,
                mbid = obj?.stringProp("mbid")?.trim()?.takeIf { it.isNotBlank() },
                source = ListeningEventSource.LASTFM_IMPORT,
                playedAt = playedAtIso,
            )
        }
    }

    private fun JsonObject.stringProp(key: String): String? = get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject.nestedText(key: String): String? = get(key)?.jsonObject?.stringProp("#text")?.trim()

    private suspend fun getSignedJson(
        params: Map<String, String>,
        apiSecret: String,
    ): JsonObject {
        val signature = LastFmSignature.signParams(params, apiSecret)
        val response =
            httpClient.get(baseUrl) {
                params.forEach { (key, value) -> parameter(key, value) }
                parameter("api_sig", signature)
            }
        return parseLastFmJson(response.status.value, response.status.isSuccess(), response.bodyAsText())
    }

    private suspend fun postSignedForm(
        params: Map<String, String>,
        apiSecret: String,
    ): JsonObject {
        val signature = LastFmSignature.signParams(params, apiSecret)
        val formParameters =
            Parameters.build {
                params.forEach { (key, value) -> append(key, value) }
                append("api_sig", signature)
            }
        val response =
            httpClient.post(baseUrl) {
                setBody(FormDataContent(formParameters))
            }
        return parseLastFmJson(response.status.value, response.status.isSuccess(), response.bodyAsText())
    }

    private fun parseLastFmJson(
        statusCode: Int,
        isSuccess: Boolean,
        body: String,
    ): JsonObject {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        val errorCode = root?.get("error")?.jsonPrimitive?.intOrNull
        val failure: LastFmApiException? =
            when {
                root == null -> LastFmApiException(null, "Invalid JSON from Last.fm (HTTP $statusCode)")
                errorCode != null -> {
                    val message = root["message"]?.jsonPrimitive?.contentOrNull ?: "Last.fm API error $errorCode"
                    LastFmApiException(errorCode, message)
                }
                !isSuccess -> LastFmApiException(null, "Last.fm HTTP error $statusCode")
                else -> null
            }
        if (failure != null) throw failure
        return checkNotNull(root)
    }

    private fun parseIsoEpochSeconds(iso: String): Long? = runCatching { Instant.parse(iso).epochSeconds }.getOrNull()

    private fun computeBackoffSeconds(attempts: Int): Long {
        val shift = (attempts - 1).coerceIn(0, MAX_BACKOFF_SHIFT)
        return (BASE_BACKOFF_SECONDS * (1L shl shift)).coerceAtMost(MAX_BACKOFF_SECONDS)
    }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://ws.audioscrobbler.com/2.0/"
        const val MAX_SCROBBLE_BATCH_SIZE = 50
        const val MAX_RECENT_TRACKS_PAGE_SIZE = 200
        const val SCROBBLE_WINDOW_DAYS = 14L
        const val SCROBBLE_WINDOW_SECONDS = SCROBBLE_WINDOW_DAYS * 86_400L
        private const val MILLIS_PER_SECOND = 1_000L
        private const val BASE_BACKOFF_SECONDS = 30L
        private const val MAX_BACKOFF_SECONDS = 3_600L
        private const val MAX_BACKOFF_SHIFT = 7
        private const val EVENT_HASH_LEN = 12
    }
}
