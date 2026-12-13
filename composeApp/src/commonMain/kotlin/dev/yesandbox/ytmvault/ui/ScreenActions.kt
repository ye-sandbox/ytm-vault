package dev.yesandbox.ytmvault.ui

import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.VaultArtworkCornerStyle
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultPalette

/**
 * Supported portable vault export/import formats.
 */
enum class VaultExportFormat(
    val extension: String,
    val label: String,
) {
    JSON(extension = ".ytvault.json", label = "JSON"),
    ZIP(extension = ".ytvault.zip", label = "ZIP"),
    M3U8(extension = ".m3u8", label = "M3U8"),
    CSV(extension = ".csv", label = "CSV"),
}

enum class PortabilitySheetMode {
    EXPORT,
    IMPORT,
}

enum class VaultAdvancedSection {
    OVERVIEW,
    QUEUE,
    WIFI_P2P,
    PORTABILITY,
    DIAGNOSTICS,
}

enum class QueueJobFilter {
    ALL,
    PENDING,
    RUNNING,
    PAUSED,
    FAILED,
    DONE,
}

/**
 * User selection for an account playlist to sync and whether to auto-download it offline.
 */
@Immutable
data class AccountPlaylistSelection(
    val browseId: String,
    val downloadOffline: Boolean,
)

@Immutable
data class VaultScreenActions(
    val onSearchQueryChange: (String) -> Unit,
    val onOpenPlaylist: (Playlist) -> Unit,
    val onClosePlaylist: () -> Unit,
    val onTogglePinPlaylist: (Playlist) -> Unit = {},
    val onTogglePlaylistSyncMode: (String) -> Unit = {},
    val onOpenSyncSheet: () -> Unit = {},
    val onDismissSyncSheet: () -> Unit = {},
    val onLoadAccountPlaylists: () -> Unit = {},
    val onSubmitSync: (List<AccountPlaylistSelection>, String) -> Unit = { _, _ -> },
    val onSyncPlaylistNow: (Playlist) -> Unit = {},
    val onPlayTracks: (List<Track>, Int) -> Unit,
    val onShuffleTracks: (List<Track>) -> Unit = {},
    val onEnqueueDownload: (String) -> Unit,
    val onDownloadMissingForPlaylist: (String) -> Unit = {},
    val onHealTrack: (String) -> Unit = {},
    val onHealAllInPlaylist: (String) -> Unit = {},
    val onOpenManualReplace: (Track) -> Unit = {},
    val onDismissManualReplace: () -> Unit = {},
    val onApplyManualReplace: (String, String) -> Unit = { _, _ -> },
    val onRequestRemoveLocal: (Track) -> Unit = {},
    val onDismissRemoveLocal: () -> Unit = {},
    val onConfirmRemoveLocal: (String) -> Unit = {},
    val onDismissStatus: () -> Unit,
    val onOpenTombstoneFilter: () -> Unit = {},
)

@Immutable
data class ExploreScreenActions(
    val onUpdateExploreQuery: (String) -> Unit,
    val onSearchExplore: () -> Unit,
    val onPlayRemoteTrack: (RemoteTrack) -> Unit,
)

@Immutable
data class InsightsScreenActions(
    val onSelectPeriod: (InsightsPeriod) -> Unit,
    val onSelectSourceFilter: (InsightsSourceFilter) -> Unit = {},
    val onOpenPeriodicReport: (PeriodicReport) -> Unit = {},
    val onDismissReportBanner: () -> Unit = {},
)

@Immutable
data class VaultThemeActions(
    val onSetScheme: (VaultColorSchemeMode) -> Unit = {},
    val onSetPalette: (VaultPalette) -> Unit = {},
    val onSetAccent: (VaultBrandAccent) -> Unit = {},
    val onSetSolidSurfaces: (Boolean) -> Unit = {},
    val onSetHighContrast: (Boolean) -> Unit = {},
    val onSetReduceMotion: (Boolean) -> Unit = {},
    val onSetCompactDensity: (Boolean) -> Unit = {},
    val onSetArtworkCornerStyle: (VaultArtworkCornerStyle) -> Unit = {},
    val onResetDefaults: () -> Unit = {},
)

@Immutable
data class SettingsScreenActions(
    val theme: VaultThemeActions = VaultThemeActions(),
    val onOpenPaletteBrowser: () -> Unit = {},
    val onDismissPaletteBrowser: () -> Unit = {},
    val onSetAutoOpenPlayerOnPlay: (Boolean) -> Unit = {},
    val onSetShowLyricsByDefault: (Boolean) -> Unit = {},
    val onSetConfirmLocalRemoval: (Boolean) -> Unit = {},
    val onSetShowUnavailableTracks: (Boolean) -> Unit = {},
    val onResetPlaybackDefaults: () -> Unit = {},
    val onSetAutoSyncPlaylists: (Boolean) -> Unit = {},
    val onSetAutoDownloadAudio: (Boolean) -> Unit = {},
    val onSetAutoEnrichMetadata: (Boolean) -> Unit = {},
    val onSetAutoHealTombstones: (Boolean) -> Unit = {},
    val onSetWifiOnly: (Boolean) -> Unit = {},
    val onSetBatteryFriendly: (Boolean) -> Unit = {},
    val onRunAutomationNow: () -> Unit = {},
    val onSetWeeklyReportsEnabled: (Boolean) -> Unit = {},
    val onSetMonthlyReportsEnabled: (Boolean) -> Unit = {},
    val onSetReportSourceFilter: (InsightsSourceFilter) -> Unit = {},
    val onGeneratePeriodicReport: (PeriodicReportType) -> Unit = {},
    val onOpenPeriodicReport: (PeriodicReport) -> Unit = {},
    val onDismissReportBanner: () -> Unit = {},
    val onOpenYouTubeLogin: () -> Unit = {},
    val onDismissYouTubeLogin: () -> Unit = {},
    val onSaveYouTubeLogin: (YouTubeLoginResult) -> Unit = {},
    val onDisconnectYouTube: () -> Unit = {},
    val onRequestLastFmToken: (apiKey: String, apiSecret: String) -> Unit = { _, _ -> },
    val onCompleteLastFmSession: (apiKey: String, apiSecret: String, token: String) -> Unit = { _, _, _ -> },
    val onFlushLastFmScrobbles: () -> Unit = {},
    val onImportLastFmHistory: (username: String) -> Unit = {},
    val onDisconnectLastFm: () -> Unit = {},
    val onSaveListenBrainzToken: (token: String) -> Unit = {},
    val onDisconnectListenBrainz: () -> Unit = {},
    val onOpenVaultAdvancedHub: () -> Unit = {},
    val onCloseAdvancedHub: () -> Unit = {},
    val onRunBatchAutoHeal: () -> Unit = {},
    val onToggleP2pHosting: () -> Unit = {},
    val onStartPeerServer: () -> Unit = onToggleP2pHosting,
    val onStopPeerServer: () -> Unit = onToggleP2pHosting,
    val onUpdatePeerConnectInput: (String) -> Unit = {},
    val onSyncFromPeer: () -> Unit = {},
    val onClearCompletedDownloads: () -> Unit = {},
    val onOpenPortabilitySheet: () -> Unit = {},
    val onOpenPortabilityMode: (PortabilitySheetMode) -> Unit = { onOpenPortabilitySheet() },
    val onDismissPortabilitySheet: () -> Unit = {},
    val onExportPortabilityManifest: () -> Unit = {},
    val onExecutePortabilityExport: (
        playlistId: String?,
        format: VaultExportFormat,
        destinationPath: String,
    ) -> Unit = { _, _, _ -> onExportPortabilityManifest() },
    val onImportPortabilitySnapshot: (String) -> Unit = {},
    val onExecutePortabilityImport: (
        format: VaultExportFormat,
        sourceInput: String,
    ) -> Unit = { _, payload -> onImportPortabilitySnapshot(payload) },
    val onBuildDiagnosticsPayload: () -> String = { "" },
    val onExportDiagnosticsJsonl: () -> Unit = {},
    val onClearDiagnostics: () -> Unit = {},
)

@Immutable
data class QueueScreenActions(
    val onRunNext: () -> Unit,
    val onPauseAll: () -> Unit,
    val onResumeAll: () -> Unit,
    val onPauseJob: (String) -> Unit,
    val onResumeJob: (String) -> Unit,
    val onClearCompleted: () -> Unit = {},
)

@Immutable
data class PlayerActions(
    val onTogglePlayPause: () -> Unit,
    val onSkipNext: () -> Unit,
    val onSkipPrevious: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onJumpToQueueIndex: (Int) -> Unit,
    val onRemoveFromQueue: (Int) -> Unit = {},
    val onRetryLyrics: () -> Unit = {},
    val onOpenFullPlayer: () -> Unit = {},
    val onCloseFullPlayer: () -> Unit = {},
    val onToggleSidePanel: () -> Unit = {},
)

@Immutable
data class VaultShellActions(
    val onSelectDestination: (VaultDestination) -> Unit,
    val onOpenQuickActivity: () -> Unit = {},
    val onDismissQuickActivity: () -> Unit = {},
    val vault: VaultScreenActions,
    val explore: ExploreScreenActions,
    val insights: InsightsScreenActions,
    val settings: SettingsScreenActions,
    val queue: QueueScreenActions,
    val player: PlayerActions,
)
