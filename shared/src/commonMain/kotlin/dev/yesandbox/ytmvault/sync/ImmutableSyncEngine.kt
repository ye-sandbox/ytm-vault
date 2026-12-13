package dev.yesandbox.ytmvault.sync

import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.SyncPlaylistBatchResult
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Instant

private const val MIN_INTER_PLAYLIST_SYNC_JITTER_MS = 1_000L
private const val MAX_INTER_PLAYLIST_SYNC_JITTER_MS = 2_000L

/**
 * Additive, tombstone-first playlist synchronization engine.
 *
 * Ensures upstream deletions never delete local tracks or files; missing upstream
 * tracks are tombstoned (`removed_from_remote_at` + `UNAVAILABLE_ON_YT`) and
 * restored if they later reappear upstream.
 */
@Suppress("LongParameterList")
class ImmutableSyncEngine(
    private val mediaProvider: YouTubeMediaProvider,
    private val repository: VaultRepository,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
    private val delayFn: suspend (Long) -> Unit = { millis -> delay(millis) },
    private val randomLong: (Long, Long) -> Long = { minVal, maxInclusive ->
        if (maxInclusive <= minVal) minVal else Random.nextLong(minVal, maxInclusive + 1)
    },
) {
    /**
     * Fetches the remote playlist [browseId] and applies an additive/tombstone diff locally.
     * When [targetSyncMode] is provided, updates the playlist's sync mode before evaluating
     * whether missing tracks should be enqueued for offline download.
     */
    suspend fun syncPlaylist(
        browseId: String,
        targetSyncMode: SyncMode? = null,
    ): SyncPlaylistBatchResult {
        val snapshot = mediaProvider.fetchPlaylist(browseId)
        val syncedAtIso = isoTimestampFormatter(nowProvider())
        val result =
            repository.applyRemotePlaylistSnapshot(
                snapshot = snapshot,
                syncedAtIso = syncedAtIso,
                idGenerator = idGenerator,
            )

        if (targetSyncMode != null) {
            repository.updatePlaylistSyncMode(
                playlistId = result.playlistId,
                syncMode = targetSyncMode,
                nowIso = syncedAtIso,
            )
        }

        val playlist = repository.getPlaylistById(result.playlistId)
        val effectiveSyncMode = targetSyncMode ?: playlist?.syncMode
        if (effectiveSyncMode == SyncMode.AUTO_OFFLINE) {
            val tracks = repository.getPlaylistTracks(result.playlistId)
            tracks.forEach { track ->
                if (track.localAudioPath == null && track.remoteStatus == RemoteStatus.AVAILABLE) {
                    repository.enqueueDownloadJob(
                        videoId = track.videoId,
                        jobId = idGenerator(),
                        nowIso = syncedAtIso,
                    )
                }
            }
        }

        return result
    }

    /**
     * Synchronizes every local playlist configured with [SyncMode.AUTO_OFFLINE] that has a remote browse ID.
     */
    suspend fun syncAllAutoOfflinePlaylists(): ImmutableList<SyncPlaylistBatchResult> {
        val playlists = repository.getPlaylistsBySyncMode(SyncMode.AUTO_OFFLINE)
        val results = mutableListOf<SyncPlaylistBatchResult>()
        playlists.forEachIndexed { index, playlist ->
            val browseId = playlist.ytBrowseId ?: return@forEachIndexed
            if (index > 0) {
                delayFn(randomLong(MIN_INTER_PLAYLIST_SYNC_JITTER_MS, MAX_INTER_PLAYLIST_SYNC_JITTER_MS))
            }
            results += syncPlaylist(browseId)
        }
        return results.toImmutableList()
    }
}
