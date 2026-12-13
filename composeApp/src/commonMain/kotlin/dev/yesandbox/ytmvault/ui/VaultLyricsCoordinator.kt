package dev.yesandbox.ytmvault.ui
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.lyrics.LrcParser
import dev.yesandbox.ytmvault.lyrics.LyricsLookupQuery
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.title
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Instant

/**
 * Coordinates offline-first lyrics lookup (SQLite cache -> [LyricsProvider] -> SQLite)
 * for the currently playing track.
 */
@Suppress("TooGenericExceptionCaught")
internal class VaultLyricsCoordinator(
    private val uiState: MutableStateFlow<VaultUiState>,
    private val repository: VaultRepository,
    private val lyricsProvider: LyricsProvider?,
    private val scope: CoroutineScope,
    private val nowProvider: () -> Long,
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
) {
    private var activeLoadJob: Job? = null

    fun loadLyricsForItem(
        item: PlayerQueueItem?,
        forceRefresh: Boolean = false,
    ) {
        activeLoadJob?.cancel()
        if (item == null) {
            uiState.update { it.copy(lyricsState = LyricsUiState()) }
            return
        }
        activeLoadJob =
            scope.launch {
                resolveLyrics(item = item, forceRefresh = forceRefresh)
            }
    }

    private suspend fun resolveLyrics(
        item: PlayerQueueItem,
        forceRefresh: Boolean,
    ) {
        val videoId = item.videoId
        if (!forceRefresh && tryLoadFromCache(videoId)) return

        setLoadingState(videoId)
        if (lyricsProvider == null) {
            setNotFoundState(videoId)
            return
        }
        fetchAndPersistLyrics(item)
    }

    private suspend fun tryLoadFromCache(videoId: String): Boolean {
        val cached = repository.getTrackLyrics(videoId)
        val parsed = cached?.let { LrcParser.parse(it.syncedLrc, it.plainLyrics) }
        val loaded = cached != null && parsed != null && parsed.lines.isNotEmpty()
        if (loaded) {
            setLoadedState(
                videoId = videoId,
                lines = parsed!!.lines,
                isSynced = parsed.isSynced,
                source = cached!!.source,
            )
        }
        return loaded
    }

    private suspend fun fetchAndPersistLyrics(item: PlayerQueueItem) {
        val videoId = item.videoId
        try {
            val result =
                lyricsProvider?.fetchLyrics(
                    LyricsLookupQuery(
                        trackTitle = item.title,
                        artistName = item.artist,
                        albumName = item.album,
                        durationSec = item.durationSec.takeIf { it > 0 },
                    ),
                )
            val parsed = result?.let { LrcParser.parse(it.syncedLrc, it.plainLyrics) }
            if (result == null || parsed == null || parsed.lines.isEmpty()) {
                setNotFoundState(videoId)
            } else {
                persistAndPublishLyrics(videoId, result, parsed)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            recordFetchFailure(videoId, e)
        }
    }

    private suspend fun persistAndPublishLyrics(
        videoId: String,
        result: dev.yesandbox.ytmvault.lyrics.LyricsProviderResult,
        parsed: dev.yesandbox.ytmvault.lyrics.ParsedLyrics,
    ) {
        repository.upsertTrackLyrics(
            TrackLyrics(
                videoId = videoId,
                syncedLrc = result.syncedLrc,
                plainLyrics = result.plainLyrics,
                source = result.source,
                language = result.language,
                isSynced = parsed.isSynced,
                fetchedAt = Instant.fromEpochMilliseconds(nowProvider()).toString(),
            ),
        )
        setLoadedState(
            videoId = videoId,
            lines = parsed.lines,
            isSynced = parsed.isSynced,
            source = result.source,
        )
    }

    private fun setLoadedState(
        videoId: String,
        lines: kotlinx.collections.immutable.ImmutableList<dev.yesandbox.ytmvault.lyrics.LyricLine>,
        isSynced: Boolean,
        source: String?,
    ) {
        uiState.update {
            it.copy(
                lyricsState =
                    LyricsUiState(
                        videoId = videoId,
                        status = LyricsLoadStatus.LOADED,
                        lines = lines,
                        isSynced = isSynced,
                        source = source,
                    ),
            )
        }
    }

    private fun recordFetchFailure(
        videoId: String,
        error: Exception,
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = DiagnosticStage.PLAYER,
                errorType = "LYRICS_FETCH_FAILED",
                message = "Failed to fetch lyrics for $videoId",
                cause = error,
            ),
        )
        uiState.update {
            it.copy(
                lyricsState =
                    LyricsUiState(
                        videoId = videoId,
                        status = LyricsLoadStatus.ERROR,
                        errorMessage = error.message ?: "Failed to load lyrics",
                    ),
            )
        }
    }

    private fun setLoadingState(videoId: String) {
        uiState.update {
            it.copy(
                lyricsState =
                    LyricsUiState(
                        videoId = videoId,
                        status = LyricsLoadStatus.LOADING,
                        lines = persistentListOf(),
                    ),
            )
        }
    }

    private fun setNotFoundState(videoId: String) {
        uiState.update {
            it.copy(
                lyricsState =
                    LyricsUiState(
                        videoId = videoId,
                        status = LyricsLoadStatus.NOT_FOUND,
                    ),
            )
        }
    }
}
