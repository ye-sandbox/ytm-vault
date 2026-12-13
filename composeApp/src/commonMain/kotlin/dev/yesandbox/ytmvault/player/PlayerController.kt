package dev.yesandbox.ytmvault.player

import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.util.VaultIds
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Instant

private const val FOUR_MINUTES_MS = 240_000L
private const val MIN_LISTEN_EVENT_MS = 15_000L
private const val MILLIS_PER_SECOND = 1_000L

/**
 * UI-ready playback state exposed to Mini-Player, Full Player, and track lists.
 */
@Immutable
data class PlayerUiState(
    val queue: ImmutableList<PlayerQueueItem> = persistentListOf(),
    val currentIndex: Int = -1,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val errorMessage: String? = null,
    val isBackendAvailable: Boolean = true,
) {
    val currentItem: PlayerQueueItem?
        get() = queue.getOrNull(currentIndex)

    val hasPrevious: Boolean
        get() = queue.isNotEmpty() && (currentIndex > 0 || repeatMode == RepeatMode.ALL)

    val hasNext: Boolean
        get() = queue.isNotEmpty() && (currentIndex < queue.lastIndex || repeatMode == RepeatMode.ALL || shuffleEnabled)
}

/**
 * Coordinates queue management, local-first vs. stream playback resolution,
 * and Last.fm-threshold listening event recording across platforms.
 */
@Suppress("TooManyFunctions", "LongParameterList")
class PlayerController(
    private val audioPlayer: AudioPlayer,
    private val mediaProvider: YouTubeMediaProvider,
    private val repository: VaultRepository,
    private val scope: CoroutineScope,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
    private val scrobbleClient: LastFmScrobbleClient? = null,
    private val listenBrainzClient: ListenBrainzScrobbleClient? = null,
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
) {
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var recordedForIndex: Int? = null
    private var currentSourceType: ListeningEventSource = ListeningEventSource.LOCAL_VAULT
    private var lastHandledEndedKey: String? = null
    private val persistedDurationVideoIds = mutableSetOf<String>()

    init {
        scope.launch {
            audioPlayer.state.collect { backend ->
                onBackendStateChanged(backend)
            }
        }
    }

    fun playQueue(
        items: List<PlayerQueueItem>,
        startIndex: Int = 0,
    ) {
        if (items.isEmpty()) return
        val boundedIndex = startIndex.coerceIn(0, items.lastIndex)
        _state.update {
            it.copy(
                queue = items.toImmutableList(),
                currentIndex = boundedIndex,
                errorMessage = null,
            )
        }
        startItemAt(boundedIndex)
    }

    fun playSingle(item: PlayerQueueItem) {
        playQueue(listOf(item), startIndex = 0)
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value
        if (index !in current.queue.indices) return
        val updated = current.queue.toMutableList().apply { removeAt(index) }
        if (updated.isEmpty()) {
            _state.update {
                it.copy(
                    queue = persistentListOf(),
                    currentIndex = -1,
                    status = PlaybackStatus.IDLE,
                    positionMs = 0L,
                    durationMs = 0L,
                    errorMessage = null,
                )
            }
            scope.launch { audioPlayer.stop() }
            return
        }
        val wasCurrent = index == current.currentIndex
        val nextIndex =
            when {
                index < current.currentIndex -> current.currentIndex - 1
                wasCurrent -> current.currentIndex.coerceAtMost(updated.lastIndex)
                else -> current.currentIndex
            }
        _state.update {
            it.copy(
                queue = updated.toImmutableList(),
                currentIndex = nextIndex,
                errorMessage = null,
            )
        }
        if (wasCurrent) {
            startItemAt(nextIndex)
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.currentItem == null) return
        scope.launch {
            when (current.status) {
                PlaybackStatus.PLAYING, PlaybackStatus.BUFFERING -> audioPlayer.pause()
                PlaybackStatus.PAUSED -> audioPlayer.resume()
                PlaybackStatus.IDLE, PlaybackStatus.ENDED, PlaybackStatus.ERROR -> {
                    startItemAt(current.currentIndex)
                }
            }
        }
    }

    fun seekTo(positionMs: Long) {
        scope.launch {
            audioPlayer.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    fun skipNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIdx = resolveNextIndex(current, forceAdvance = true) ?: return
        _state.update { it.copy(currentIndex = nextIdx, errorMessage = null) }
        startItemAt(nextIdx)
    }

    fun skipPrevious() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        if (current.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        val prevIdx =
            when {
                current.currentIndex > 0 -> current.currentIndex - 1
                current.repeatMode == RepeatMode.ALL -> current.queue.lastIndex
                else -> 0
            }
        _state.update { it.copy(currentIndex = prevIdx, errorMessage = null) }
        startItemAt(prevIdx)
    }

    fun cycleRepeatMode() {
        _state.update { current ->
            val next =
                when (current.repeatMode) {
                    RepeatMode.OFF -> RepeatMode.ALL
                    RepeatMode.ALL -> RepeatMode.ONE
                    RepeatMode.ONE -> RepeatMode.OFF
                }
            current.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun stop() {
        scope.launch {
            audioPlayer.stop()
            _state.update {
                it.copy(
                    status = PlaybackStatus.IDLE,
                    positionMs = 0L,
                    errorMessage = null,
                )
            }
        }
    }

    private fun startItemAt(index: Int) {
        val item = _state.value.queue.getOrNull(index) ?: return
        recordedForIndex = null
        lastHandledEndedKey = null
        scope.launch {
            _state.update {
                it.copy(
                    status = PlaybackStatus.BUFFERING,
                    positionMs = 0L,
                    durationMs = item.durationSec * MILLIS_PER_SECOND,
                    errorMessage = null,
                )
            }
            runCatching {
                val localPath = item.localAudioPath
                if (!localPath.isNullOrBlank()) {
                    currentSourceType = ListeningEventSource.LOCAL_VAULT
                    playSourceAndUpdateNowPlaying(item, localPath, cacheKey = null)
                } else {
                    currentSourceType = ListeningEventSource.STREAM
                    val stream =
                        mediaProvider.resolveAudioStream(
                            videoId = item.videoId,
                            allowAuthenticatedSession = true,
                        )
                    if (stream == null) {
                        val message = "Unable to resolve audio stream for ${item.title}."
                        recordPlaybackError(item.videoId, "StreamResolutionNull", message)
                        _state.update { it.copy(status = PlaybackStatus.ERROR, errorMessage = message) }
                    } else {
                        playSourceAndUpdateNowPlaying(item, stream.streamUrl, cacheKey = item.videoId)
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = error.message ?: "Playback failed."
                recordPlaybackError(
                    videoId = item.videoId,
                    errorType = error::class.simpleName,
                    message = message,
                    cause = error,
                )
                _state.update { it.copy(status = PlaybackStatus.ERROR, errorMessage = message) }
            }
        }
    }

    private fun onBackendStateChanged(backend: AudioBackendState) {
        val snapshot = _state.value
        val activeItem = snapshot.currentItem
        val resolvedDurationMs =
            when {
                backend.durationMs > 0L -> backend.durationMs
                activeItem != null && activeItem.durationSec > 0 -> activeItem.durationSec * MILLIS_PER_SECOND
                else -> 0L
            }

        _state.update { current ->
            current.copy(
                status = backend.status,
                positionMs = backend.positionMs,
                durationMs = resolvedDurationMs,
                errorMessage = backend.errorMessage ?: current.errorMessage,
                isBackendAvailable = backend.isBackendAvailable,
            )
        }

        maybePersistDiscoveredDuration(activeItem, backend.durationMs)
        maybeRecordBackendError(snapshot, backend, activeItem)

        if (activeItem != null && backend.status == PlaybackStatus.PLAYING) {
            maybeRecordListeningEvent(
                index = snapshot.currentIndex,
                item = activeItem,
                positionMs = backend.positionMs,
                durationMs = resolvedDurationMs,
            )
        }

        if (backend.status == PlaybackStatus.ENDED && activeItem != null) {
            val endedKey = "${snapshot.currentIndex}:${activeItem.videoId}"
            if (lastHandledEndedKey != endedKey) {
                lastHandledEndedKey = endedKey
                val nextIdx = resolveNextIndex(snapshot, forceAdvance = false)
                if (nextIdx != null) {
                    _state.update { it.copy(currentIndex = nextIdx, errorMessage = null) }
                    startItemAt(nextIdx)
                }
            }
        }
    }

    private fun maybePersistDiscoveredDuration(
        activeItem: PlayerQueueItem?,
        backendDurationMs: Long,
    ) {
        if (activeItem == null || activeItem.durationSec > 0 || backendDurationMs < MILLIS_PER_SECOND) return
        val discoveredSec = (backendDurationMs / MILLIS_PER_SECOND).toInt()
        _state.update { current ->
            current.copy(
                queue =
                    current.queue
                        .map { item ->
                            if (item.videoId == activeItem.videoId && item.durationSec <= 0) {
                                item.copy(durationSec = discoveredSec)
                            } else {
                                item
                            }
                        }.toImmutableList(),
            )
        }
        if (persistedDurationVideoIds.add(activeItem.videoId)) {
            scope.launch {
                runCatching {
                    repository.updateTrackDuration(
                        videoId = activeItem.videoId,
                        durationSec = discoveredSec,
                        updatedAtIso = isoTimestampFormatter(nowProvider()),
                    )
                }
            }
        }
    }

    private suspend fun playSourceAndUpdateNowPlaying(
        item: PlayerQueueItem,
        source: String,
        cacheKey: String?,
    ) {
        audioPlayer.playSource(
            source = source,
            title = item.title,
            artist = item.artist,
            cacheKey = cacheKey,
            album = item.album,
            artworkUri = item.localCoverPath ?: item.thumbnailUrl,
        )
        scrobbleClient?.updateNowPlaying(
            trackTitle = item.title,
            artistName = item.artist,
            albumTitle = item.album,
            durationSec = item.durationSec.takeIf { it > 0 },
        )
        listenBrainzClient?.let { client ->
            scope.launch {
                runCatching {
                    client.submitNowPlaying(
                        trackTitle = item.title,
                        artistName = item.artist,
                        albumTitle = item.album,
                        durationSec = item.durationSec.takeIf { it > 0 },
                    )
                }
            }
        }
    }

    private fun recordPlaybackError(
        videoId: String,
        errorType: String?,
        message: String,
        cause: Throwable? = null,
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = DiagnosticStage.PLAYER,
                sourceUrl = "https://music.youtube.com/watch?v=$videoId",
                errorType = errorType,
                message = message,
                cause = cause,
                meta = mapOf("videoId" to videoId),
            ),
        )
    }

    private fun maybeRecordBackendError(
        snapshot: PlayerUiState,
        backend: AudioBackendState,
        activeItem: PlayerQueueItem?,
    ) {
        val message = backend.errorMessage?.takeIf { it.isNotBlank() } ?: return
        if (backend.status != PlaybackStatus.ERROR || snapshot.status == PlaybackStatus.ERROR) return
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = DiagnosticStage.PLAYER,
                sourceUrl = activeItem?.let { "https://music.youtube.com/watch?v=${it.videoId}" },
                errorType = "AudioBackendError",
                message = message,
                meta = activeItem?.let { mapOf("videoId" to it.videoId) } ?: emptyMap(),
            ),
        )
    }

    private fun maybeRecordListeningEvent(
        index: Int,
        item: PlayerQueueItem,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (recordedForIndex == index) return
        val thresholdMs =
            if (durationMs > 0L) {
                min(durationMs / 2L, FOUR_MINUTES_MS).coerceAtLeast(MIN_LISTEN_EVENT_MS)
            } else {
                MIN_LISTEN_EVENT_MS
            }
        if (positionMs < thresholdMs) return

        recordedForIndex = index
        val nowMs = nowProvider()
        val nowIso = isoTimestampFormatter(nowMs)
        val listenedSec = (positionMs / MILLIS_PER_SECOND).toInt().coerceAtLeast(1)
        val event =
            ListeningEvent(
                id = idGenerator(),
                videoId = item.videoId,
                trackTitle = item.title,
                artistName = item.artist,
                albumTitle = item.album,
                durationSec = item.durationSec.takeIf { it > 0 },
                durationListenedSec = listenedSec,
                mbid = null,
                source = currentSourceType,
                playedAt = nowIso,
            )
        scope.launch {
            runCatching {
                repository.recordListeningEvent(event = event, createdAtIso = nowIso)
            }
            runCatching {
                scrobbleClient?.flushOutbox()
            }
            runCatching {
                listenBrainzClient?.submitListens(listOf(event))
            }
        }
    }

    private fun resolveNextIndex(
        current: PlayerUiState,
        forceAdvance: Boolean,
    ): Int? =
        when {
            current.queue.isEmpty() -> null
            !forceAdvance && current.repeatMode == RepeatMode.ONE -> current.currentIndex
            current.shuffleEnabled && current.queue.size > 1 -> {
                val candidates = current.queue.indices.filter { it != current.currentIndex }
                candidates[Random.nextInt(candidates.size)]
            }
            current.currentIndex < current.queue.lastIndex -> current.currentIndex + 1
            current.repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
}
