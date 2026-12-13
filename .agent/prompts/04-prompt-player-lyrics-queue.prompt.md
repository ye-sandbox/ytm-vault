# Prompt 4 — Mini-Player & Full Player Overlay (Stage, Lyrics & Up Next Queue)

## 1. Screen Identity & Evidence

- **Screen Name:** Persistent Mini-Player (`MiniPlayerBar`) + Full Player Overlay (`FullPlayerSheet`, `FullPlayerStage`, `FullPlayerControls`, `FullPlayerChrome`, `LyricsPanel`, `UpNextQueuePanel`).
- **Route / Navigation Entry:**
  - **Compact (`< 720.dp`):** `MiniPlayerBar` persistently docked above `NavigationBar` whenever `playerState.currentItem != null`; tapping opens `FullPlayerSheet` (`actions.onSetFullPlayerOpen(true)`), dismissed via close chevron or `PlatformBackHandler`.
  - **Expanded (`>= 720.dp`):** **Persistent Full-Width Bottom Player Bar** (`ExpandedPlayerBar`) docked across the bottom of the shell whenever `playerState.currentItem != null`, paired with a **collapsible docked Right Side Panel** hosting **Lyrics** and **Up Next** tabs directly inside the shell (no modal overlay required for lyrics/queue on desktop; `FullPlayerSheet` remains available if focused stage mode is requested).
- **User Goal:** Monitor and control active playback from anywhere in the app, expand into a focused player stage with artwork, source status (`Vaulted` vs `Stream`), scrubbable seekbar, transport controls (shuffle, previous, play/pause, next, repeat `OFF`/`ALL`/`ONE`), follow tap-to-seek synchronized lyrics (`LRCLIB` + SQLite cache), and jump to tracks in the Up Next queue.
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/MiniPlayerBar.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/FullPlayerSheet.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/FullPlayerStage.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/FullPlayerControls.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/FullPlayerChrome.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/LyricsPanel.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/player/UpNextQueuePanel.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/player/PlayerController.kt` & `AudioPlayer.kt`
- **Relevant Entities:** `PlayerUiState`, `PlayerQueueItem`, `PlaybackStatus`, `RepeatMode`, `LyricsUiState`, `LyricsLoadStatus`, `LyricLine`, `FullPlayerActions`.

---

## 2. Main Regions, Actions & Shell Relationships

### A. Compact Mini-Player (`MiniPlayerBar`) & Expanded Bottom Player Bar (`ExpandedPlayerBar`)
- **Compact (`MiniPlayerBar`):** Floating frosted or solid card (`VaultFrostedChrome` / `surfaceContainer`, `VaultRadii.Medium`) above `NavigationBar` with thin progress strip (`positionMs / durationMs`), `40.dp`–`48.dp` artwork, single-line title + artist, source badge (`Vaulted` / `Stream`), and trailing `>= 48.dp` Play/Pause + Next controls. Tapping body expands `FullPlayerSheet`.
- **Expanded (`ExpandedPlayerBar`):** Full-width docked bar (`~76.dp`, `VaultFrostedChrome(topBorder = true)`) with left artwork + title/artist + source badge, centered transport controls (Shuffle, Prev, emerald Play/Pause circle, Next, Repeat) + scrubbable timeline slider with tabular timestamps, and right-side toggles for the docked **Lyrics** / **Up Next** side panel.

### B. Full Player Overlay (`FullPlayerSheet`)
- Background: `MaterialTheme.colorScheme.background` with subtle top vertical primary tint gradient (`0.13f` dark / `0.08f` light) ONLY when `chrome.useFrostedChrome == true` (solid opaque canvas when `solidSurfaces || highContrast`), plus `safeDrawingPadding()`.
- **Header (`FullPlayerHeader`):** Dismiss button (`onClose`, `>= 48.dp`), active source badge (`Vaulted` / `Stream` / `Tombstoned`), and—on compact layouts—trailing toggle chips for **Lyrics** (`LyricsToggleChip`) and **Queue (N)** (`QueueToggleChip`, shown on short viewports `< 680.dp` or when Queue pane is open).
- **Stage (`PlayerStageContent` + `FullPlayerControls`):**
  - Square artwork hero respecting `chrome.artworkCornerStyle` (`ROUNDED` vs `SOFT`), responsive sizing (`148–280.dp`).
  - Track title, artist, optional album label, and inline error banner (`resolvedError`) when `playerState.errorMessage != null` or `!playerState.isBackendAvailable`.
  - Scrubbable timeline slider with tabular elapsed and total duration labels (`fontFeatureSettings = "tnum"`).
  - Primary transport bar (`PlayerTransportBar`): Shuffle toggle, Skip Previous, prominent Play/Pause / Buffering primary action (`>= 56.dp`), Skip Next, Repeat mode cycle (`OFF` → `ALL` → `ONE`).
- **Synchronized Lyrics Panel (`LyricsPanel`):**
  - Header showing `"Lyrics"`, source caption (e.g., `"LRCLIB"`), and `Synced` (`VAULTED` tone) vs `Plain` (`NEUTRAL` tone) status badge.
  - `LazyColumn` of `LyricLineRow` (`>= 48.dp` rows, `key = "${index}_${line.timestampMs ?: -1L}"`): active line highlighted in bold `primary` on soft `primaryContainer` tint; past lines muted (`0.52f`); upcoming lines `onSurfaceVariant`.
  - Auto-scrolls to `(activeIndex - 2).coerceAtLeast(0)` using `animateScrollToItem` (or instant `scrollToItem` when `reducedMotion == true`).
  - Tapping any timestamped lyric line seeks playback directly (`onSeekTo(timestampMs)`).
- **Up Next Queue Panel (`UpNextQueuePanel`):**
  - Header with queue count (`"Up Next (N)"`).
  - `LazyColumn` of `PlayerQueueItem` rows highlighting `currentIndex`; tapping any row jumps playback (`actions.onSelectQueueIndex(index)`).

---

## 3. Applicable States

- **Playback Lifecycle (`PlaybackStatus`) `[Confirmed]`:** `IDLE`, `BUFFERING` (loading indicator on play control), `PLAYING`, `PAUSED`, `ENDED`, `ERROR` (surfaces `errorMessage` banner without collapsing the sheet).
- **Audio Backend Unavailable (`!isBackendAvailable`) `[Confirmed]`:** Surfaces localized `player_backend_unavailable` message cleanly (e.g., missing `mpv` on Desktop) while keeping controls non-crashing.
- **No Active Track (`currentItem == null`) `[Confirmed]`:** `MiniPlayerBar` hidden; if `FullPlayerSheet` is somehow opened with `currentItem == null`, renders `FullPlayerEmptyState` with close CTA.
- **Lyrics Lifecycle (`LyricsLoadStatus`) `[Confirmed]`:**
  - `IDLE` / `LOADING`: centered `CircularProgressIndicator` + loading copy.
  - `NOT_FOUND`: centered empty message + **Retry** button (`actions.onRetryLyrics`).
  - `ERROR`: error message + **Retry** button (`actions.onRetryLyrics`).
  - `LOADED` (synced vs. plain): synced lines are tap-to-seek and auto-follow; plain lines are non-clickable read-only rows without active highlight.
- **Default Lyrics Preference `[Proposal]`:** Initialize compact/expanded active pane to `LYRICS` when `userPreferences.showLyricsByDefault == true` and `currentItem != null` (wire `showLyricsByDefault` from `VaultUserPreferences` into `FullPlayerSheet`).

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): `MiniPlayerBar` + full-screen `FullPlayerSheet` with `CompactPlayerPane` switcher (`STAGE`, `QUEUE`, `LYRICS`). On normal height (`>= 680.dp`), `STAGE` shows artwork + controls above an inline `UpNextQueuePanel`; on short viewports (`< 680.dp`), `STAGE` collapses queue into a full-width `"Up Next (N)"` button; `LYRICS` and `QUEUE` panes keep a persistent compact `PlayerTransportBar` docked at the bottom.
  - Expanded (`>= 720.dp`): Persistent full-width `ExpandedPlayerBar` at the bottom + collapsible docked Right Side Panel (`320.dp`–`360.dp`, `surfaceContainer`) with 2-tab `Lyrics` / `Up Next` switcher directly alongside the main content—no modal needed for everyday listening. Optional `FullPlayerSheet` two-pane stage (`0.55f` / `0.45f`) remains supported when `isFullPlayerOpen == true`.
- **Motion & Tactile Rules:**
  - `fullPlayerEnterTransition` / `fullPlayerExitTransition`: `DURATION_SLOW` (`360ms`) `TablynEaseDrawer` vertical slide (`it / 5`) + `fadeIn`/`fadeOut`; in `reducedMotion`, opacity-only fade (`150ms` in / `120ms` out).
  - Transport controls use `vaultTactilePress` (`0.97f`, `120ms`); seeking slider updates position smoothly without triggering full-screen recomposition (isolate time/seekbar reads in `FullPlayerControls`).
- **Accessibility:**
  - Every transport button, lyric line, queue item, and pane chip is `>= 48.dp` and carries localized `contentDescription`.
  - Playback error banner uses `LiveRegionMode.Polite`.
  - Elapsed/remaining timestamps use `fontFeatureSettings = "tnum"` so digits never jitter while counting.
- **Architecture & File Boundaries:**
  - Decompose `FullPlayerSheet.kt` (currently ~421 lines) so every player file (`FullPlayerSheet.kt`, `FullPlayerCompactLayout.kt`, `FullPlayerExpandedLayout.kt`, `FullPlayerStage.kt`, `FullPlayerControls.kt`, `FullPlayerChrome.kt`, `LyricsPanel.kt`, `UpNextQueuePanel.kt`, `MiniPlayerBar.kt`) stays `<= 300` lines.
  - Provide synthetic `@Preview` states in `ui/fixtures/PlayerPreviewFixtures.kt` (playing vaulted track, buffering stream, backend-unavailable error, synced lyrics, plain lyrics, lyrics not found).

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell; `MiniPlayerBar` docked in shell; `FullPlayerSheet` full-screen overlay above shell with `PlatformBackHandler`.
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces, `LocalVaultSemanticColors`, `LocalVaultThemeChromeConfig` (`useFrostedChrome`, `reduceMotion`, `artworkCornerStyle`), `VaultRadii`, `VaultMotion`.
- **Established Screens:** Prompts 1–3 (`VaultScreen`, `PlaylistDetailView`, `ExploreScreen`) + Prompt 4 (`MiniPlayerBar`, `FullPlayerSheet`, `LyricsPanel`, `UpNextQueuePanel`).
- **Shared State & Actions:** `PlayerUiState`, `LyricsUiState`, `FullPlayerActions`, `VaultShellActions.onSetFullPlayerOpen`.
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files.

## 6. Change Boundary

- **Adds / Updates in This Step:** `MiniPlayerBar`, decomposed `FullPlayerSheet` layouts, `FullPlayerStage`, `FullPlayerControls`, `FullPlayerChrome`, `LyricsPanel`, `UpNextQueuePanel`, and synthetic player/lyrics preview fixtures.
- **May Change Shared Decisions:** Optional parameter `defaultToLyrics: Boolean = false` on `FullPlayerSheet` (derived from existing `VaultUserPreferences.showLyricsByDefault`)—do not alter `PlayerController` or `AudioPlayer` contracts.
