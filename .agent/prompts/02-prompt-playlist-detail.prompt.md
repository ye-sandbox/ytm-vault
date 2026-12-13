# Prompt 2 — Playlist Detail, Tombstone Healing & Track Management

## 1. Screen Identity & Evidence

- **Screen Name:** Playlist Detail (`PlaylistDetailView` + `PlaylistDetailHeroHeader`) with `ManualReplacementSheet` and `LocalRemovalConfirmDialog`.
- **Route / Navigation Entry:** Triggered from `VaultScreen` when `uiState.selectedPlaylist != null`. Replaces overview on compact (`< 720.dp`, with `PlatformBackHandler(onBack = actions.onClosePlaylist)`) or occupies the right `0.58f` pane on expanded (`>= 720.dp`).
- **User Goal:** Inspect a playlist's offline archival health (total, vaulted, missing, and tombstoned tracks), play all or individual tracks, toggle `MANUAL` vs. `AUTO_OFFLINE` sync mode, trigger snapshot re-sync, batch-queue missing audio downloads, auto-heal or manually bind replacements for `UNAVAILABLE_ON_YT` tombstones, and safely remove tracks from a playlist locally.
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PlaylistDetailView.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PlaylistDetailHeroHeader.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/ManualReplacementSheet.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/LocalRemovalConfirmDialog.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/components/VaultTrackRow.kt` & `VaultTrackRowActions.kt`
- **Relevant Entities:** `Playlist`, `Track` (`remoteStatus`, `localAudioPath`, `replacementVideoId`, `releaseYear`, `genre`, `audioCodec`, `bitrateKbps`), `RemoteTrack` (replacement candidates from `uiState.exploreResults`), `SyncMode`, `RemoteStatus`, `VaultScreenActions`.

---

## 2. Main Regions, Actions & Shell Relationships

### A. Playlist Detail Hero Header (`PlaylistDetailHeroHeader`)
- Compact back button (`onClosePlaylist`, `>= 48.dp`, hidden in expanded split-pane where master list stays visible).
- Cover art (`playlist.coverLocalPath` with fallback to first non-blank track cover), title, optional description, and last-synced metadata.
- **Archival Health Strip (tabular numerics):** Track count, Vaulted count (`semantics.vaulted`), Missing download count (`semantics.queued`), and Tombstoned count (`semantics.tombstoned`).
- **Primary & Secondary Actions:**
  - Primary: **Play All** (`actions.onPlayTracks(tracks, 0)`), disabled when `tracks.isEmpty()`.
  - Secondary cluster (wrapping cleanly on compact widths):
    - **Sync Snapshot** (`actions.onSyncPlaylist(ytBrowseId)`), enabled when `!ytBrowseId.isNullOrBlank() && !isSyncingPlaylist`.
    - **Sync Mode Toggle** (`MANUAL` ↔ `AUTO_OFFLINE`, `actions.onTogglePlaylistSyncMode(playlist.id)`).
    - **Vault Missing (N)** (`actions.onQueueMissingForPlaylist(playlist.id)`), shown/enabled when `missingDownloadCount > 0`.
    - **Auto-Heal Unavailable (N)** (`actions.onHealAllUnavailable`), shown/enabled when `unvaultedTombstoneCount > 0` and `!isHealingTracks`.

### B. Track List (`LazyColumn` of `VaultTrackRow`)
- `key = { _, t -> t.videoId }`, `contentType = "playlist_track"`.
- Compute `PlaylistTrackStats` once via `remember(tracks)` (never `mutableStateOf` + `LaunchedEffect`).
- Each `VaultTrackRow` renders:
  - Artwork thumbnail (`TrackArtworkThumb`, `48.dp`), title (highlighted in `primary` when `activeVideoId == track.videoId`), artists + album subtitle, tabular duration (`formatDuration`), and semantic status badges (`Vaulted`, `Tombstoned`, `Replaced`, `Stream`, or codec/bitrate chip when vaulted).
  - **Primary action:** Tap row to play playlist queue starting at `index` (`actions.onPlayTracks(tracks, index)`).
  - **Overflow / Trailing Contextual Actions (`VaultTrackRowActions`):**
    - Enqueue offline download (`onEnqueueDownload`) when unvaulted and available.
    - Auto-Heal (`onHealTrack`) & Manual Replace (`opens ManualReplacementSheet`) when tombstoned (`UNAVAILABLE_ON_YT`).
    - Remove from local playlist (`opens LocalRemovalConfirmDialog` — respecting `userPreferences.confirmLocalRemoval` `[Proposal: wire confirmLocalRemoval bypass when user disables confirmation in Playback settings]`).

### C. Overlays Local to Playlist Detail
1. **`ManualReplacementSheet`:**
   - Adaptive `ModalBottomSheet` (compact) / `AlertDialog` (expanded), opaque `surfaceContainer`, `VaultRadii.Sheet`.
   - Displays the tombstoned track summary, an **Auto-Heal** primary action (`onAutoHeal`), a manual YouTube video ID / URL input field with **Bind Replacement** CTA (`onBindReplacement(originalVideoId, replacementVideoId)`), and a selectable list of `replacementCandidates` (`RemoteTrack`) when available.
2. **`LocalRemovalConfirmDialog`:**
   - Opaque `AlertDialog` naming the track and playlist, clarifying that removal is local-only and does not mutate upstream YouTube Music, with `Cancel` and destructive `error`-styled `Remove Locally` action (`onConfirmRemove`).

---

## 3. Applicable States

- **Empty Playlist (`tracks.isEmpty()`) `[Confirmed]`:** `VaultEmptyStateCard` (`VaultIconGlyph.VAULT`) with optional `"Sync Snapshot"` primary CTA when `ytBrowseId` is present and not currently syncing.
- **Syncing Snapshot (`isSyncingPlaylist == true`) `[Confirmed]`:** Disables sync CTA and displays inline progress indicator; on compact layout displays `VaultFeedbackBanner` above hero header when `statusMessage != null`.
- **Healing Tracks (`isHealingTracks == true`) `[Confirmed]`:** Disables heal buttons and shows active healing state on affected tombstoned rows and hero CTA.
- **Tombstoned + Still Vaulted Locally (`isTombstoned && isVaulted`) `[Confirmed]`:** Visually distinguishes tracks deleted upstream that remain safely playable offline (keep both `Vaulted` and `Tombstoned` badges; exclude from `unvaultedTombstoneCount`).
- **Tombstoned + Unvaulted (`isTombstoned && !isVaulted`) `[Confirmed]`:** Surfacing prominent `Auto-Heal` and `Manual Replace` actions.
- **Manual Replacement — No Candidates Yet `[Confirmed]`:** Shows manual video ID input and Auto-Heal CTA cleanly without an empty broken list.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): Full-width vertical hero + track list; `PlatformBackHandler` returns to `VaultOverviewColumn`; `VaultFeedbackBanner` renders inline at top.
  - Expanded (`>= 720.dp`): Right `0.58f` pane beside `VaultOverviewColumn`; no redundant back arrow or duplicate status banner (overview pane displays banner); hero header lays artwork and action buttons side-by-side.
- **Accessibility:**
  - Compound track row merges descendants for title/artist/status/duration while keeping trailing overflow/action buttons as separate `>= 48.dp` accessible targets.
  - All counts (`vaultedCount`, `tombstonedCount`, `missingDownloadCount`) and track durations use `fontFeatureSettings = "tnum"`.
  - Destructive removal dialog uses explicit confirmation copy and high-contrast error button styling.
- **Architecture & File Boundaries:**
  - Keep `PlaylistDetailView.kt`, `PlaylistDetailHeroHeader.kt`, `ManualReplacementSheet.kt`, and `LocalRemovalConfirmDialog.kt` each strictly `<= 300` lines.
  - Provide `@Preview` fixtures covering populated mixed-status playlist (vaulted + stream + tombstoned + active playing), empty playlist, and `ManualReplacementSheet`.

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell (`LIBRARY` / `EXPLORE` / `INSIGHTS` + `SETTINGS`), `< 720.dp` compact vs `>= 720.dp` expanded, `MiniPlayerBar` bottom padding contract (`172/96.dp` compact, `104/24.dp` expanded).
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier ladder, `LocalVaultSemanticColors` (`vaulted`, `tombstoned`, `queued`, `selected`), `LocalVaultThemeChromeConfig`, `VaultRadii`, `VaultMotion` (GPU-only, reduced-motion safe).
- **Established Screens:** Prompt 1 (`VaultScreen` + `VaultSyncSheet`); Prompt 2 (`PlaylistDetailView` + `PlaylistDetailHeroHeader` + `ManualReplacementSheet` + `LocalRemovalConfirmDialog`).
- **Shared State & Actions:** `VaultUiState`, `VaultScreenActions`, `VaultTrackRow`, `VaultStatusBadge`, `VaultEmptyStateCard`, `VaultFeedbackBanner`.
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files.

## 6. Change Boundary

- **Adds / Updates in This Step:** `PlaylistDetailView`, `PlaylistDetailHeroHeader`, `ManualReplacementSheet`, `LocalRemovalConfirmDialog`, `VaultTrackRow` / `VaultTrackRowActions` refinements, and synthetic playlist-detail preview fixtures.
- **May Change Shared Decisions:** None. Requires explicit justification before modifying `VaultScreenActions` or `Track` domain model fields.
