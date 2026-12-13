package dev.yesandbox.ytmvault.automation

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.autoheal.AutoHealResult
import dev.yesandbox.ytmvault.catalog.MetadataEnrichmentPipeline
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.lyrics.LyricsLookupQuery
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlin.time.Clock
import kotlin.time.Instant

private const val DEFAULT_ENRICH_BATCH_LIMIT = 15
private const val DEFAULT_LYRICS_BATCH_LIMIT = 10

/**
 * Summary of a single background automation pass.
 */
data class AutomationRunSummary(
    val syncedPlaylists: Int = 0,
    val healedTracks: Int = 0,
    val downloadedTracks: Int = 0,
    val enrichedTracks: Int = 0,
    val fetchedLyrics: Int = 0,
    val skippedReason: String? = null,
)

/**
 * Executes enabled background [AutomationRules] (`Auto-Sync`, `Silent Auto-Heal`,
 * `Auto-Download`, and `Auto-Enrich Metadata & Lyrics`) while respecting Wi-Fi-only
 * and battery-friendly constraints.
 */
@Suppress("LongParameterList", "TooGenericExceptionCaught")
class BackgroundAutomationRunner(
    private val repository: VaultRepository,
    private val syncEngine: ImmutableSyncEngine,
    private val downloadQueue: LazyDownloadQueue,
    private val autoHealMatcher: AutoHealMatcher,
    private val ruleStore: AutomationRuleStore = InMemoryAutomationRuleStore(),
    private val metadataEnrichmentPipeline: MetadataEnrichmentPipeline? = null,
    private val lyricsProvider: LyricsProvider? = null,
    private val environmentProvider: AutomationEnvironmentProvider =
        AutomationEnvironmentProvider { AutomationEnvironmentSnapshot() },
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val executionMutex = Mutex()

    /**
     * Runs one bounded automation pass under the active [rules] and current environment.
     */
    suspend fun runCycle(rules: AutomationRules = ruleStore.load()): AutomationRunSummary {
        if (!executionMutex.tryLock()) {
            return AutomationRunSummary(skippedReason = "Automation already running")
        }
        try {
            val env = environmentProvider.currentEnvironment()
            val blockedReason = checkConstraints(rules, env)
            return if (blockedReason != null) {
                AutomationRunSummary(skippedReason = blockedReason)
            } else {
                val synced = if (rules.autoSync) runAutoSync() else 0
                val healed = if (rules.silentAutoHeal) runSilentAutoHeal() else 0
                val downloaded = if (rules.autoDownload) runAutoDownload() else 0
                val (enriched, lyrics) =
                    if (rules.autoEnrichMetadataAndLyrics) {
                        runAutoEnrichMetadataAndLyrics()
                    } else {
                        0 to 0
                    }

                AutomationRunSummary(
                    syncedPlaylists = synced,
                    healedTracks = healed,
                    downloadedTracks = downloaded,
                    enrichedTracks = enriched,
                    fetchedLyrics = lyrics,
                )
            }
        } finally {
            executionMutex.unlock()
        }
    }

    private fun checkConstraints(
        rules: AutomationRules,
        env: AutomationEnvironmentSnapshot,
    ): String? =
        when {
            !env.isNetworkConnected -> "Offline"
            rules.wifiOnly && !env.isUnmeteredWifi -> "Waiting for Wi-Fi"
            rules.batteryFriendly && !env.isBatteryHealthy -> "Paused for battery saver"
            else -> null
        }

    private suspend fun runAutoSync(): Int {
        var syncedCount = 0
        val playlists = repository.getPlaylistsBySyncMode(SyncMode.AUTO_OFFLINE)
        for (playlist in playlists) {
            val browseId = playlist.ytBrowseId ?: continue
            try {
                syncEngine.syncPlaylist(browseId = browseId, targetSyncMode = SyncMode.AUTO_OFFLINE)
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordDiagnostic(DiagnosticStage.SYNC, e, mapOf("op" to "autoSync", "playlistId" to playlist.id))
            }
        }
        return syncedCount
    }

    private suspend fun runSilentAutoHeal(): Int {
        var healedCount = 0
        val unavailable =
            repository
                .listAllTracks()
                .filter { it.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT && it.localAudioPath.isNullOrBlank() }
        for (track in unavailable) {
            try {
                if (autoHealMatcher.healTrack(track.videoId) is AutoHealResult.Healed) {
                    healedCount++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordDiagnostic(
                    DiagnosticStage.AUTOHEAL,
                    e,
                    mapOf("op" to "silentAutoHeal", "videoId" to track.videoId),
                )
            }
        }
        return healedCount
    }

    private suspend fun runAutoDownload(): Int {
        val playlists = repository.getPlaylistsBySyncMode(SyncMode.AUTO_OFFLINE)
        for (playlist in playlists) {
            val tracks = repository.getPlaylistTracks(playlist.id)
            for (track in tracks) {
                if (track.localAudioPath.isNullOrBlank() && track.remoteStatus == RemoteStatus.AVAILABLE) {
                    downloadQueue.enqueue(track.videoId)
                }
            }
        }
        return try {
            downloadQueue.drainQueue().completedCount
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordDiagnostic(DiagnosticStage.DOWNLOAD, e, mapOf("op" to "autoDownload"))
            0
        }
    }

    private suspend fun runAutoEnrichMetadataAndLyrics(): Pair<Int, Int> {
        val enriched = runMetadataEnrichmentBatch()
        val lyrics = runLyricsPrefetchBatch()
        return enriched to lyrics
    }

    private suspend fun runMetadataEnrichmentBatch(): Int {
        val pipeline = metadataEnrichmentPipeline ?: return 0
        var count = 0
        val pending = repository.getTracksPendingEnrichment(DEFAULT_ENRICH_BATCH_LIMIT)
        for (track in pending) {
            try {
                if (pipeline.enrichTrack(track.videoId, retagLocalAudio = true) != null) {
                    count++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordDiagnostic(
                    DiagnosticStage.EXTRACTOR,
                    e,
                    mapOf("op" to "autoEnrichMetadata", "videoId" to track.videoId),
                )
            }
        }
        return count
    }

    private suspend fun runLyricsPrefetchBatch(): Int {
        val provider = lyricsProvider ?: return 0
        var count = 0
        val tracks = repository.listAllTracks().take(DEFAULT_LYRICS_BATCH_LIMIT)
        val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()
        for (track in tracks) {
            if (prefetchTrackLyrics(provider, track, nowIso)) {
                count++
            }
        }
        return count
    }

    private suspend fun prefetchTrackLyrics(
        provider: LyricsProvider,
        track: Track,
        nowIso: String,
    ): Boolean {
        val artist = track.artists.firstOrNull()?.takeIf { it.isNotBlank() }
        val shouldFetch = artist != null && repository.getTrackLyrics(track.videoId) == null
        var fetched = false
        if (shouldFetch) {
            try {
                val result =
                    provider.fetchLyrics(
                        LyricsLookupQuery(
                            trackTitle = track.title,
                            artistName = artist,
                            albumName = track.album,
                            durationSec = track.durationSec.takeIf { it > 0 },
                        ),
                    )
                if (result != null) {
                    repository.upsertTrackLyrics(
                        TrackLyrics(
                            videoId = track.videoId,
                            syncedLrc = result.syncedLrc,
                            plainLyrics = result.plainLyrics,
                            source = result.source,
                            language = result.language,
                            isSynced = !result.syncedLrc.isNullOrBlank(),
                            fetchedAt = nowIso,
                        ),
                    )
                    fetched = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordDiagnostic(
                    DiagnosticStage.EXTRACTOR,
                    e,
                    mapOf("op" to "autoEnrichLyrics", "videoId" to track.videoId),
                )
            }
        }
        return fetched
    }

    private fun recordDiagnostic(
        stage: DiagnosticStage,
        error: Exception,
        meta: Map<String, String>,
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = stage,
                errorType = error::class.simpleName,
                message = error.message,
                cause = error,
                meta = meta,
            ),
        )
    }
}
