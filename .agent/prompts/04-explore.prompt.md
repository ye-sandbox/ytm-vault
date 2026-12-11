# Prompt 4 — Explore YouTube Music (`VaultDestination.EXPLORE`)

Refactor the **Explore** screen (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/ExploreScreen.kt`) for fast YouTube Music track discovery and instant streaming via `YouTubeMediaProvider`.

## 1. Screen Identity & Verified Bindings

- **Destination:** `VaultDestination.EXPLORE`.
- **User Goal:** Search YouTube Music songs/artists/albums and stream tracks immediately into the player queue.
- **State Inputs (`VaultUiState`):** `exploreQuery`, `exploreResults: ImmutableList<RemoteTrack>`, `isSearchingExplore`, `exploreError`, plus `activePlayingVideoId` (optional highlight if currently playing).
- **Action Callbacks (`VaultShellActions`):** `onUpdateExploreQuery`, `onSearchExplore`, `onPlayRemoteTrack`.

## 2. Layout Regions & Actions

1. **Sticky / Top Search Header:**
   - Single-line `OutlinedTextField` (`KeyboardOptions(imeAction = ImeAction.Search)`, `KeyboardActions(onSearch = { onSearch() })`) with leading `SearchIcon`, trailing clear action when `exploreQuery.isNotEmpty()`, and primary `"Search"` button (`48.dp` min height, disabled when blank or `isSearchingExplore`).
   - Subtle helper note reminding users that syncing full playlists into permanent offline storage happens via **Vault -> Sync Playlist** (do not invent an "Add to Playlist" mutation since `VaultViewModel` does not expose one).
2. **Error Banner:**
   - When `exploreError != null`, render `errorContainer` banner with `LiveRegionMode.Polite` and a `"Retry"` action calling `onSearchExplore`.
3. **Results List / Grid:**
   - `LazyColumn` (compact `< 720.dp`) or 2-column `LazyVerticalGrid` (expanded `>= 720.dp`), with stable `key = { it.videoId }` and `contentType = { "remote_track" }`.
   - Each `RemoteTrackRow` uses Tablyn `surfaceContainer` card with crisp hairline border: `48.dp` `TrackArtworkThumb` (`thumbnailUrl`), title (`titleMedium`, 1 line), artists + optional album + tabular duration (`formatDurationSec`), subtle `STREAM` badge, and trailing `PlayIcon` (`48.dp` hit target). Tapping the row calls `onPlayRemoteTrack(track)`.

## 3. Applicable States

- **Idle / Initial Empty (`exploreResults.isEmpty()` & `!isSearchingExplore` & `exploreError == null`):** Clean `VaultEmptyStateCard` inviting search across songs, artists, or albums.
- **Loading (`isSearchingExplore == true`):** Render 5–6 `VaultSkeletonRow` placeholders on `surfaceContainer` (gentle shimmer or static subtle pulse honoring reduced motion) while keeping the search bar interactive.
- **Network / Extractor Error (`exploreError != null`):** Error banner with `"Retry"` CTA.
- **Success (`exploreResults.isNotEmpty()`):** Header `"Results (${exploreResults.size})"` (tabular count) + playable result rows.

## 4. Responsive & Accessibility Behavior

- Compact: vertical list with bottom clearance for `MiniPlayerBar` + `NavigationBar`.
- Expanded (`>= 720.dp`): max readable search bar width (`720.dp`) + 2-column result grid.
- Merged row semantics (`"Play <title> by <artist>, <duration>"`); `48.dp` touch targets; keyboard `Enter`/IME `Search` submits immediately.

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell (`VAULT`, `EXPLORE`, `QUEUE`, `INSIGHTS`, `SETTINGS`).
- **Theme & Tokens:** Full Tablyn OKLCH theme, `LocalVaultSemanticColors`, `VaultShapes`, `Motion.kt`.
- **Implemented Screens:** Prompts 0–3 + Prompt 4 Explore.

## Change Boundary

- **Adds / Updates:** `ExploreScreen.kt`, Explore preview fixtures.
- **Locked Shared Decisions:** Do NOT invent unverified mutations (e.g., save-to-playlist or download directly from `RemoteTrack`) unless `VaultViewModel` adds them later.
