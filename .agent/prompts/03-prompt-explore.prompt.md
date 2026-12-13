# Prompt 3 — Explore & Remote Stream Search (`VaultDestination.EXPLORE`)

## 1. Screen Identity & Evidence

- **Screen Name:** Explore (`ExploreScreen`)
- **Route / Navigation Entry:** Primary navigation destination `VaultDestination.EXPLORE` ("Explore").
- **User Goal:** Search upstream YouTube Music tracks by title, artist, or keyword and stream any result immediately in the player without first importing it into a playlist (with clear helper guidance explaining how to archive playlists via Sync).
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/ExploreScreen.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/VaultViewModel.kt` (`exploreQuery`, `exploreResults`, `isSearchingExplore`, `exploreError`, `updateExploreQuery`, `searchExplore`, `playRemoteTrack`)
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/ScreenActions.kt` (`onUpdateExploreQuery`, `onSearchExplore`, `onPlayRemoteTrack`)
- **Relevant Entities:** `RemoteTrack(videoId, title, artists, album, durationSec, thumbnailUrl)`, `VaultUiState` (`exploreQuery`, `exploreResults`, `isSearchingExplore`, `exploreError`), `activePlayingVideoId: String?`.

---

## 2. Main Regions, Actions & Shell Relationships

1. **Sticky Frosted Search Header (`ExploreSearchHeader`):**
   - Wrapped in `VaultFrostedChrome(bottomBorder = true)` (opaque fallback when `!chrome.useFrostedChrome`).
   - Centered max-width (`720.dp`) container on expanded layouts.
   - `OutlinedTextField` (`RoundedCornerShape(VaultRadii.Medium)`, `surfaceContainer` fill): leading `VaultIconGlyph.SEARCH`, conditional trailing Clear `IconButton` (`>= 48.dp`) when `query.isNotEmpty()`, `ImeAction.Search` keyboard submit, and Desktop hardware `Key.Enter` / `Key.NumPadEnter` handling via `onPreviewKeyEvent`.
   - Adjacent `VaultPrimaryButton` (`>= 48.dp`): shows `"Search"` when idle or inline `CircularProgressIndicator` (`16.dp`) when `isSearchingExplore == true`; disabled when query is blank or already searching.
   - Compact inline helper row below the input (`VaultIconGlyph.SYNC` + helper copy clarifying that Explore streams tracks on demand while Sync archives full playlists offline).
2. **Results Surface (`ExploreCompactContent` / `ExploreExpandedContent`):**
   - Section count header (`"Results (N)"` with tabular numerals).
   - Compact (`< 720.dp`): `LazyColumn` of `RemoteTrackRow` (`key = { it.videoId }`, `contentType = "remote_track"`).
   - Expanded (`>= 720.dp`): 2-column `LazyVerticalGrid(GridCells.Fixed(2))` with full-span (`GridItemSpan(maxLineSpan)`) headers, empty state, and error banners.
3. **Remote Track Row (`RemoteTrackRow`):**
   - Clean, borderless dense list row (no `VaultCard` border around every track) with subtle `semantics.selected` surface tint when `isPlaying` (zero nested cards).
   - `TrackArtworkThumb` (`48.dp`), single-line ellipsized title, artists + optional album subtitle, subtle `"Stream"` neutral badge, conditional `"Playing"` info badge, and tabular duration (`formatDuration`).
   - Trailing circular play affordance (`36.dp` visual disc inside `48.dp` touch wrapper, highlighted in `primaryContainer` when active).
   - **Primary action:** Tap anywhere on the row to stream via `onPlayRemoteTrack(track)` (which updates the player bar and optionally opens `FullPlayerSheet` on Compact if `userPreferences.autoOpenPlayerOnPlay == true`).

---

## 3. Applicable States

- **Idle / Initial Empty (`exploreResults.isEmpty() && !isSearchingExplore && exploreError == null`) `[Confirmed]`:** `VaultEmptyStateCard` (`VaultIconGlyph.EXPLORE`) explaining what can be searched and streamed.
- **Loading (`isSearchingExplore == true`) `[Confirmed]`:** 6 pulsing `ExploreSkeletonCard` rows (`VaultSkeletonRow`) matching the 1-column (compact) or 2-column (expanded) layout. When `chrome.reduceMotion == true`, keep skeleton alpha static (no infinite pulse animation) `[Confirmed + Tactile Motion Gate]`.
- **Success (`exploreResults.isNotEmpty()`) `[Confirmed]`:** Results count header + `RemoteTrackRow` items with live active-playing indicator synced to `playerState.currentItem?.videoId`.
- **Network / Extractor Error (`exploreError != null`) `[Confirmed]`:** `ExploreErrorBanner` on `errorContainer` with `LiveRegionMode.Polite`, `VaultIconGlyph.WARNING`, error message, and `>= 48.dp` **Retry** `TextButton` (`onSearch`). Note: keep existing results visible below the banner if a subsequent search fails, or show error alone if empty.
- **Validation (`exploreQuery.isBlank()`) `[Confirmed]`:** Search button disabled; pressing Enter with blank query is a no-op.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): `16.dp` horizontal padding, full-width search bar, single-column `LazyColumn`.
  - Expanded (`>= 720.dp`): `20.dp` horizontal padding, search bar constrained to `max = 720.dp`, 2-column `LazyVerticalGrid`.
  - Both layouts apply `bottomPadding` from the shell so bottom rows clear `MiniPlayerBar` / `NavigationBar`.
- **Accessibility:**
  - `RemoteTrackRow` merges descendants (`Role.Button`) with a localized content description combining title, artists, and duration; decorative artwork uses `clearAndSetSemantics {}`.
  - `ExploreErrorBanner` uses `LiveRegionMode.Polite`; skeleton cards announce loading content description.
  - All interactive controls (`Clear`, `Search`, `Retry`, `RemoteTrackRow`) meet `>= 48.dp` touch target rules.
- **Architecture & File Boundaries (CRITICAL Decomposition):**
  - The existing `ExploreScreen.kt` exceeds 300 lines (~726 lines). Decompose cleanly into `<= 300`-line files:
    - `ExploreScreen.kt` (screen entry, state wiring, compact/expanded layout switch)
    - `ExploreHeaderAndStates.kt` (`ExploreSearchHeader`, `ExploreErrorBanner`, `ExploreEmptyState`, `ExploreSkeletonCard`)
    - `ExploreRemoteTrackRow.kt` (`RemoteTrackRow`)
  - Ensure `rememberSkeletonPulseAlpha` respects `LocalVaultThemeChromeConfig.current.reduceMotion` (skipping infinite transition when reduced motion is enabled).
  - Keep synthetic preview fixtures (e.g., 4 sample `RemoteTrack` records) in `ui/fixtures/VaultPreviewFixtures.kt`.

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell (`LIBRARY` / `EXPLORE` / `INSIGHTS` + `SETTINGS`), `< 720.dp` compact vs `>= 720.dp` expanded, `MiniPlayerBar` bottom padding contract.
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces, `LocalVaultSemanticColors`, `LocalVaultThemeChromeConfig` (`useFrostedChrome`, `reduceMotion`, `highContrast`), `VaultRadii`, `VaultMotion`.
- **Established Screens:** Prompt 1 (`VaultScreen` + `VaultSyncSheet`), Prompt 2 (`PlaylistDetailView` + `ManualReplacementSheet` + `LocalRemovalConfirmDialog`), Prompt 3 (`ExploreScreen`).
- **Shared State & Actions:** `VaultUiState` (`exploreQuery`, `exploreResults`, `isSearchingExplore`, `exploreError`), `PlayerUiState.currentItem?.videoId`, `VaultShellActions` (`onUpdateExploreQuery`, `onSearchExplore`, `onPlayRemoteTrack`).
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files.

## 6. Change Boundary

- **Adds / Updates in This Step:** Decomposed `ExploreScreen.kt`, `ExploreHeaderAndStates.kt`, `ExploreRemoteTrackRow.kt`, and synthetic Explore preview fixtures.
- **May Change Shared Decisions:** None. Do NOT add unrequested filters, genre carousels, or playlist-import mutations to Explore without backend contract updates.
