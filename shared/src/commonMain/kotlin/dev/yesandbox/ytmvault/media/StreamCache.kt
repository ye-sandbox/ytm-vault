package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.AudioStream
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

private const val DEFAULT_STREAM_CACHE_TTL_MS = 20 * 60 * 1_000L

/**
 * In-memory TTL cache for resolved [AudioStream] URLs so playback and queued
 * downloads can share a recent `/player` resolution without duplicate API calls.
 */
class StreamCache(
    private val ttlMs: Long = DEFAULT_STREAM_CACHE_TTL_MS,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private data class Entry(
        val stream: AudioStream,
        val expiresAtMs: Long,
    )

    private val mutex = Mutex()
    private val entries = mutableMapOf<String, Entry>()

    suspend fun get(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? =
        mutex.withLock {
            val now = nowProvider()
            val entry = entries[videoId] ?: return@withLock null
            if (now >= entry.expiresAtMs) {
                entries.remove(videoId)
                return@withLock null
            }
            if (!allowAuthenticatedSession && entry.stream.requiresAuthSession) {
                return@withLock null
            }
            entry.stream
        }

    suspend fun put(stream: AudioStream) {
        if (ttlMs <= 0L) return
        mutex.withLock {
            entries[stream.videoId] =
                Entry(
                    stream = stream,
                    expiresAtMs = nowProvider() + ttlMs,
                )
        }
    }

    suspend fun invalidate(videoId: String) {
        mutex.withLock {
            entries.remove(videoId)
        }
    }
}
