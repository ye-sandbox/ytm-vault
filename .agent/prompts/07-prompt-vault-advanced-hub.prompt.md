# Prompt 7 — Vault & Advanced Hub (Health, Download Queue, Wi-Fi P2P, Portability & Diagnostics)

## 1. Screen Identity & Evidence

- **Screen Name:** Vault & Advanced Hub (`VaultAdvancedHubScreen`) hosting 5 operational sections:
  1. **Health & Sync** (`VaultHealthCard`, `Playlist Sync` card + `VaultSyncSheet`, `VaultMaintenanceCard`)
  2. **Queue** (`DownloadQueueColumn`, `NotificationPermissionCard`, `QueueControlHeaderCard`, `QueueFilterChipRow`, `DownloadJobRow`)
  3. **Wi-Fi P2P** (`WifiPeerSyncPanel`, `PeerPairingDetailsBox`)
  4. **Portability** (`PortabilitySummaryCard` + `PortabilityModalSheet`)
  5. **Diagnostics** (`DiagnosticsSettingsCard`)
- **Route / Navigation Entry:**
  - **Quick Activity Access (Primary User Flow) `[Proposal]`:** Everyday **Download Queue** and **Wi-Fi P2P Sync** are surfaced directly from the Compact top-bar Activity icon and Expanded sidebar live status pill (`"Syncing • 2 downloads"`), opening a focused `QuickActivitySheet` (`ModalBottomSheet` compact / `AlertDialog` expanded) without forcing users into Settings.
  - **Backup & Advanced Hub (`VaultAdvancedHubScreen`):** Opened from `SettingsScreen` (`SettingsCategory.VAULT_ADVANCED` → `actions.onOpenVaultAdvancedHub()`), setting `uiState.isVaultAdvancedHubOpen = true` and updating the compact top bar subtitle to `"Vault & Advanced"`. Dismissed via header back button or `PlatformBackHandler` (`actions.onCloseVaultAdvancedHub()`).
- **User Goal:** Audit local archive health, run manual playlist sync and batch auto-heal, inspect/pause/resume/step through the lazy background download queue, pair and sync vaults over local Wi-Fi P2P, export/import playlists in portable formats (`.ytvault.json`, `.ytvault.zip`, `.m3u8`, `.csv`), and copy/export/clear sanitized local JSONL diagnostics.
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultAdvancedHubScreen.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultHealthCard.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/QueueScreen.kt` & `QueueDownloadComponents.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/NotificationPermissionCard.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/WifiPeerSyncPanel.kt` & `PeerPairingDetailsBox.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PortabilitySheet.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/DiagnosticsSettingsCard.kt`
- **Relevant Entities:** `VaultHealthSummary`, `DownloadJob`, `DownloadStatus` (`PENDING`/`RUNNING`/`DONE`/`FAILED`/`PAUSED`), `QueueJobFilter`, `VaultExportFormat` (`JSON`/`ZIP`/`M3U8`/`CSV`), `QueueScreenActions`, `SettingsScreenActions`.

---

## 2. Main Regions, Actions & Shell Relationships

### A. Hub Header & Section Strip (`VaultAdvancedHubScreen`)
- Back button (`>= 48.dp`, `"Back to Settings"` → `onClose`), title `"Vault & Advanced"`, concise subtitle.
- Horizontally scrollable `FilterChip` bar (`VaultRadii.Small`, `>= 48.dp` touch target) switching `VaultAdvancedSection`: `Health & Sync` (`OVERVIEW`), `Queue` (`QUEUE`), `Wi-Fi P2P` (`WIFI_P2P`), `Portability` (`PORTABILITY`), `Diagnostics` (`DIAGNOSTICS`).

### B. Section 1 — Health & Sync (`VaultAdvancedOverviewTab`)
- **`VaultHealthCard`:** Tabular KPI grid (`totalPlaylists`, `totalTracks`, `downloadedTracks`, `unavailableTracks`, `pendingJobs`, `failedJobs`, `pausedJobs`) with semantic status accents (`vaulted`, `tombstoned`, `queued`).
- **Playlist Sync Card:** Primary CTA opening `VaultSyncSheet` (reused from Prompt 1; shows spinner when `isSyncingPlaylist == true`).
- **`VaultMaintenanceCard`:** Displays unavailable track count badge, `LinearProgressIndicator` while `isHealingTracks == true`, and primary `"Run Auto-Heal"` button (disabled when `unavailableCount == 0 || isHealingTracks`).

### C. Section 2 — Lazy Download Queue (`DownloadQueueColumn`)
- **`NotificationPermissionCard` (Contextual Permission Gate):** Shown ONLY on Android API 33+ when `hasDownloadJobs == true` and notification permission is not yet granted; dismissible, never shown at cold app launch.
- **`QueueControlHeaderCard`:** Live pending/failed/paused counts + 3 controls: `Run Next` (`actions.onRunNext`, shows spinner while `isProcessingQueue`), `Pause All` (`actions.onPauseAll`), `Resume All` (`actions.onResumeAll`).
- **`QueueFilterChipRow`:** Filter chips with tabular item counts (`ALL`, `PENDING`, `RUNNING`, `PAUSED`, `FAILED`, `DONE`).
- **`DownloadJobRow` (`LazyColumn`, `key = { _, job -> job.id }`):** Priority index (`#1`), track title/artist lookup (`tracksById[job.videoId]`), status badge, retry attempt count + `lastError` when failed, and per-job `Pause` (`onPauseJob`) / `Resume` (`onResumeJob`) button (`>= 48.dp`).

### D. Section 3 — Wi-Fi P2P Vault Sync (`WifiPeerSyncPanel`)
- **Host Mode:** Header with `HOSTING` (`VAULTED`) badge when `isPeerServerRunning`; `Start LAN Host` (`onStartPeerServer`) / `Stop LAN Host` (`onStopPeerServer`); when active, renders `PeerPairingDetailsBox` displaying LAN `host:port`, short-lived PIN, pairing URI, and one-tap **Copy URI** button with transient `"Copied"` feedback (`1.8s`).
- **Client Mode:** `OutlinedTextField` for pairing URI (`peerConnectInput`, `ImeAction.Done`) + primary `"Pair & Sync"` button (`onSyncFromPeer`, disabled while blank or `isPeerSyncing`).
- **Live Status Banner (`LiveRegionMode.Polite`):** Displays `peerSyncStatus` (e.g., transfer summary or SHA-256 mismatch warning / error).

### E. Section 4 — Vault Portability (`PortabilitySummaryCard` + `PortabilityModalSheet`)
- Summary card with `portabilityStatusMessage` (`LiveRegionMode.Polite`) and two CTAs: **Export Playlist** (`PortabilitySheetMode.EXPORT`) and **Import Playlist** (`PortabilitySheetMode.IMPORT`).
- **`PortabilityModalSheet`:** Opaque adaptive `ModalBottomSheet` (compact) / `AlertDialog` (expanded) selecting playlist (for export), format (`JSON`, `ZIP`, `M3U8`, `CSV` via `VaultExportFormat`), and destination/source file path or content payload, with busy indicator while `isPortabilityBusy == true`.

### F. Section 5 — Local Diagnostics (`DiagnosticsSettingsCard`)
- Displays sanitized JSONL ring-buffer entry count (`diagnosticEntryCount`, tabular numerals), status message (`diagnosticsStatusMessage`, `LiveRegionMode.Polite`), and actions: **Copy Diagnostics Summary** (`onBuildDiagnosticsPayload` → clipboard), **Export JSONL** (`onExportDiagnosticsJsonl`), and **Clear Buffer** (`onClearDiagnostics`).

---

## 3. Applicable States

- **Empty Download Queue (`downloadJobs.isEmpty()`) `[Confirmed]`:** `VaultEmptyStateCard` (`VaultIconGlyph.QUEUE`) explaining that queued offline downloads will appear here.
- **Filtered Queue Empty (`downloadJobs.isNotEmpty() && filteredJobs.isEmpty()`) `[Confirmed]`:** `VaultEmptyStateCard` naming the active filter with secondary `"Show All Jobs"` CTA (`onSelectFilter(ALL)`).
- **Notification Permission Prompt (Android API 33+) `[Confirmed]`:** Contextual, dismissible card rendered inside Queue only when jobs exist; hidden on Desktop JVM and when granted/dismissed.
- **Wi-Fi P2P Hosting / Syncing / Error `[Confirmed]`:** Active hosting panel with PIN & copyable URI; in-progress spinner during `isPeerSyncing`; error or SHA-256 mismatch notice via `peerSyncStatus`.
- **Portability Busy & Status Feedback `[Confirmed]`:** Disables confirm CTA during `isPortabilityBusy`; surfaces export/import result via `portabilityStatusMessage`.
- **Diagnostics Empty (`diagnosticEntryCount == 0`) `[Confirmed]`:** Clear/Export controls gracefully disabled or informative without error.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): Single-column scrollable cards per section; horizontal `FilterChip` strip for switching the 5 sections; `PortabilityModalSheet` and `VaultSyncSheet` use `ModalBottomSheet`.
  - Expanded (`>= 720.dp`): Constrained comfortable content column or 2-column Queue (`0.6f`) + Wi-Fi P2P (`0.4f`) pairing where appropriate (`QueueScreen` pattern); `PortabilityModalSheet` and `VaultSyncSheet` use centered `AlertDialog`.
- **Accessibility & Security:**
  - NEVER embed real local LAN IPs, real pairing PINs, or real diagnostic stack traces containing cookies/tokens in `@Preview` fixtures; use synthetic values (`192.0.2.10:8484` RFC 5737 TEST-NET-1, PIN `"482910"`).
  - All queue job rows, filter chips, permission buttons, and copy/export buttons enforce `>= 48.dp` touch targets and `fontFeatureSettings = "tnum"` on counters, priorities, and attempt counts.
  - All status readouts (`peerSyncStatus`, `portabilityStatusMessage`, `diagnosticsStatusMessage`) use `LiveRegionMode.Polite`.
- **Architecture & File Boundaries:**
  - Keep every file (`VaultAdvancedHubScreen.kt`, `VaultHealthCard.kt`, `QueueDownloadComponents.kt`, `NotificationPermissionCard.kt`, `WifiPeerSyncPanel.kt`, `PeerPairingDetailsBox.kt`, `PortabilitySheet.kt`, `DiagnosticsSettingsCard.kt`) strictly `<= 300` lines.
  - Provide synthetic `@Preview` fixtures in `ui/fixtures/AdvancedHubPreviewFixtures.kt`.

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell; `VaultAdvancedHubScreen` lives under `VaultDestination.SETTINGS` when `isVaultAdvancedHubOpen == true`, preserving `MiniPlayerBar` bottom padding and `PlatformBackHandler`.
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces, `LocalVaultSemanticColors`, `LocalVaultThemeChromeConfig` (`borderWidth`, `useFrostedChrome`, `reduceMotion`), `VaultRadii`, `VaultMotion`.
- **Established Screens:** Prompts 1–6 (`VaultScreen`, `PlaylistDetailView`, `ExploreScreen`, `MiniPlayerBar` + `FullPlayerSheet`, `InsightsScreen`, `SettingsScreen`) + Prompt 7 (`VaultAdvancedHubScreen` and all 5 operational panels + `PortabilityModalSheet`).
- **Shared State & Actions:** `VaultUiState`, `QueueScreenActions`, `SettingsScreenActions`.
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files, zero inline `Color(0xFF...)`, zero `material-icons-extended`.

## 6. Change Boundary

- **Adds / Updates in This Step:** `VaultAdvancedHubScreen`, `VaultHealthCard`, `QueueScreen` / `DownloadQueueColumn` / `QueueDownloadComponents`, `NotificationPermissionCard`, `WifiPeerSyncPanel`, `PeerPairingDetailsBox`, `PortabilitySheet`, `DiagnosticsSettingsCard`, and synthetic Advanced Hub preview fixtures.
- **May Change Shared Decisions:** None. Final screen step in the `ytm-vault` UI sequence; run full Gradle verification gates after integrating Prompt 7.
