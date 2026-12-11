# Prompt 2 — Playlist Detail, Tombstone Recovery & Manual Replacement (`selectedPlaylist` in `VAULT`)

Refactor **Playlist Detail** (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PlaylistDetailView.kt` + `ManualReplacementSheet.kt` if needed to stay `<= 250` lines) so it surfaces every track lifecycle and tombstone recovery action already wired in `VaultScreenActions`.

## 1. Screen Identity & Verified Bindings

- **Entry:** Rendered when `uiState.selectedPlaylist != null` inside `VaultScreen` (full content view on compact `< 720.dp`; right detail pane on expanded `>= 720.dp`).
- **User Goal:** Play a playlist locally, monitor offline/tombstoned status per track, trigger additive snapshot sync, recover unavailable tracks via Auto-Heal or Manual Replacement URL/ID binding, and deliberately remove tracks locally when desired.
- **State Inputs:** `playlist: Playlist`, `tracks: ImmutableList<Track>`, `isSyncingPlaylist: Boolean`, `isHealingTracks: Boolean`, `activePlayingVideoId: String?` (derived from `playerState.currentItem?.videoId` — `[Proposal]` pass optional `activeVideoId: String? = null` to highlight the active row).
- **Action Callbacks (`VaultScreenActions`):** `onClosePlaylist`, `onSyncPlaylist`, `onPlayTracks`, `onEnqueueDownload`, `onHealTrack`, `onHealAllUnavailable`, `onBindManualReplacement`, `onRemoveTrackFromPlaylist`.

## 2. Layout Regions & Primary/Secondary Actions

1. **Playlist Hero Header:**
   - Top bar row: `"Back to Vault"` button (`onClosePlaylist`, shown on compact or as close button on desktop), optional `"Sync Snapshot"` tonal button (shown when `playlist.ytBrowseId != null`, disabled during `isSyncingPlaylist`).
   - Artwork (`coverLocalPath` or fallback from first track's `localCoverPath`/`thumbnailUrl` via `TrackArtworkThumb` at `88.dp`–`112.dp`), `playlist.title` (`headlineMedium`), optional `playlist.description`, metadata chip row (`syncMode`, `"Auto-Heal On"` when `autoHealEnabled`, tabular track & vaulted count e.g. `"18/24 vaulted"`).
   - Primary CTA: **"Play All"** (`onPlayTracks(tracks, 0)`, enabled when `tracks.isNotEmpty()`) + secondary **"Heal Unavailable"** chip/button when the playlist contains any `RemoteStatus.UNAVAILABLE_ON_YT` tracks without local audio.
2. **Track List (`LazyColumn` with stable `key = { _, t -> t.videoId }` and `contentType = { _, _ -> "playlist_track" }`):**
   - Uses enhanced `VaultTrackRow` showing:
     - Artwork thumbnail, title (highlighted with accent tint if matching `activeVideoId`), artists + tabular `formatDurationSec(durationSec)`.
     - Semantic status pills: codec/vaulted pill (`OPUS`/`M4A`/`VAULTED` in `vaulted` token) or `STREAM`; `TOMBSTONED` pill (`tombstoned` token) when `remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT`; `REPLACED` pill (`info` token) when `remoteStatus == RemoteStatus.REPLACED` or `replacementVideoId != null`.
     - Trailing quick download button (`onEnqueueDownload`) when un-vaulted and available, plus an overflow menu (`DropdownMenu` on opaque `surfaceContainerHigh` per Tablyn) exposing:
       - **Download to Vault** (if not vaulted)
       - **Run Auto-Heal** (`onHealTrack(track.videoId)` — highlighted for tombstoned tracks)
       - **Bind Manual Replacement...** (opens Manual Replacement modal sheet/dialog)
       - **Remove from Playlist Locally** (opens destructive confirmation dialog explaining this only removes the track locally from this playlist, then calls `onRemoveTrackFromPlaylist(playlist.id, track.videoId)`).
3. **Contextual Overlays:**
   - **Manual Replacement Sheet/Dialog:** Displays original track title, artist, and `videoId`, text field for replacement YouTube URL or 11-char video ID, validation hint (`PlaylistBrowseIdParser.parseVideoId` accepts full URLs or video IDs), and confirm CTA calling `onBindManualReplacement(track.videoId, input)`.
   - **Local Removal Confirmation Dialog:** Explicit destructive confirmation (`error` color button) to protect the immutable vault invariant against accidental taps.

## 3. Applicable States

- **Empty Playlist (`tracks.isEmpty()`):** `VaultEmptyStateCard` with `"Sync Snapshot"` CTA if `ytBrowseId != null`.
- **Tombstoned + Locally Vaulted Track:** Clearly communicates `"Playable offline"` even though `TOMBSTONED` upstream (never disable play).
- **Tombstoned + Missing Local Audio:** Surfaces inline `"Auto-Heal"` / `"Replace"` affordance in row menu or compact recovery strip.
- **Syncing / Healing Busy:** Disables duplicate sync/heal triggers with subtle progress feedback.

## 4. Responsive & Accessibility Behavior

- Compact: stacked vertical hero header + full-width `Play All` button.
- Expanded (`>= 720.dp`): horizontal hero header (artwork left, title/meta/actions right) inside the right master-detail pane.
- All overflow menu items and icon buttons `>= 48.dp` height; `DropdownMenu` remains opaque `surfaceContainerHigh` (never blurred).

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell (`720.dp` breakpoint); Vault uses master-detail on wide screens.
- **Theme & Tokens:** Full Tablyn OKLCH theme (`VaultTheme`, `LocalVaultSemanticColors`, `VaultShapes`, `Motion.kt`).
- **Shared Components:** `VaultIcons`, `VaultTrackRow`, `VaultStatusBadge`, `TrackArtworkThumb`, `VaultEmptyStateCard`.
- **Implemented Screens:** Prompt 0 Foundation, Prompt 1 Vault Overview, Prompt 2 Playlist Detail & Tombstone Recovery.

## Change Boundary

- **Adds / Updates:** `PlaylistDetailView.kt`, `ManualReplacementSheet.kt` (and minor optional `activeVideoId` / overflow slot extension on `VaultTrackRow.kt` if needed).
- **Locked Shared Decisions:** Preserve `VaultScreenActions` signatures and immutable vault confirmation semantics; do NOT modify `VaultViewModel` or `shared/`.
