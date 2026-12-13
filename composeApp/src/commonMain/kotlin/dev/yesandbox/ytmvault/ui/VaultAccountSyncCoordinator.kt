package dev.yesandbox.ytmvault.ui

import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import dev.yesandbox.ytmvault.sync.PlaylistBrowseIdParser
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random
import kotlin.time.Clock

private const val MIN_INTER_PLAYLIST_JITTER_MS = 1_000L
private const val MAX_INTER_PLAYLIST_JITTER_MS = 2_000L

internal class VaultAccountSyncCallbacks(
    val onRefreshState: () -> Unit,
    val onQueueMissingForPlaylist: (String) -> Unit,
    val onRecordError: (DiagnosticStage, String?, Throwable, Map<String, String>) -> Unit,
)

/**
 * Coordinates YouTube Music account playlist discovery, selective sync, and per-playlist sync mode.
 */
internal class VaultAccountSyncCoordinator(
    private val uiState: MutableStateFlow<VaultUiState>,
    private val mediaProvider: YouTubeMediaProvider,
    private val syncEngine: ImmutableSyncEngine,
    private val repository: VaultRepository,
    private val callbacks: VaultAccountSyncCallbacks,
) {
    suspend fun loadAccountPlaylists() {
        if (!uiState.value.isYouTubeAuthenticated) {
            uiState.update {
                it.copy(
                    accountPlaylists = persistentListOf(),
                    isLoadingAccountPlaylists = false,
                    accountPlaylistsError = null,
                )
            }
            return
        }
        if (uiState.value.isLoadingAccountPlaylists) return
        uiState.update { it.copy(isLoadingAccountPlaylists = true, accountPlaylistsError = null) }
        runCatching { mediaProvider.fetchAccountPlaylists() }
            .onSuccess { playlists ->
                uiState.update {
                    it.copy(
                        accountPlaylists = playlists,
                        isLoadingAccountPlaylists = false,
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                callbacks.onRecordError(
                    DiagnosticStage.EXTRACTOR,
                    null,
                    error,
                    mapOf("op" to "loadAccountPlaylists"),
                )
                uiState.update {
                    it.copy(
                        isLoadingAccountPlaylists = false,
                        accountPlaylistsError = error.message ?: "Failed to load account playlists.",
                    )
                }
            }
    }

    suspend fun syncSelectedAccountPlaylists(selections: List<AccountPlaylistSelection>) {
        if (selections.isEmpty()) return
        uiState.update { it.copy(isSyncingPlaylist = true, vaultStatusMessage = null) }
        var totalAdded = 0
        var totalRestored = 0
        var totalTombstoned = 0
        var succeeded = 0
        var firstError: Throwable? = null

        selections.forEachIndexed { index, selection ->
            val normalized = PlaylistBrowseIdParser.parsePlaylistBrowseId(selection.browseId) ?: return@forEachIndexed
            if (index > 0) {
                delay(Random.nextLong(MIN_INTER_PLAYLIST_JITTER_MS, MAX_INTER_PLAYLIST_JITTER_MS + 1))
            }
            val targetMode = if (selection.downloadOffline) SyncMode.AUTO_OFFLINE else SyncMode.MANUAL
            runCatching {
                syncEngine.syncPlaylist(
                    browseId = normalized,
                    targetSyncMode = targetMode,
                )
            }.onSuccess { result ->
                succeeded++
                totalAdded += result.addedCount
                totalRestored += result.restoredCount
                totalTombstoned += result.tombstonedCount
            }.onFailure { error ->
                if (error is CancellationException) throw error
                if (firstError == null) firstError = error
                callbacks.onRecordError(
                    DiagnosticStage.SYNC,
                    "https://music.youtube.com/playlist?list=$normalized",
                    error,
                    mapOf("browseId" to normalized),
                )
            }
        }

        val message =
            when {
                succeeded == 0 && firstError != null -> firstError?.message ?: "Sync failed."
                firstError != null ->
                    "Synced $succeeded/${selections.size} playlists: +$totalAdded added, " +
                        "$totalRestored restored (some failed)."
                else ->
                    "Synced $succeeded playlist(s): +$totalAdded added, " +
                        "$totalRestored restored, $totalTombstoned tombstoned"
            }

        uiState.update { it.copy(isSyncingPlaylist = false, vaultStatusMessage = message) }
        callbacks.onRefreshState()
    }

    suspend fun togglePlaylistSyncMode(playlistId: String) {
        val playlist = repository.getPlaylistById(playlistId) ?: return
        val nextMode =
            if (playlist.syncMode == SyncMode.AUTO_OFFLINE) {
                SyncMode.MANUAL
            } else {
                SyncMode.AUTO_OFFLINE
            }
        repository.updatePlaylistSyncMode(
            playlistId = playlistId,
            syncMode = nextMode,
            nowIso = Clock.System.now().toString(),
        )
        if (nextMode == SyncMode.AUTO_OFFLINE) {
            callbacks.onQueueMissingForPlaylist(playlistId)
        } else {
            callbacks.onRefreshState()
        }
    }
}
