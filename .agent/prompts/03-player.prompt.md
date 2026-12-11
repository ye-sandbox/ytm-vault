# Prompt 3 — Persistent Mini-Player & Full Player Experience (`MiniPlayerBar` & `FullPlayerSheet`)

Refactor the audio playback surfaces (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/MiniPlayerBar.kt` and `FullPlayerSheet.kt`, splitting `UpNextQueueList` if needed to stay `<= 250` lines per file) with Tablyn tactile polish and Haze translucent chrome.

## 1. Screen Identity & Verified Bindings

- **Entries:**
  - `MiniPlayerBar`: Persistently docked whenever `playerState.currentItem != null` (above `NavigationBar` on compact; at bottom of main workspace on expanded).
  - `FullPlayerSheet`: Full-screen modal overlay when `uiState.isFullPlayerOpen == true` (closed via `actions.onClose`).
- **User Goal:** Control playback with one-thumb ergonomics, scrub accurately with tabular timestamps, inspect offline vs. stream provenance, toggle shuffle/repeat, and jump within the `Up Next` queue.
- **State Inputs (`PlayerUiState`):** `queue`, `currentIndex`, `currentItem`, `status` (`IDLE`, `BUFFERING`, `PLAYING`, `PAUSED`, `ENDED`, `ERROR`), `positionMs`, `durationMs`, `repeatMode` (`OFF`, `ALL`, `ONE`), `shuffleEnabled`, `errorMessage`, `isBackendAvailable`, `hasPrevious`, `hasNext`.
- **Action Callbacks (`FullPlayerActions` + Mini-Player hooks):** `onClose`, `onTogglePlayPause`, `onSeekTo`, `onSkipPrevious`, `onSkipNext`, `onCycleRepeat`, `onToggleShuffle`, `onSelectQueueIndex`, `onSetFullPlayerOpen(true)`.

## 2. Layout Regions & Interactions

1. **Docked Frosted `MiniPlayerBar`:**
   - Floating rounded container (`VaultShapes.large`, nested inner padding -> inner artwork `VaultShapes.small` per `outer = inner + padding`).
   - Frosted Haze surface (`hazeEffect` over shell `hazeSource`) with solid `surfaceContainerHigh` fallback when `solidSurfaces || highContrast`, framed by Tablyn crisp ring border.
   - Left: `44.dp` `TrackArtworkThumb`; Center: 1-line title, 1-line artist + `"Vaulted"`/`"Stream"` provenance (or `errorMessage` in `error` color); Right: `Play`/`Pause` (`48.dp` target, buffering indicator when `PlaybackStatus.BUFFERING`) and `SkipNext` (`48.dp` target).
   - Bottom edge: crisp `2.dp`–`3.dp` linear progress indicator (`positionMs / durationMs`).
   - Entire bar taps to open `FullPlayerSheet` (with subtle `0.985f` tactile press feedback over `120ms`).
2. **`FullPlayerSheet`:**
   - **Header:** Dismiss button (`ChevronBack`/`Close`, `48.dp` target) + provenance pill (`OFFLINE VAULT` in `vaulted` tokens, `STREAM` in `surfaceContainerHigh`, plus `TOMBSTONED` badge if `active.isTombstoned`).
   - **Artwork & Metadata Stage:** Large rounded artwork (`220.dp`–`280.dp` clamped to viewport height), track title (`headlineMedium`, max 2 lines), `"Artist · Album"` (`bodyLarge`, `onSurfaceVariant`).
   - **Backend / Playback Error Banner:** Shown if `!playerState.isBackendAvailable` (e.g., Desktop `mpv` unavailable warning) or `playerState.errorMessage != null`, with `LiveRegionMode.Polite`.
   - **Interactive Scrubber:** Material 3 `Slider` with smooth local drag preview (avoid jitter by tracking drag fraction locally while dragging, committing on value change/finish to `onSeekTo`) paired with tabular `formatDurationMs(positionMs)` and `formatDurationMs(durationMs)`.
   - **Thumb-First Transport Controls:** `Shuffle` toggle button (accent-tinted container when `shuffleEnabled`), `SkipPrevious` (`52.dp`), prominent tactile circular `Play`/`Pause` button (`64.dp`, shows crisp buffering ring when `BUFFERING`), `SkipNext` (`52.dp`), `Repeat` cycle button (`OFF` / `ALL` / `ONE` with distinct active state & icon).
   - **`Up Next` Queue Panel:** Header `"Up Next (${playerState.queue.size})"` + `LazyColumn` (`key = { i, item -> "${i}_${item.videoId}" }`, `contentType = { _, _ -> "queue_item" }`). Active track row uses Tablyn `selected` surface fill + accent title + `"PLAYING"` tabular badge; tapping any row calls `onSelectQueueIndex(index)`.

## 3. Applicable States

- **Nothing Playing (`currentItem == null`):** `MiniPlayerBar` renders nothing; `FullPlayerSheet` shows quiet `"Nothing playing"` empty state with `"Close"` CTA.
- **`BUFFERING`:** Subtle circular progress ring around/inside Play-Pause button without locking skip or close controls.
- **`ERROR` / `!isBackendAvailable`:** Clear `errorContainer` banner; Play button remains enabled to retry (`togglePlayPause` restarts from `ERROR`).
- **Tactile Motion:** Enter/exit of `FullPlayerSheet` uses `TablynEaseDrawer` (`360ms`) or opacity-only fade in reduced-motion mode; transport press uses `120ms` `TablynEaseOut`.

## 4. Responsive & Accessibility Behavior

- **Compact (`< 720.dp`):** Vertical single-column layout (Artwork + Scrubber + Transport on top, scrollable `Up Next` queue below or toggleable queue section so controls stay reachable without vertical overflow on small screens).
- **Expanded (`>= 720.dp`):** Two-column studio layout inside `FullPlayerSheet`: Left column (`55%`) centered Artwork, Metadata, Scrubber, Transport; Right column (`45%`) dedicated `surfaceContainer` `Up Next` queue panel with hairline divider.
- `LiveRegionMode.Polite` on active track change and error banner; explicit `contentDescription` on all icon-only transport buttons; respect `safeDrawingPadding()`.

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell + `FullPlayerSheet` overlay triggered by `isFullPlayerOpen`.
- **Theme & Tokens:** Full Tablyn OKLCH theme, Haze frosted bar with solid fallback, `Motion.kt` curves.
- **Implemented Screens:** Prompt 0 Foundation, Prompt 1 Vault Overview, Prompt 2 Playlist Detail, Prompt 3 Mini-Player & Full Player.

## Change Boundary

- **Adds / Updates:** `MiniPlayerBar.kt`, `FullPlayerSheet.kt`, `UpNextQueuePanel.kt` (optional split to keep `< 250` lines), player preview fixtures.
- **Locked Shared Decisions:** Do NOT alter `PlayerController`, `PlayerUiState`, or `FullPlayerActions`.
