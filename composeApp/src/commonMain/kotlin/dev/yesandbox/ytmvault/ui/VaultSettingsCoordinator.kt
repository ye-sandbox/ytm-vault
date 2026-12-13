package dev.yesandbox.ytmvault.ui
import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.autoheal.AutoHealResult
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.portability.VaultExportImport
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionVault
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSession
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.sync.PlaylistBrowseIdParser
import dev.yesandbox.ytmvault.ui.components.label
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/**
 * Handles account sessions (YouTube Music & Last.fm), portability export/import,
 * and Auto-Heal / tombstone operations for [VaultViewModel].
 */
@Suppress("LongParameterList", "TooGenericExceptionCaught", "TooManyFunctions")
internal class VaultSettingsCoordinator(
    private val uiState: MutableStateFlow<VaultUiState>,
    private val repository: VaultRepository,
    private val downloadQueue: LazyDownloadQueue,
    private val nowProvider: () -> Long,
    private val authSessionVault: AuthSessionVault?,
    private val lastFmSessionVault: LastFmSessionVault?,
    private val lastFmScrobbleClient: LastFmScrobbleClient?,
    private val listenBrainzSessionVault: ListenBrainzSessionVault? = null,
    private val vaultExportImport: VaultExportImport?,
    private val autoHealMatcher: AutoHealMatcher?,
    private val onRefreshVaultAndQueue: () -> Unit,
    private val onRefreshInsights: () -> Unit,
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
) {
    suspend fun refreshAccountStatus() {
        val ytSession = authSessionVault?.currentSession()
        val lfmSession = lastFmSessionVault?.loadSession()
        val lbSession = listenBrainzSessionVault?.loadSession()
        uiState.update {
            it.copy(
                isYouTubeAuthenticated = ytSession?.hasRequiredCookies() == true,
                youTubeAuthUser = ytSession?.authUser,
                isLastFmConnected = lfmSession?.isValid() == true,
                lastFmUsername = lfmSession?.username,
                isListenBrainzConnected = lbSession?.isValid() == true,
            )
        }
    }

    suspend fun handleYouTubeLoginResult(result: YouTubeLoginResult) {
        when (result) {
            is YouTubeLoginResult.Success -> {
                authSessionVault?.saveSession(result.session)
                refreshAccountStatus()
                uiState.update { it.copy(vaultStatusMessage = "YouTube Music session saved.") }
            }
            YouTubeLoginResult.Cancelled -> Unit
            is YouTubeLoginResult.Error -> {
                recordError(DiagnosticStage.EXTRACTOR, result.message, null, mapOf("op" to "youtubeLogin"))
                uiState.update { it.copy(vaultStatusMessage = "YouTube Music login failed: ${result.message}") }
            }
        }
    }

    suspend fun logoutYouTube() {
        authSessionVault?.clearSession()
        refreshAccountStatus()
        uiState.update { it.copy(vaultStatusMessage = "YouTube Music session cleared.") }
    }

    suspend fun beginLastFmAuth(
        apiKey: String,
        apiSecret: String,
    ) {
        val client = lastFmScrobbleClient ?: return
        val key = apiKey.trim()
        val secret = apiSecret.trim()
        if (key.isEmpty() || secret.isEmpty()) return
        uiState.update { it.copy(isLastFmBusy = true, lastFmStatusMessage = null) }
        try {
            val token = client.fetchAuthToken(apiKey = key, apiSecret = secret)
            val url = client.buildAuthApprovalUrl(apiKey = key, token = token)
            uiState.update {
                it.copy(
                    isLastFmBusy = false,
                    pendingLastFmAuthToken = token,
                    lastFmAuthApprovalUrl = url,
                    lastFmStatusMessage = "Approve access in browser, then complete Last.fm auth.",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.SCROBBLER, e.message, e, mapOf("op" to "beginLastFmAuth"))
            uiState.update {
                it.copy(isLastFmBusy = false, lastFmStatusMessage = e.message ?: "Last.fm auth failed.")
            }
        }
    }

    suspend fun completeLastFmAuth(
        apiKey: String,
        apiSecret: String,
        token: String,
    ) {
        val client = lastFmScrobbleClient ?: return
        val key = apiKey.trim()
        val secret = apiSecret.trim()
        val resolvedToken = token.trim().ifEmpty { uiState.value.pendingLastFmAuthToken.orEmpty() }
        if (key.isEmpty() || secret.isEmpty() || resolvedToken.isEmpty()) return
        uiState.update { it.copy(isLastFmBusy = true, lastFmStatusMessage = null) }
        try {
            val session = client.createSession(apiKey = key, apiSecret = secret, token = resolvedToken)
            uiState.update {
                it.copy(
                    isLastFmBusy = false,
                    isLastFmConnected = true,
                    lastFmUsername = session.username,
                    pendingLastFmAuthToken = null,
                    lastFmAuthApprovalUrl = null,
                    lastFmStatusMessage = "Connected to Last.fm as ${session.username}",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.SCROBBLER, e.message, e, mapOf("op" to "completeLastFmAuth"))
            uiState.update {
                it.copy(isLastFmBusy = false, lastFmStatusMessage = e.message ?: "Last.fm session failed.")
            }
        }
    }

    suspend fun disconnectLastFm() {
        lastFmSessionVault?.clearSession()
        uiState.update {
            it.copy(
                isLastFmConnected = false,
                lastFmUsername = null,
                pendingLastFmAuthToken = null,
                lastFmAuthApprovalUrl = null,
                lastFmStatusMessage = "Disconnected from Last.fm.",
            )
        }
    }

    suspend fun saveListenBrainzToken(token: String) {
        val vault = listenBrainzSessionVault ?: return
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            uiState.update { it.copy(listenBrainzStatusMessage = "Enter a valid ListenBrainz user token.") }
            return
        }
        uiState.update { it.copy(isListenBrainzBusy = true, listenBrainzStatusMessage = null) }
        try {
            val session =
                ListenBrainzSession(
                    userToken = trimmed,
                    updatedAtIso = Instant.fromEpochMilliseconds(nowProvider()).toString(),
                )
            vault.saveSession(session)
            uiState.update {
                it.copy(
                    isListenBrainzBusy = false,
                    isListenBrainzConnected = true,
                    listenBrainzStatusMessage = "Connected to ListenBrainz.",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.SCROBBLER, e.message, e, mapOf("op" to "saveListenBrainzToken"))
            uiState.update {
                it.copy(
                    isListenBrainzBusy = false,
                    listenBrainzStatusMessage = e.message ?: "Failed to save ListenBrainz token.",
                )
            }
        }
    }

    suspend fun disconnectListenBrainz() {
        listenBrainzSessionVault?.clearSession()
        uiState.update {
            it.copy(
                isListenBrainzConnected = false,
                listenBrainzStatusMessage = "Disconnected from ListenBrainz.",
            )
        }
    }

    suspend fun flushLastFmScrobbles() {
        val client = lastFmScrobbleClient ?: return
        uiState.update { it.copy(isLastFmBusy = true, lastFmStatusMessage = null) }
        try {
            val result = client.flushOutbox()
            uiState.update {
                it.copy(
                    isLastFmBusy = false,
                    lastFmStatusMessage =
                        "Scrobble flush: ${result.sentCount} sent, " +
                            "${result.expiredCount} expired, ${result.failedCount} failed.",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.SCROBBLER, e.message, e, mapOf("op" to "flushScrobbles"))
            uiState.update {
                it.copy(isLastFmBusy = false, lastFmStatusMessage = e.message ?: "Scrobble flush failed.")
            }
        }
    }

    suspend fun importLastFmHistory(
        username: String?,
        apiKey: String?,
        maxPages: Int,
    ) {
        val client = lastFmScrobbleClient ?: return
        uiState.update {
            it.copy(
                isLastFmBusy = true,
                lastFmImportProgress = null,
                lastFmStatusMessage = "Importing Last.fm listening history...",
            )
        }
        try {
            val result =
                client.importRecentTracks(
                    username = username?.trim()?.ifEmpty { null },
                    apiKey = apiKey?.trim()?.ifEmpty { null },
                    maxPages = maxPages,
                    onProgress = { progress -> uiState.update { it.copy(lastFmImportProgress = progress) } },
                )
            uiState.update {
                it.copy(
                    isLastFmBusy = false,
                    lastFmImportProgress = null,
                    lastFmStatusMessage =
                        "Imported ${result.totalImported} plays (${result.totalSkipped} skipped) " +
                            "across ${result.pagesFetched} pages.",
                )
            }
            onRefreshInsights()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.SCROBBLER, e.message, e, mapOf("op" to "importLastFmHistory"))
            uiState.update {
                it.copy(
                    isLastFmBusy = false,
                    lastFmImportProgress = null,
                    lastFmStatusMessage = e.message ?: "Last.fm history import failed.",
                )
            }
        }
    }

    suspend fun exportPlaylist(
        playlistId: String,
        format: VaultExportFormat,
        destinationPath: String,
    ) {
        val portability = vaultExportImport ?: return
        val path = destinationPath.trim()
        if (playlistId.isBlank() || path.isEmpty()) return
        uiState.update { it.copy(isPortabilityBusy = true, portabilityStatusMessage = null) }
        try {
            when (format) {
                VaultExportFormat.JSON -> portability.exportJsonToFile(playlistId, path)
                VaultExportFormat.ZIP -> portability.exportZip(playlistId, path)
                VaultExportFormat.M3U8 -> portability.exportM3u8ToFile(playlistId, path)
                VaultExportFormat.CSV -> portability.exportCsvToFile(playlistId, path)
            }
            uiState.update {
                it.copy(isPortabilityBusy = false, portabilityStatusMessage = "Exported ${format.label} to $path")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(
                DiagnosticStage.PORTABILITY,
                e.message,
                e,
                mapOf("op" to "export", "format" to format.name),
            )
            uiState.update {
                it.copy(isPortabilityBusy = false, portabilityStatusMessage = e.message ?: "Export failed.")
            }
        }
    }

    suspend fun importPlaylist(
        format: VaultExportFormat,
        sourcePath: String,
    ) {
        val portability = vaultExportImport ?: return
        val path = sourcePath.trim()
        if (path.isEmpty()) return
        uiState.update { it.copy(isPortabilityBusy = true, portabilityStatusMessage = null) }
        try {
            val report =
                when (format) {
                    VaultExportFormat.JSON -> portability.importJsonFile(path)
                    VaultExportFormat.ZIP -> portability.importZip(path)
                    VaultExportFormat.M3U8 -> portability.importM3u8File(path)
                    VaultExportFormat.CSV -> portability.importCsvFile(path)
                }
            val deduped = report.deduplicatedByVideoIdCount + report.deduplicatedBySha256Count
            uiState.update {
                it.copy(
                    isPortabilityBusy = false,
                    portabilityStatusMessage =
                        "Imported ${report.importedTrackCount} tracks " +
                            "($deduped deduplicated, ${report.queuedForDownloadCount} queued).",
                )
            }
            onRefreshVaultAndQueue()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(
                DiagnosticStage.PORTABILITY,
                e.message,
                e,
                mapOf("op" to "import", "format" to format.name),
            )
            uiState.update {
                it.copy(isPortabilityBusy = false, portabilityStatusMessage = e.message ?: "Import failed.")
            }
        }
    }

    suspend fun healTrack(videoId: String) {
        val matcher = autoHealMatcher ?: return
        if (videoId.isBlank()) return
        uiState.update { it.copy(isHealingTracks = true, vaultStatusMessage = null) }
        try {
            val message =
                when (val result = matcher.healTrack(videoId)) {
                    is AutoHealResult.Healed ->
                        "Auto-Heal bound replacement ${result.replacementVideoId} and queued download."
                    is AutoHealResult.AlreadyDownloaded -> "Track already has local audio."
                    AutoHealResult.NoMatchFound -> "No Auto-Heal match found for $videoId."
                    AutoHealResult.TrackNotFound -> "Track $videoId not found."
                }
            uiState.update { it.copy(isHealingTracks = false, vaultStatusMessage = message) }
            onRefreshVaultAndQueue()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.AUTOHEAL, e.message, e, mapOf("op" to "healTrack", "videoId" to videoId))
            uiState.update {
                it.copy(isHealingTracks = false, vaultStatusMessage = e.message ?: "Auto-Heal failed.")
            }
        }
    }

    suspend fun healAllUnavailable() {
        val matcher = autoHealMatcher ?: return
        val targets = uiState.value.unavailableTracks.filter { it.localAudioPath.isNullOrBlank() }
        if (targets.isEmpty()) return
        uiState.update { it.copy(isHealingTracks = true, vaultStatusMessage = null) }
        var healedCount = 0
        var noMatchCount = 0
        try {
            for (track in targets) {
                when (matcher.healTrack(track.videoId)) {
                    is AutoHealResult.Healed -> healedCount++
                    AutoHealResult.NoMatchFound -> noMatchCount++
                    else -> Unit
                }
            }
            uiState.update {
                it.copy(
                    isHealingTracks = false,
                    vaultStatusMessage = "Auto-Heal finished: $healedCount queued, $noMatchCount without match.",
                )
            }
            onRefreshVaultAndQueue()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordError(DiagnosticStage.AUTOHEAL, e.message, e, mapOf("op" to "healAllUnavailable"))
            uiState.update {
                it.copy(isHealingTracks = false, vaultStatusMessage = e.message ?: "Batch Auto-Heal failed.")
            }
        }
    }

    suspend fun bindManualReplacement(
        originalVideoId: String,
        replacementInput: String,
    ) {
        val replacementId = PlaylistBrowseIdParser.parseVideoId(replacementInput) ?: return
        if (originalVideoId.isBlank()) return
        val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()
        repository.bindTrackReplacement(
            videoId = originalVideoId,
            replacementVideoId = replacementId,
            updatedAtIso = nowIso,
        )
        downloadQueue.enqueue(originalVideoId)
        uiState.update {
            it.copy(
                vaultStatusMessage =
                    "Bound manual replacement $replacementId for $originalVideoId and queued download.",
            )
        }
        onRefreshVaultAndQueue()
    }

    private fun recordError(
        stage: DiagnosticStage,
        message: String?,
        error: Exception?,
        meta: Map<String, String>,
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = stage,
                errorType = error?.let { it::class.simpleName },
                message = message,
                cause = error,
                meta = meta,
            ),
        )
        uiState.update { it.copy(diagnosticEntryCount = diagnosticLogger.entryCount()) }
    }
}
