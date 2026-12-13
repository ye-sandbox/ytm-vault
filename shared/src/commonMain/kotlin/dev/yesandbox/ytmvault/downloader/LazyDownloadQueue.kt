package dev.yesandbox.ytmvault.downloader

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.autoheal.AutoHealResult
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.media.StreamCache
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Outcome of processing a single job in [LazyDownloadQueue].
 */
sealed interface DownloadAttemptResult {
    data object QueueEmpty : DownloadAttemptResult

    data class Completed(
        val jobId: String,
        val videoId: String,
        val localAudioPath: String,
        val usedAuthenticatedSession: Boolean,
    ) : DownloadAttemptResult

    data class RetryScheduled(
        val jobId: String,
        val videoId: String,
        val attempts: Int,
        val nextRetryAtIso: String,
        val error: String,
    ) : DownloadAttemptResult

    data class PermanentlyFailed(
        val jobId: String,
        val videoId: String,
        val attempts: Int,
        val error: String,
    ) : DownloadAttemptResult
}

/**
 * Summary of draining all currently runnable jobs from [LazyDownloadQueue].
 */
data class DrainQueueResult(
    val completedCount: Int,
    val retryScheduledCount: Int,
    val failedCount: Int,
)

/**
 * Persistent, single-concurrency lazy download queue with 2-6s randomized jitter,
 * bounded exponential backoff + full jitter retries, cookie-decoupled stream fetching,
 * `.opus`/`.m4a` tag & cover embedding, and Auto-Heal fallback.
 */
@Suppress("LongParameterList", "TooManyFunctions")
class LazyDownloadQueue(
    private val repository: VaultRepository,
    private val mediaProvider: YouTubeMediaProvider,
    private val httpClient: HttpClient,
    private val blobStore: VaultBlobStore,
    private val autoHealMatcher: AutoHealMatcher,
    private val tagger: AudioMetadataTagger = AudioMetadataTagger(),
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
    private val delayFn: suspend (Long) -> Unit = { millis -> delay(millis) },
    private val randomLong: (Long, Long) -> Long = { minVal, maxInclusive ->
        if (maxInclusive <= minVal) minVal else Random.nextLong(minVal, maxInclusive + 1)
    },
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
    private val streamMediaCache: StreamMediaCache = NoOpStreamMediaCache,
    private val streamCache: StreamCache? = null,
) {
    private val executionMutex = Mutex()
    private var pendingRateLimitCooldownMs: Long = 0L

    suspend fun enqueue(
        videoId: String,
        priority: Int = 0,
    ) {
        repository.enqueueDownloadJob(
            videoId = videoId,
            jobId = idGenerator(),
            nowIso = isoTimestampFormatter(nowProvider()),
            priority = priority,
        )
    }

    suspend fun pauseJob(jobId: String) {
        repository.pauseDownloadJob(jobId, isoTimestampFormatter(nowProvider()))
    }

    suspend fun resumeJob(jobId: String) {
        repository.resumeDownloadJob(jobId, isoTimestampFormatter(nowProvider()))
    }

    suspend fun pauseAll() {
        repository.pauseAllDownloadJobs(isoTimestampFormatter(nowProvider()))
    }

    suspend fun resumeAll() {
        repository.resumeAllDownloadJobs(isoTimestampFormatter(nowProvider()))
    }

    /**
     * Resets any jobs left in `RUNNING` state (e.g. after process crash) back to `PENDING`,
     * then drains all runnable jobs sequentially with 2-6s jitter between downloads.
     */
    suspend fun drainQueue(): DrainQueueResult {
        repository.resetStuckRunningJobs(isoTimestampFormatter(nowProvider()))
        var completed = 0
        var retried = 0
        var failed = 0
        var processedAny = false

        while (true) {
            val preDelayMs =
                if (pendingRateLimitCooldownMs > 0L) {
                    val cooldown = pendingRateLimitCooldownMs
                    pendingRateLimitCooldownMs = 0L
                    cooldown
                } else if (processedAny) {
                    randomLong(MIN_INTER_DOWNLOAD_JITTER_MS, MAX_INTER_DOWNLOAD_JITTER_MS)
                } else {
                    0L
                }
            when (processNext(preDelayMs = preDelayMs)) {
                DownloadAttemptResult.QueueEmpty -> break
                is DownloadAttemptResult.Completed -> {
                    completed++
                    processedAny = true
                }

                is DownloadAttemptResult.RetryScheduled -> {
                    retried++
                    processedAny = true
                }

                is DownloadAttemptResult.PermanentlyFailed -> {
                    failed++
                    processedAny = true
                }
            }
        }

        return DrainQueueResult(
            completedCount = completed,
            retryScheduledCount = retried,
            failedCount = failed,
        )
    }

    /**
     * Claims and processes at most one runnable job under single-concurrency lock.
     */
    suspend fun processNext(preDelayMs: Long = 0L): DownloadAttemptResult =
        executionMutex.withLock {
            val nowMs = nowProvider()
            val nowIso = isoTimestampFormatter(nowMs)
            val job = repository.claimNextDownloadJob(nowIso) ?: return@withLock DownloadAttemptResult.QueueEmpty
            if (preDelayMs > 0L) {
                delayFn(preDelayMs)
            }
            executeClaimedJob(job)
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun executeClaimedJob(job: DownloadJob): DownloadAttemptResult =
        try {
            val track =
                repository.getTrackByVideoId(job.videoId)
                    ?: throw NonRetryableDownloadException("Track not found for videoId=${job.videoId}")

            if (track.localAudioPath != null && blobStore.exists(track.localAudioPath)) {
                markJobCompletedFromExisting(job, track.videoId, track.localAudioPath)
            } else {
                downloadAndPersistTrack(job, track)
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: HttpDownloadException) {
            if (error.statusCode == HTTP_FORBIDDEN || error.statusCode == HTTP_GONE) {
                streamCache?.invalidate(job.videoId)
            }
            if (error.statusCode == HTTP_TOO_MANY_REQUESTS) {
                pendingRateLimitCooldownMs =
                    (error.retryAfterMs ?: DEFAULT_RATE_LIMIT_COOLDOWN_MS)
                        .coerceIn(MIN_RATE_LIMIT_COOLDOWN_MS, MAX_RATE_LIMIT_COOLDOWN_MS)
            }
            recordDownloadError(job, error, mapOf("httpStatus" to error.statusCode.toString()))
            handleJobFailure(
                job = job,
                errorMessage = error.message,
                retryAfterMs = error.retryAfterMs,
            )
        } catch (error: NonRetryableDownloadException) {
            recordDownloadError(job, error, mapOf("retryable" to "false"))
            markNonRetryableFailure(job, error.message)
        } catch (error: Exception) {
            recordDownloadError(job, error)
            handleJobFailure(
                job = job,
                errorMessage = error.message ?: error::class.simpleName.orEmpty(),
                retryAfterMs = null,
            )
        }

    private fun recordDownloadError(
        job: DownloadJob,
        error: Exception,
        extraMeta: Map<String, String> = emptyMap(),
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = DiagnosticStage.DOWNLOAD,
                sourceUrl = "https://music.youtube.com/watch?v=${job.videoId}",
                errorType = error::class.simpleName,
                message = error.message,
                cause = error,
                meta =
                    buildMap {
                        put("jobId", job.id)
                        put("videoId", job.videoId)
                        put("attempt", (job.attempts + 1).toString())
                        putAll(extraMeta)
                    },
            ),
        )
    }

    private suspend fun markJobCompletedFromExisting(
        job: DownloadJob,
        videoId: String,
        localAudioPath: String,
    ): DownloadAttemptResult.Completed {
        val doneIso = isoTimestampFormatter(nowProvider())
        repository.updateDownloadJobStatus(
            jobId = job.id,
            status = DownloadStatus.DONE,
            attempts = job.attempts,
            lastError = null,
            nextRetryAt = null,
            updatedAtIso = doneIso,
        )
        return DownloadAttemptResult.Completed(
            jobId = job.id,
            videoId = videoId,
            localAudioPath = localAudioPath,
            usedAuthenticatedSession = false,
        )
    }

    private suspend fun downloadAndPersistTrack(
        job: DownloadJob,
        track: Track,
    ): DownloadAttemptResult.Completed {
        val cacheKey = track.replacementVideoId ?: track.videoId
        val cachedMedia = streamMediaCache.readCompleteAudio(cacheKey)
        val effectiveTrack: Track
        val stream: AudioStream
        val audioBytes: ByteArray
        val usedAuthenticatedSession: Boolean

        if (cachedMedia != null) {
            effectiveTrack = track
            stream =
                AudioStream(
                    videoId = cacheKey,
                    streamUrl = "cache://$cacheKey",
                    codec = cachedMedia.codec,
                    bitrateKbps = cachedMedia.bitrateKbps,
                    requiresAuthSession = false,
                )
            audioBytes = cachedMedia.bytes
            usedAuthenticatedSession = false
        } else {
            val resolved = resolveTrackStreamWithAutoHeal(track)
            effectiveTrack = resolved.track
            stream = resolved.stream
            audioBytes = fetchBinary(stream.streamUrl)
            usedAuthenticatedSession = resolved.usedAuthenticatedSession
        }

        val coverResult = fetchCoverBestEffort(effectiveTrack.hdCoverUrl ?: effectiveTrack.thumbnailUrl)
        val extension = mapCodecToExtension(stream.codec)
        val tagMetadata =
            AudioTagMetadata(
                title = effectiveTrack.title,
                artists = effectiveTrack.artists,
                album = effectiveTrack.album,
                year = effectiveTrack.releaseYear,
                genre = effectiveTrack.genre,
                isrc = effectiveTrack.isrc,
                coverBytes = coverResult?.bytes,
                coverMimeType = coverResult?.mimeType ?: DEFAULT_COVER_MIME,
            )
        val taggedAudio = tagger.embedTags(audioBytes = audioBytes, extension = extension, metadata = tagMetadata)
        val localAudioPath =
            persistTrackAssetsAndState(
                job = job,
                track = effectiveTrack,
                stream = stream,
                extension = extension,
                taggedAudio = taggedAudio,
                coverResult = coverResult,
            )
        return DownloadAttemptResult.Completed(
            jobId = job.id,
            videoId = effectiveTrack.videoId,
            localAudioPath = localAudioPath,
            usedAuthenticatedSession = usedAuthenticatedSession,
        )
    }

    @Suppress("LongParameterList")
    private suspend fun persistTrackAssetsAndState(
        job: DownloadJob,
        track: Track,
        stream: AudioStream,
        extension: String,
        taggedAudio: ByteArray,
        coverResult: CoverAsset?,
    ): String {
        val localCoverPath =
            coverResult?.let { cover ->
                blobStore.writeCover(
                    videoId = track.videoId,
                    extension = cover.extension,
                    bytes = cover.bytes,
                )
            }
        val localAudioPath =
            blobStore.writeAudio(
                videoId = track.videoId,
                extension = extension,
                bytes = taggedAudio,
            )
        val sha256 = blobStore.sha256Hex(taggedAudio)
        val completedIso = isoTimestampFormatter(nowProvider())

        repository.updateTrackLocalMedia(
            videoId = track.videoId,
            localAudioPath = localAudioPath,
            localCoverPath = localCoverPath,
            audioCodec = stream.codec,
            bitrateKbps = stream.bitrateKbps,
            fileSha256 = sha256,
            downloadedAtIso = completedIso,
        )
        repository.updateDownloadJobStatus(
            jobId = job.id,
            status = DownloadStatus.DONE,
            attempts = job.attempts,
            lastError = null,
            nextRetryAt = null,
            updatedAtIso = completedIso,
        )
        return localAudioPath
    }

    private suspend fun markNonRetryableFailure(
        job: DownloadJob,
        errorMessage: String,
    ): DownloadAttemptResult.PermanentlyFailed {
        val failIso = isoTimestampFormatter(nowProvider())
        val nextAttempts = job.attempts + 1
        repository.updateDownloadJobStatus(
            jobId = job.id,
            status = DownloadStatus.FAILED,
            attempts = nextAttempts,
            lastError = errorMessage,
            nextRetryAt = null,
            updatedAtIso = failIso,
        )
        return DownloadAttemptResult.PermanentlyFailed(
            jobId = job.id,
            videoId = job.videoId,
            attempts = nextAttempts,
            error = errorMessage,
        )
    }

    private suspend fun resolveTrackStreamWithAutoHeal(initialTrack: Track): ResolvedStream {
        var currentTrack = initialTrack
        if (currentTrack.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT &&
            currentTrack.replacementVideoId == null
        ) {
            val healResult = autoHealMatcher.healTrack(currentTrack.videoId)
            if (healResult is AutoHealResult.Healed) {
                currentTrack = repository.getTrackByVideoId(currentTrack.videoId) ?: currentTrack
            }
        }

        val targetVideoId = currentTrack.replacementVideoId ?: currentTrack.videoId
        val firstPass = resolveCookieDecoupled(targetVideoId)
        if (firstPass != null) {
            return ResolvedStream(
                track = currentTrack,
                stream = firstPass.first,
                usedAuthenticatedSession = firstPass.second,
            )
        }

        if (currentTrack.replacementVideoId == null) {
            val healResult = autoHealMatcher.healTrack(currentTrack.videoId)
            if (healResult is AutoHealResult.Healed) {
                val healedTrack = repository.getTrackByVideoId(currentTrack.videoId) ?: currentTrack
                val secondPass = resolveCookieDecoupled(healResult.replacementVideoId)
                if (secondPass != null) {
                    return ResolvedStream(
                        track = healedTrack,
                        stream = secondPass.first,
                        usedAuthenticatedSession = secondPass.second,
                    )
                }
            }
        }

        error("No playable stream resolved for videoId=${currentTrack.videoId}")
    }

    private suspend fun resolveCookieDecoupled(videoId: String): Pair<AudioStream, Boolean>? {
        val publicStream = mediaProvider.resolveAudioStream(videoId, allowAuthenticatedSession = false)
        if (publicStream != null) {
            return publicStream to false
        }
        val authStream = mediaProvider.resolveAudioStream(videoId, allowAuthenticatedSession = true)
        return authStream?.let { it to true }
    }

    private suspend fun fetchBinary(url: String): ByteArray {
        val response: HttpResponse = httpClient.get(url)
        if (!response.status.isSuccess()) {
            val retryAfterMs = parseRetryAfterMs(response.headers[HttpHeaders.RetryAfter])
            throw HttpDownloadException(
                statusCode = response.status.value,
                retryAfterMs = retryAfterMs,
                message = "Download failed with HTTP ${response.status.value}",
            )
        }
        return response.readRawBytes()
    }

    private suspend fun fetchCoverBestEffort(thumbnailUrl: String?): CoverAsset? =
        if (thumbnailUrl.isNullOrBlank()) {
            null
        } else {
            runCatching {
                val response = httpClient.get(thumbnailUrl)
                if (!response.status.isSuccess()) {
                    null
                } else {
                    val contentType = response.headers[HttpHeaders.ContentType].orEmpty().lowercase()
                    val (ext, mime) =
                        if (contentType.contains("png")) {
                            "png" to "image/png"
                        } else {
                            "jpg" to DEFAULT_COVER_MIME
                        }
                    CoverAsset(
                        bytes = response.readRawBytes(),
                        extension = ext,
                        mimeType = mime,
                    )
                }
            }.getOrNull()
        }

    private suspend fun handleJobFailure(
        job: DownloadJob,
        errorMessage: String,
        retryAfterMs: Long?,
    ): DownloadAttemptResult {
        val nowMs = nowProvider()
        val nowIso = isoTimestampFormatter(nowMs)
        val nextAttempts = job.attempts + 1

        if (nextAttempts >= MAX_ATTEMPTS) {
            repository.updateDownloadJobStatus(
                jobId = job.id,
                status = DownloadStatus.FAILED,
                attempts = nextAttempts,
                lastError = errorMessage,
                nextRetryAt = null,
                updatedAtIso = nowIso,
            )
            return DownloadAttemptResult.PermanentlyFailed(
                jobId = job.id,
                videoId = job.videoId,
                attempts = nextAttempts,
                error = errorMessage,
            )
        }

        val backoffDelayMs = computeBackoffWithFullJitter(nextAttempts, retryAfterMs)
        val nextRetryIso = isoTimestampFormatter(nowMs + backoffDelayMs)
        repository.updateDownloadJobStatus(
            jobId = job.id,
            status = DownloadStatus.FAILED,
            attempts = nextAttempts,
            lastError = errorMessage,
            nextRetryAt = nextRetryIso,
            updatedAtIso = nowIso,
        )
        return DownloadAttemptResult.RetryScheduled(
            jobId = job.id,
            videoId = job.videoId,
            attempts = nextAttempts,
            nextRetryAtIso = nextRetryIso,
            error = errorMessage,
        )
    }

    internal fun computeBackoffWithFullJitter(
        attempt: Int,
        retryAfterMs: Long?,
    ): Long {
        if (retryAfterMs != null && retryAfterMs > 0L) {
            return min(retryAfterMs, MAX_BACKOFF_MS)
        }
        val exponent = (attempt - 1).coerceAtLeast(0)
        val cap = min(BASE_BACKOFF_MS shl exponent, MAX_BACKOFF_MS)
        return randomLong(0L, cap)
    }

    private fun parseRetryAfterMs(headerValue: String?): Long? {
        val seconds = headerValue?.trim()?.toLongOrNull() ?: return null
        return if (seconds >= 0L) seconds * 1_000L else null
    }

    private fun mapCodecToExtension(codec: String): String {
        val normalized = codec.lowercase()
        return when {
            normalized.contains("opus") -> "opus"
            normalized.contains("mp4a") || normalized.contains("aac") || normalized.contains("m4a") -> "m4a"
            else -> "opus"
        }
    }

    private data class ResolvedStream(
        val track: Track,
        val stream: AudioStream,
        val usedAuthenticatedSession: Boolean,
    )

    private data class CoverAsset(
        val bytes: ByteArray,
        val extension: String,
        val mimeType: String,
    )

    private class HttpDownloadException(
        val statusCode: Int,
        val retryAfterMs: Long?,
        override val message: String,
    ) : RuntimeException(message)

    private class NonRetryableDownloadException(
        override val message: String,
    ) : RuntimeException(message)

    companion object {
        const val MAX_ATTEMPTS = 3
        const val MIN_INTER_DOWNLOAD_JITTER_MS = 2_000L
        const val MAX_INTER_DOWNLOAD_JITTER_MS = 6_000L
        const val BASE_BACKOFF_MS = 5_000L
        const val MAX_BACKOFF_MS = 60_000L
        const val DEFAULT_RATE_LIMIT_COOLDOWN_MS = 15_000L
        const val MIN_RATE_LIMIT_COOLDOWN_MS = 5_000L
        const val MAX_RATE_LIMIT_COOLDOWN_MS = 120_000L
        private const val HTTP_FORBIDDEN = 403
        private const val HTTP_GONE = 410
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val DEFAULT_COVER_MIME = "image/jpeg"
    }
}
