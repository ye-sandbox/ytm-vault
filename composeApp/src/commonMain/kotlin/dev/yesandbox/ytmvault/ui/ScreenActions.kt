package dev.yesandbox.ytmvault.ui

import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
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

/**
 * Top-level hoisted shell callbacks avoiding ViewModel forwarding across Composables.
 */
@Immutable
data class VaultShellActions(
    val onSelectDestination: (VaultDestination) -> Unit,
    val onSetFullPlayerOpen: (Boolean) -> Unit,
    val onSelectInsightsPeriod: (InsightsPeriod) -> Unit,
    val onSelectInsightsSourceFilter: (InsightsSourceFilter) -> Unit = {},
    val onUpdateExploreQuery: (String) -> Unit,
    val onSearchExplore: () -> Unit,
    val onPlayRemoteTrack: (RemoteTrack) -> Unit,
    val fullPlayer: FullPlayerActions,
    val vault: VaultScreenActions,
    val queue: QueueScreenActions,
    val settings: SettingsScreenActions = SettingsScreenActions(),
    val theme: VaultThemeActions = VaultThemeActions(),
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

/**
 * Grouped callbacks for the Full Player overlay.
 */
@Immutable
data class FullPlayerActions(
    val onClose: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onSkipPrevious: () -> Unit,
    val onSkipNext: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onSelectQueueIndex: (Int) -> Unit,
    val onRetryLyrics: () -> Unit = {},
)

/**
 * User selection for an account playlist to sync and whether to auto-download it offline.
 */
@Immutable
data class AccountPlaylistSelection(
    val browseId: String,
    val downloadOffline: Boolean,
)

/**
 * Grouped user actions for the Vault overview and playlist detail screens.
 */
@Immutable
data class VaultScreenActions(
    val onSearchQueryChange: (String) -> Unit,
    val onSyncPlaylist: (String) -> Unit,
    val onLoadAccountPlaylists: () -> Unit = {},
    val onSyncAccountPlaylists: (List<AccountPlaylistSelection>) -> Unit = {},
    val onDismissStatus: () -> Unit,
    val onOpenPlaylist: (Playlist) -> Unit,
    val onClosePlaylist: () -> Unit,
    val onPlayTracks: (List<Track>, Int) -> Unit,
    val onEnqueueDownload: (String) -> Unit,
    val onHealTrack: (String) -> Unit = {},
    val onHealAllUnavailable: () -> Unit = {},
    val onBindManualReplacement: (String, String) -> Unit = { _, _ -> },
    val onRemoveTrackFromPlaylist: (String, String) -> Unit = { _, _ -> },
    val onQueueMissingForPlaylist: (String) -> Unit = {},
    val onTogglePlaylistSyncMode: (String) -> Unit = {},
)

/**
 * Grouped user actions for the Lazy Download Queue & Wi-Fi P2P Sync screen.
 */
@Immutable
data class QueueScreenActions(
    val onPauseAll: () -> Unit,
    val onResumeAll: () -> Unit,
    val onRunNext: () -> Unit,
    val onPauseJob: (String) -> Unit,
    val onResumeJob: (String) -> Unit,
    val onStartPeerServer: () -> Unit = {},
    val onStopPeerServer: () -> Unit = {},
    val onUpdatePeerConnectInput: (String) -> Unit = {},
    val onSyncFromPeer: () -> Unit = {},
)

/**
 * Grouped user actions for Accounts (YouTube Music & Last.fm), Portability, and Maintenance.
 */
@Immutable
data class SettingsScreenActions(
    val onYouTubeLoginResult: (YouTubeLoginResult) -> Unit = {},
    val onYouTubeLogout: () -> Unit = {},
    val onBeginLastFmAuth: (String, String) -> Unit = { _, _ -> },
    val onCompleteLastFmAuth: (String, String, String) -> Unit = { _, _, _ -> },
    val onDisconnectLastFm: () -> Unit = {},
    val onFlushLastFmScrobbles: () -> Unit = {},
    val onImportLastFmHistory: (String?, String?, Int) -> Unit = { _, _, _ -> },
    val onSaveListenBrainzToken: (String) -> Unit = {},
    val onDisconnectListenBrainz: () -> Unit = {},
    val onExportPlaylist: (String, VaultExportFormat, String) -> Unit = { _, _, _ -> },
    val onImportPlaylist: (VaultExportFormat, String) -> Unit = { _, _ -> },
    val onHealAllUnavailable: () -> Unit = {},
    val onBuildDiagnosticsPayload: () -> String = { "" },
    val onExportDiagnosticsJsonl: () -> Unit = {},
    val onClearDiagnostics: () -> Unit = {},
    val onOpenVaultAdvancedHub: () -> Unit = {},
    val onCloseVaultAdvancedHub: () -> Unit = {},
    val onUpdateAutomationRules: (AutomationRules) -> Unit = {},
    val onUpdateUserPreferences: (VaultUserPreferences) -> Unit = {},
    val onRunAutomationNow: () -> Unit = {},
    val onGeneratePeriodicReport: (PeriodicReportType) -> Unit = {},
    val onOpenPeriodicReport: (PeriodicReport) -> Unit = {},
    val onDismissReportBanner: () -> Unit = {},
    val onSyncPlaylist: (String) -> Unit = {},
    val onLoadAccountPlaylists: () -> Unit = {},
    val onSyncAccountPlaylists: (List<AccountPlaylistSelection>) -> Unit = {},
)
