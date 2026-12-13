# Prompt 1 — Library / Vault Overview & Additive Sync Sheet (`VaultDestination.LIBRARY`)

## 1. Screen Identity & Evidence

- **Screen Name:** Library / Vault Overview (`VaultScreen`) + Additive Sync Sheet (`VaultSyncSheet`)
- **Route / Navigation Entry:** Default entry destination `VaultDestination.LIBRARY` (selected by default in `VaultUiState.selectedDestination`).
- **User Goal:** Browse locally stored playlists, run instant offline FTS5 track search across the local vault, launch playback directly from search results or playlists, and trigger non-destructive additive playlist sync (from authenticated YouTube Music account playlists or a pasted playlist URL / browse ID).
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultScreen.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultListComponents.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultSyncSheet.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/components/VaultTrackRow.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/ScreenActions.kt` (`VaultScreenActions`, `AccountPlaylistSelection`)
- **Relevant Entities:** `Playlist`, `Track`, `RemoteAccountPlaylist`, `AccountPlaylistSelection`, `VaultUiState` (`playlists`, `selectedPlaylist`, `vaultSearchQuery`, `vaultSearchResults`, `isSyncingPlaylist`, `accountPlaylists`, `isLoadingAccountPlaylists`, `accountPlaylistsError`, `isYouTubeAuthenticated`, `vaultStatusMessage`).

---

## 2. Main Regions, Actions & Shell Relationships

### A. Player-First Library Home (`VaultOverviewColumn`)
1. **Local Search & Quick Sync Header (`LibrarySearchHeader`):**
   - Full-width tactile search field querying local SQLite FTS5 (`actions.onSearchQueryChange`) with leading search icon, clear button (`>= 48.dp`) when non-blank, and a compact 1-tap Sync button opening `VaultSyncSheet` `[Proposal: compact sync action button alongside search bar for 1-tap access even when playlists are non-empty]`.
2. **Dismissible Status Feedback Banner (`VaultFeedbackBanner`):**
   - Rendered only when `uiState.vaultStatusMessage != null` (e.g., `"Synced: +4 added, 1 restored, 0 tombstoned"` or `"Queued 3 missing track(s) for offline download."`), with `LiveRegionMode.Polite` and dismiss callback (`actions.onDismissStatus`).
3. **Mode 1 — Local Search Results (`vaultSearchQuery.isNotBlank()`):**
   - Section header: `"Search Results (N)"` with tabular numerals.
   - `LazyColumn` of borderless, dense `VaultTrackRow` items (`key = "search_${track.videoId}"`, `contentType = "track_row"`).
   - **Primary action:** Tap row to play the search result list from that index (`actions.onPlayTracks(vaultSearchResults, index)`).
   - **Secondary row actions:** Enqueue offline download (`actions.onEnqueueDownload(track.videoId)`) when not yet vaulted; trigger auto-heal (`actions.onHealTrack(track.videoId)`) when tombstoned.
   - Highlight active track (`track.videoId == activeVideoId`) with subtle `semantics.selected` surface tint (no heavy card border).
4. **Mode 2 — Player-First Home (`vaultSearchQuery.isBlank()`):**
   - **Continue Listening (`ContinueListeningRow`):** Horizontal `LazyRow` of square album/playlist covers (`VaultArtworkCornerStyle`, `132.dp`–`156.dp` cards without heavy outer borders, crisp title underneath) for quick 1-tap resume or playlist open. Let artwork carry the color weight.
   - **Discreet Contextual Vault Health Chip:** Shown ONLY when `healthSummary.unavailableTracks > 0` (e.g., muted amber chip: `"2 tracks unavailable on YouTube · Fix"`). Never render a large administrative health card on the primary Library home.
   - **Downloaded & Recent (`LazyColumn` of dense `VaultTrackRow`):** Borderless, scannable track rows (`48.dp` cover, crisp white/ink title, muted artist, subtle emerald offline-verified check icon, tabular `JetBrains Mono` duration, trailing `...` overflow). Zero card-inside-card nesting.
   - **Playlists Collection:** Clean list/grid of `Playlist` entries (`key = "playlist_${playlist.id}"`) with artwork thumbnail, title, sync mode badge (`AUTO_OFFLINE` / `MANUAL`), and selected highlight when `selectedPlaylist?.id == playlist.id`. Tapping opens `PlaylistDetailView` (`actions.onOpenPlaylist(playlist)`).

### B. Additive Sync Overlay (`VaultSyncSheet`)
- Presented as `ModalBottomSheet` on compact (`< 720.dp`) and `AlertDialog` on expanded (`>= 720.dp`), opaque `surfaceContainer`, `VaultRadii.Sheet` (`18.dp`) corners.
- **Section 1 — Connected YouTube Account Playlists (`AccountPlaylistsPickerSection`):**
  - Auto-loads via `LaunchedEffect(isYouTubeAuthenticated)` if authenticated and list is empty.
  - Refresh action (`onLoadAccountPlaylists`).
  - Selectable list (`heightIn(max = 240.dp)`, `key = { it.browseId }`) where each row has a `Checkbox`, playlist title + subtitle, and—when checked—an inline `FilterChip` toggling between **Offline Vault** (`downloadOffline = true`) and **Metadata Only** (`downloadOffline = false`).
- **Section 2 — Manual Playlist URL / Browse ID Input:**
  - `HorizontalDivider` + `OutlinedTextField` accepting a YouTube Music playlist URL or browse ID (`PL...` / `VL...`).
- **Footer Actions:**
  - Secondary: `Cancel` (`onDismiss`).
  - Primary (`VaultPrimaryButton`): enabled when `(selectedCount > 0 || input.isNotBlank()) && !isSyncing`; displays `"Sync Selected (N)"` or `"Start Additive Sync"`, switching to inline `CircularProgressIndicator` + `"Syncing…"` while busy.

---

## 3. Applicable States

- **Empty Vault (`playlists.isEmpty()` & blank search) `[Confirmed]`:** `VaultEmptyStateCard` (`VaultIconGlyph.VAULT`) with welcoming human copy and primary CTA (`"Sync First Playlist"`) opening `VaultSyncSheet`.
- **Empty Local Search (`vaultSearchQuery.isNotBlank()` & `vaultSearchResults.isEmpty()`) `[Confirmed]`:** `VaultEmptyStateCard` (`VaultIconGlyph.SEARCH`) with secondary `"Clear Search"` button (`onSearchQueryChange("")`).
- **Expanded Idle Right Pane (`isExpandedLayout && selectedPlaylist == null`) `[Confirmed]`:** Centered `VaultEmptyStateCard` prompting the user to pick a playlist from the left column.
- **Sync Sheet — Unauthenticated `[Confirmed]`:** Non-blocking helper text guiding the user to connect YouTube Music in Settings while keeping manual public playlist URL/ID input fully usable.
- **Sync Sheet — Loading Account Playlists `[Confirmed]`:** Inline `CircularProgressIndicator` + loading label; disables refresh and submit controls.
- **Sync Sheet — Account Playlists Error `[Confirmed]`:** Error text in `MaterialTheme.colorScheme.error` with working Refresh retry button.
- **Sync Sheet — Account Playlists Empty `[Confirmed]`:** Subtle empty message; manual URL input remains active.
- **Sync In Progress (`isSyncingPlaylist == true`) `[Confirmed]`:** Disabled inputs, inline spinner in primary submit button; banner reports completion or failure on return.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): Single-column `VaultOverviewColumn`; selecting a playlist swaps to `PlaylistDetailView` (Prompt 2).
  - Expanded (`>= 720.dp`): Two-pane split (`0.42f` `VaultOverviewColumn` | `0.58f` `PlaylistDetailView` or idle prompt card) inside the shared shell.
- **Accessibility:**
  - Every `PlaylistCard` and `VaultTrackRow` uses `Modifier.semantics(mergeDescendants = true) {}` and minimum `48.dp` touch target height.
  - Status badges (`Vaulted`, `Tombstoned`, `Queued`) pair semantic color with explicit text labels (never color-only).
  - Honor `bottomPadding` from the shell so the final item scrolls clear of `MiniPlayerBar` and `NavigationBar`.
- **Architecture & File Boundaries:**
  - Stateless `VaultScreen(uiState, activeVideoId, isExpandedLayout, bottomPadding, actions, modifier)` and `VaultSyncSheet(...)`; keep each file `<= 300` lines by placing `LibrarySearchHeader` and `PlaylistCard` in `VaultListComponents.kt` and account-picker sub-composables in `VaultSyncSheet.kt` (or a sibling helper file if > 250 lines).
  - Add `@Preview` functions backed by synthetic fixtures in `ui/fixtures/VaultPreviewFixtures.kt` (synthetic titles like `"Late Night Synth Archive"`, synthetic browse IDs like `"PL_SYNTH_001"`, zero real credentials).

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell (`< 720.dp` top bar with Activity + Settings icons, bottom `NavigationBar` for `LIBRARY`/`EXPLORE`/`INSIGHTS`, and floating `MiniPlayerBar`; `>= 720.dp` left sidebar on `surfaceContainerLow` with Pinned Playlists & Sync/Downloads pill, collapsible right Lyrics/Queue panel, and full-width bottom player bar).
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces (`surfaceContainerLow` < `background` < `surfaceContainer` < `surfaceContainerHigh`), `LocalVaultSemanticColors`, `LocalVaultThemeChromeConfig` (mandatory solid fallback for `VaultFrostedChrome`), `VaultRadii` (`2/8/12/14/18.dp`), `VaultMotion` (`120/150/220/360ms`, GPU-only, reduced-motion fade fallback).
- **Established Screens:** `VaultScreen` (`VaultDestination.LIBRARY` entry) + `VaultSyncSheet` (additive account & manual URL sync).
- **Shared State & Actions:** `VaultUiState`, `PlayerUiState`, `VaultShellActions.vault` (`VaultScreenActions`), `VaultThemePreferences`.
- **Stack Invariants:** KMP `commonMain`, Koin DI, `collectAsStateWithLifecycle()` at root Route only, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files, zero inline `Color(0xFF...)` or `material-icons-extended`.

## 6. Change Boundary

- **Adds / Updates in This Step:** `VaultScreen`, `VaultListComponents` (`LibrarySearchHeader`, `PlaylistCard`), `VaultSyncSheet` + account picker, and synthetic library preview fixtures in `ui/fixtures/VaultPreviewFixtures.kt`.
- **May Change Shared Decisions:** None. Do NOT alter `VaultDestination`, shell layout breakpoints, `VaultTheme` tokens, or `VaultScreenActions` signatures without explicit justification.
