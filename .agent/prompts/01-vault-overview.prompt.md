# Prompt 1 — Entry Screen: Vault Overview, Health Summary & FTS5 Search (`VaultDestination.VAULT`)

Implement the **Vault** entry screen (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/VaultScreen.kt` + split helpers `<= 250` lines each) as the primary user workflow of **ytm-vault**.

## 1. Screen Identity & Verified Bindings

- **Destination:** `VaultDestination.VAULT` (root entry tab).
- **User Goal:** Browse permanent offline playlists, inspect vault health at a glance, search local tracks via SQLite FTS5, trigger additive YouTube playlist sync, and spot/recover tombstoned tracks.
- **State Inputs (`VaultUiState`):** `health`, `playlists`, `selectedPlaylist`, `selectedPlaylistTracks`, `unavailableTracks`, `isHealingTracks`, `vaultSearchQuery`, `vaultSearchResults`, `isSyncingPlaylist`, `vaultStatusMessage`.
- **Action Callbacks (`VaultScreenActions`):** `onSearchQueryChange`, `onSyncPlaylist`, `onDismissStatus`, `onOpenPlaylist`, `onClosePlaylist`, `onPlayTracks`, `onEnqueueDownload`, `onHealAllUnavailable` (plus pass-through to Playlist Detail).

## 2. Layout Regions & Primary/Secondary Actions

1. **Top Action & Search Area:**
   - Instant local FTS5 search field (`vaultSearchQuery` -> `onSearchQueryChange`) with clear button when non-empty.
   - Primary CTA button **"Sync Playlist"** that opens a contextual **Sync Playlist Modal Sheet / Dialog** (input for YouTube playlist URL or browse ID, helper text explaining additive tombstone-first sync, `isSyncingPlaylist` progress state, and submit calling `onSyncPlaylist`).
2. **Dismissible Status Banner:**
   - Shown when `vaultStatusMessage != null` with `LiveRegionMode.Polite` semantics and `Dismiss` action (`onDismissStatus`).
3. **Compact Vault Health Strip (Tablyn `surfaceContainer` card with crisp ring border):**
   - Headline progress pill: `"${health.downloadedTracks}/${health.totalTracks} OFFLINE"` using `vaulted`/`vaultedContainer` tokens and `tnum` typography, plus thin progress bar.
   - 4 tabular metrics: `Playlists` (`totalPlaylists`), `Vaulted` (`downloadedTracks`), `Queued` (`pendingJobs`), `Tombstoned` (`unavailableTracks`).
   - **Conditional Tombstone Recovery Callout:** When `unavailableTracks.isNotEmpty()`, show a calm subtle callout row inside/below the health card with count and a secondary **"Auto-Heal All"** action (`onHealAllUnavailable`, disabled while `isHealingTracks`).
4. **Main Content Area:**
   - **When `vaultSearchQuery.isNotBlank()`:** Section header `"Search Results (${vaultSearchResults.size})"` and `LazyColumn` of `VaultTrackRow` items (`key = { _, t -> "search_${t.videoId}" }`, `contentType = { _, _ -> "track_row" }`), tapping plays the result list at index (`onPlayTracks`), trailing download button queues offline download (`onEnqueueDownload`) if not vaulted.
   - **When `vaultSearchQuery.isBlank()`:** Section header `"Playlists (${playlists.size})"` and responsive playlist list (1 column on compact `< 720.dp`; 2-column grid or left master list on expanded `>= 720.dp`). Each `PlaylistCard` shows cover artwork (`coverLocalPath` fallback monogram via `TrackArtworkThumb`), title, description (or `"Immutable offline snapshot"`), `syncMode` badge (`AUTO_OFFLINE` vs `MANUAL`), `autoHealEnabled` indicator, and `lastSyncedAt` short date.

## 3. Applicable States

- **Empty Vault (`playlists.isEmpty()` & blank search):** Welcoming `VaultEmptyStateCard` explaining immutable local archiving with a direct **"Sync First Playlist"** primary CTA opening the Sync modal sheet.
- **Empty Search (`vaultSearchQuery.isNotBlank()` & `vaultSearchResults.isEmpty()`):** Clear no-matches card with `"Clear search"` secondary action.
- **Syncing (`isSyncingPlaylist == true`):** Inline indicator inside Sync sheet/button; disables duplicate submit without blocking navigation.
- **Healing (`isHealingTracks == true`):** Busy state on Auto-Heal CTA.
- **Populated / Tombstoned:** Standard library + tombstone callout when `unavailableTracks.isNotEmpty()`.

## 4. Responsive & Accessibility Behavior

- **Compact (`< 720.dp`):** When `selectedPlaylist != null`, transition cleanly to `PlaylistDetailContent` (implemented in Prompt 2); add bottom content padding so the last item clears the docked `MiniPlayerBar` + frosted `NavigationBar`.
- **Expanded (`>= 720.dp`):** Master-detail split (`40%` Vault overview / playlist rail on the left, `60%` `PlaylistDetailContent` on the right; when `selectedPlaylist == null`, show a quiet selection prompt or first-playlist hint on the right pane).
- Merge semantics on `PlaylistCard` and metric cells; `48.dp` min touch targets on all buttons.
- Add `@Preview` entries in `VaultPreviewFixtures.kt` covering Populated (with vaulted + tombstoned tracks), Search Results, and Empty Vault states using synthetic track/playlist names only.

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell (`VAULT`, `EXPLORE`, `QUEUE`, `INSIGHTS`, `SETTINGS`), `720.dp` breakpoint, frosted Haze chrome with solid/high-contrast fallback.
- **Theme & Tokens:** `VaultTheme` (`VaultThemePreferences`: 18 OKLCH palettes, 7 brand accents, solid/high-contrast toggles), `LocalVaultSemanticColors`, `VaultTypography` (`tnum`), `VaultShapes`, `Motion.kt`.
- **Shared Components:** `VaultIcons`, `VaultSurfacePrimitives`, `VaultTrackRow`, `VaultStatusBadge`, `TrackArtworkThumb`, `VaultEmptyStateCard`, `VaultFeedbackBanner`.
- **Implemented Screens:** Prompt 0 Foundation + Prompt 1 Vault Overview & Sync Modal Sheet.

## Change Boundary

- **Adds / Updates:** `VaultScreen.kt`, `VaultSyncSheet.kt` (if extracted to stay `<= 250` lines), Vault preview fixtures.
- **Locked Shared Decisions:** Do NOT alter `VaultDestination`, `VaultViewModel` public APIs, `VaultTheme` token roles, or `YtmVaultApp` navigation structure.
