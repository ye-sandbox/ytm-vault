# Prompt 5 — Lazy Download Queue & Wi-Fi P2P Vault Sync (`VaultDestination.QUEUE`)

Refactor the **Queue & LAN Sync** screen (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/QueueScreen.kt` + `WifiPeerSyncPanel.kt` so each file stays `<= 250` lines).

## 1. Screen Identity & Verified Bindings

- **Destination:** `VaultDestination.QUEUE`.
- **User Goal:** Monitor and pace the single-concurrency lazy audio downloader, pause/resume or trigger individual/batch downloads, and share or pull offline vault diffs over local Wi-Fi P2P.
- **State Inputs (`VaultUiState`):** `health` (`pendingJobs`, `pausedJobs`, `failedJobs`), `downloadJobs: ImmutableList<DownloadJob>`, `allTracks: ImmutableList<Track>` (for resolving track title/artist/cover by `job.videoId`), `isProcessingQueue`, `isPeerServerRunning`, `peerEndpointLabel`, `peerPin`, `peerPairingUri`, `peerConnectInput`, `isPeerSyncing`, `peerSyncStatus`.
- **Action Callbacks (`QueueScreenActions`):** `onPauseAll`, `onResumeAll`, `onRunNext`, `onPauseJob`, `onResumeJob`, `onStartPeerServer`, `onStopPeerServer`, `onUpdatePeerConnectInput`, `onSyncFromPeer`.

## 2. Layout Regions & Primary/Secondary Actions

1. **Optional Android Notification Permission Card (`[Proposal — cmp-tablyn-stack §5]`):**
   - Android-only `expect`/`actual` dismissible contextual card shown ONLY on Android API 33+ when `POST_NOTIFICATIONS` is not granted and download jobs exist (never at app launch), explaining background download progress notifications. On Desktop JVM, renders nothing.
2. **Lazy Download Queue Section:**
   - **Control Header Card (`surfaceContainer`):** Title `"Lazy Download Queue"`, concise pacing note (`"Single-concurrency · 2–6s jitter · Auto-Heal fallback"`), 3 tabular summary pills (`Pending`, `Paused`, `Failed`), and action row: primary **"Run Next"** (`onRunNext`, disabled when `isProcessingQueue || health.pendingJobs == 0`), tonal **"Pause All"** (`onPauseAll`), tonal **"Resume All"** (`onResumeAll`).
   - **Local Status Filter Chips (UI-only filter state via `rememberSaveable`):** `All`, `Active` (`RUNNING`/`PENDING`), `Paused`, `Failed`, `Done` — with tabular counts.
   - **Job List (`LazyColumn` with `key = { it.id }`, `contentType = { "download_job" }`):**
     - Build `val tracksById = remember(uiState.allTracks) { uiState.allTracks.associateBy { it.videoId } }` to enrich each `DownloadJob` row with human-readable track title, artist, and `TrackArtworkThumb` (falling back gracefully to `job.videoId` when not found).
     - Semantic status pill (`DONE` -> `vaulted`, `FAILED` -> `tombstoned`, `RUNNING`/`PENDING` -> `queued`, `PAUSED` -> neutral `surfaceContainerHigh`).
     - Tabular metadata: `"Attempts ${job.attempts} · Priority ${job.priority}"` + optional `job.nextRetryAt` when present.
     - Error preview (up to 2 lines, `error` color) when `!job.lastError.isNullOrBlank()`.
     - Trailing `Pause` (`PENDING`/`FAILED`) or `Resume` (`PAUSED`) button (`48.dp` target); subtle progress indicator when `RUNNING`.
3. **Wi-Fi P2P Vault Sync Section (`WifiPeerSyncPanel.kt`):**
   - **Host / Share Panel:** Primary **"Share Vault on LAN"** (`onStartPeerServer`) / tonal **"Stop Sharing"** (`onStopPeerServer`). When `isPeerServerRunning`, displays a crisp `surfaceContainerHigh` pairing box with monospace/tabular `peerEndpointLabel`, prominent 6-digit `peerPin`, full selectable `peerPairingUri` (`ytmvault://pair?...`), and a **Copy URI** action (`LocalClipboard`). *(Note: visual QR matrix rendering / camera scanner is deferred until an approved dependency is added.)*
   - **Client / Pull Panel:** Text field for `peerConnectInput` (`onUpdatePeerConnectInput`, placeholder `"ytmvault://pair?..."`), primary **"Pair & Sync"** (`onSyncFromPeer`, enabled when `!isPeerSyncing && peerConnectInput.isNotBlank()`), and live `peerSyncStatus` banner (`LiveRegionMode.Polite`).

## 3. Applicable States

- **Empty Queue (`downloadJobs.isEmpty()`):** `VaultEmptyStateCard` guiding users to sync a playlist or tap Download on a track.
- **Filtered Empty:** Clear message + `"Show All Jobs"` reset button.
- **Processing (`isProcessingQueue`) & Peer Syncing (`isPeerSyncing`):** Active progress indicator without blocking scrolling or navigation.
- **Job Failures (`DownloadStatus.FAILED`):** Clear `lastError` copy + `Pause` control.

## 4. Responsive & Accessibility Behavior

- **Compact (`< 720.dp`):** Segmented top switch (`Downloads` | `Wi-Fi P2P Sync`) or stacked vertical list so neither panel feels buried.
- **Expanded (`>= 720.dp`):** Two-column layout (`60%` Lazy Download Queue on the left, `40%` sticky `Wi-Fi P2P Vault Sync` card on the right).
- `LiveRegionMode.Polite` on `peerSyncStatus` and active download count; `48.dp` touch targets; copyable URI uses `SelectionContainer` + copy button.

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell (`720.dp` breakpoint).
- **Theme & Tokens:** Full Tablyn OKLCH theme, `LocalVaultSemanticColors`, `Motion.kt`.
- **Implemented Screens:** Prompts 0–4 + Prompt 5 Queue & Wi-Fi P2P Sync.

## Change Boundary

- **Adds / Updates:** `QueueScreen.kt`, `WifiPeerSyncPanel.kt`, optional Android `NotificationPermissionCard.kt` (`expect`/`actual`), Queue preview fixtures.
- **Locked Shared Decisions:** Do NOT alter `DownloadJob`, `LazyDownloadQueue`, `PeerSyncModels`, or `QueueScreenActions`.
