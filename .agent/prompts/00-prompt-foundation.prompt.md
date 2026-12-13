# Prompt 0 — Foundation (`ytm-vault`)

`Composition: Purpose=product-customer (confirmed); Style=design-system-tactile (Compose OKLCH mapping); Stack=ytm-vault KMP Compose Multiplatform (cmp-tablyn-stack + compose-dev guardrails); Output=application-ready`

---

## 1. Product Identity, Users & Voice (Confirmed Evidence)

- **Product:** **ytm-vault** — a personal, local-first, offline-resilient YouTube Music vault, audio player, and listening-analytics client running on Android (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`) and Desktop JVM `21` (Linux / Windows) via Kotlin Multiplatform + Compose Multiplatform.
- **Intended Users:** Personal music collectors who want permanent local `.opus`/`.m4a` ownership of YouTube Music playlists, automatic protection against upstream track removals ("tombstones" + auto-heal/manual replacement), synchronized lyrics, cross-device LAN Wi-Fi P2P vault sync, Last.fm / ListenBrainz scrobbling, and 100% offline listening analytics.
- **Core Jobs:**
  1. Browse, search, and play locally vaulted playlists and tracks offline-first (`LOCAL_VAULT`), seamlessly falling back to upstream streaming (`STREAM`) when un-downloaded.
  2. Perform additive, non-destructive playlist sync (`ImmutableSyncEngine`) from authenticated YouTube Music account playlists or manual playlist URLs/browse IDs—never silently deleting tracks removed upstream.
  3. Inspect tombstoned tracks (`UNAVAILABLE_ON_YT`) and recover them via Auto-Heal or Manual Replacement, or explicitly remove tracks locally with confirmation.
  4. Search YouTube Music remotely (`Explore`) to stream tracks immediately.
  5. Control playback via a persistent docked Mini-Player and expandable Full Player overlay with synchronized/plain lyrics (`LRCLIB` + SQLite cache) and Up Next queue management.
  6. Review offline listening analytics (`Insights`: comparative deltas, streaks, listening clock, fingerprint, decades/genres, top rankings, recent plays ledger, and weekly/monthly periodic reports).
  7. Customize appearance (18 tactile OKLCH palettes, 7 accents, accessibility toggles), playback preferences, background automation schedules, connected accounts (YouTube Music, Last.fm, ListenBrainz), and advanced vault maintenance (Health, Download Queue, Wi-Fi P2P Sync, Portability Export/Import, Diagnostics).
- **Terminology & Voice:** Calm, archival, precision-crafted personal-music copy. Use domain-accurate terms (`Vaulted`, `Tombstoned`, `Queued`, `Stream`, `Additive Sync`, `Auto-Heal`, `Wi-Fi P2P`, `Portability`) while avoiding noisy internal SRE jargon on primary listener surfaces. Never invent backend routes, mutations, or permissions beyond verified contracts in `.agent/NOTES.md` and `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/ScreenActions.kt`.

---

## 2. Adaptive Navigation Shell & Overlay Policy (Axis 1 — Confirmed)

- **Profile:** `product-customer` adaptive shell matching `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/YtmVaultApp.kt` and `ui/shell/VaultShellLayouts.kt`.
- **Breakpoint:** Compact `< 720.dp` vs. Expanded `>= 720.dp` (when refactoring to Material 3 Adaptive, prefer `currentWindowAdaptiveInfo().windowSizeClass` over raw `Configuration.screenWidthDp` while keeping KMP `commonMain` compatibility).
- **Top-Level Destinations (`VaultDestination`):**
  - Primary navigation destinations: `LIBRARY` ("Library"), `EXPLORE` ("Explore"), `INSIGHTS` ("Insights").
  - Secondary utility destination: `SETTINGS` ("Settings", which also opens `VaultAdvancedHubScreen` when `uiState.isVaultAdvancedHubOpen == true`).
- **Compact Shell (`< 720.dp`):**
  - Top frosted app bar (`VaultFrostedChrome(bottomBorder = true)` + `statusBarsPadding()`): brand mark (`VaultIconGlyph.VAULT`), title `ytm-vault`, dynamic subtitle (active destination label or `"Vault & Advanced"`), and trailing action cluster (`>= 48.dp` targets): a compact **Activity / Downloads & Sync** icon button (showing subtle active badge when downloads or P2P sync are running) and a **Settings** `IconButton`.
  - Persistent bottom stack: floating frosted `MiniPlayerBar` (shown only when `playerState.currentItem != null`) above a frosted `NavigationBar` (`VaultFrostedChrome(topBorder = true)` + `navigationBarsPadding()`) containing the 3 `primaryDestinations`.
  - Pass dynamic `bottomPadding` to scrollable content (`172.dp` when `MiniPlayerBar` is visible, `96.dp` otherwise) so list bottoms never clip behind chrome.
- **Expanded Shell (`>= 720.dp`):**
  - **3-Region Desktop Layout + Persistent Bottom Player Bar:**
    1. **Left Sidebar (`240.dp`, `surfaceContainerLow`):** `VaultIconGlyph.VAULT` + `ytm-vault` header, the 3 `primaryDestinations` (`Library`, `Explore`, `Insights`), a **Pinned Playlists** quick-access list (small square thumbnails + titles), flexible spacer, a compact live **Sync / Downloads status pill** (e.g., `"Syncing • 2 downloads"` or `"Vault Ready"`, opening the quick Queue / Wi-Fi Sync sheet), and bottom-anchored **Settings** item, separated from center content by a `chrome.borderWidth` vertical hairline (`outlineVariant`).
    2. **Center Content Pane (`weight(1f)`):** Primary destination view with `bottomPadding` (`24.dp`) above the docked player bar.
    3. **Docked Right Side Panel (collapsible, `320.dp`–`360.dp`, `surfaceContainer`):** Shown when `playerState.currentItem != null` and panel is open; hosts a 2-tab **Lyrics** / **Up Next** switcher (`LyricsPanel` & `UpNextQueuePanel`) separated by a `chrome.borderWidth` vertical hairline.
    4. **Persistent Full-Width Bottom Player Bar (`~76.dp`, `VaultFrostedChrome(topBorder = true)`):** Docked across the full bottom width whenever `playerState.currentItem != null` (artwork + track/artist on left, centered transport + scrubbable progress bar + tabular timestamps, and right-side Lyrics/Queue panel toggles).
- **Layout-Neutral Token & Overlay Decoupling Rule (MANDATORY):**
  - Apply `surfaceContainerLow` to the recessed Expanded Left Sidebar and `surfaceContainer` to the docked Right Side Panel and grouped cards—never nest cards inside cards (`VaultCard` inside `VaultCard`), and use clean, borderless dense rows for tracklists.
  - Use modal overlays/sheets ONLY for the verified workflows:
    1. `FullPlayerSheet` (full-screen animated overlay on Compact, or optional focused stage on Expanded, toggled by `uiState.isFullPlayerOpen`).
    2. `VaultSyncSheet` (adaptive `ModalBottomSheet` compact / `AlertDialog` expanded).
    3. `QuickActivitySheet` (quick Download Queue & Wi-Fi P2P Sync sheet triggered from the top-bar/sidebar status indicator).
    4. `ManualReplacementSheet` (adaptive `ModalBottomSheet` / `AlertDialog`).
    5. `LocalRemovalConfirmDialog` (`AlertDialog` destructive confirmation).
    6. `PaletteBrowserSheet` (adaptive modal sheet for 18 palettes).
    7. `YouTubeLoginDialog` (platform WebView/cookie auth dialog).
    8. `PortabilityModalSheet` (export/import modal sheet).

---

## 3. Visual Language, OKLCH Tokens & Motion Contract (Axis 2 — `design-system-tactile`)

Define all visual tokens exclusively under `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/theme/` (`Color.kt`, `Palettes.kt`, `Theme.kt`, `Type.kt`, `Shape.kt`, `Motion.kt`).

- **Pure-Kotlin OKLCH Color Math (`theme/Color.kt`):**
  - Convert polar OKLCH `(l, c, hDeg, alpha)` to `ColorSpaces.Oklab` using `kotlin.math.PI / 180.0` (NEVER `java.lang.Math.toRadians` in `commonMain`) and convert to `ColorSpaces.Srgb`.
  - Disable Android `dynamicColor` while the tactile OKLCH system is active.
  - **4-Tier Surface Ladder → Material 3 `ColorScheme`:**
    - `--sidebar` (recessed rail) → `surfaceContainerLow`
    - `--canvas` (primary page canvas) → `background`, `surface`
    - `--surface` (cards, inputs, secondary surfaces) → `surfaceContainer`
    - `--surface-raised` (elevated popovers, active chips, raised controls) → `surfaceContainerHigh`, `surfaceContainerHighest`
    - `--ink` → `onBackground`, `onSurface`
    - `--muted` → `onSurfaceVariant`
    - `--button-bg` / `--button-ink` → `primary` / `onPrimary`
    - `--selected` → `secondaryContainer`
    - `--line` / `--line-strong` → `outlineVariant` / `outline`
    - `--danger` / `--danger-ink` / `--danger-soft` → `error` / `onError` / `errorContainer`
- **18 Palettes & 7 Decoupled Brand Accents:**
  - `VaultPalette`: `TABLYN`, `NORD`, `DRACULA`, `CATPPUCCIN`, `SOLARIZED`, `GRUVBOX`, `TOKYONIGHT`, `ONEDARK`, `GITHUB`, `ROSEPINE`, `KANAGAWA`, `EVERFOREST`, `FLEXOKI`, `AYU`, `MONOKAI`, `PAPER`, `CONTRAST` (WCAG AAA `>= 7:1`), `COLORBLIND` (Okabe-Ito safe hues).
  - `VaultBrandAccent`: `NEUTRAL`, `BLUE`, `EMERALD` (default), `VIOLET`, `AMBER`, `ROSE`, `TEAL`.
  - `VaultColorSchemeMode`: `SYSTEM`, `DARK`, `LIGHT`.
- **Extended Semantic & Chrome Locals:**
  - `LocalVaultSemanticColors` (`VaultSemanticColors`): `hover`, `selected`, `subtle`, `vaulted` / `vaultedContainer`, `tombstoned` / `tombstonedContainer`, `queued` / `queuedContainer`, `info` / `infoContainer`.
  - `LocalVaultThemeChromeConfig` (`VaultThemeChromeConfig`): `isDark`, `solidSurfaces`, `highContrast`, `reduceMotion`, `compactDensity`, `artworkCornerStyle` (`ROUNDED` | `SOFT`), derived `borderWidth` (`2.dp` in high-contrast, `1.dp` default) and `useFrostedChrome` (`!solidSurfaces && !highContrast`).
- **Translucent Chrome & Solid Fallback:**
  - Frosted bars (`VaultFrostedChrome` powered by `dev.chrisbanes.haze`) MUST fall back to an opaque `MaterialTheme.colorScheme.background` / `surfaceContainer` surface with zero blur whenever `!chrome.useFrostedChrome` (`solidSurfaces == true || highContrast == true`).
  - Dialogs, modal sheets, and popovers remain opaque (`surfaceContainer` / `surfaceContainerHigh`) for legibility.
- **Typography, Grid & Nested Radii:**
  - Fonts (`theme/Type.kt`): `Plus Jakarta Sans` (`vaultSansFontFamily()`) for UI copy and `JetBrains Mono` (`vaultMonoFontFamily()`) for labels, badges, durations, and numeric metrics (`vaultMetricNumberStyle()`).
  - Tabular numerics (`fontFeatureSettings = "tnum"`) REQUIRED on all durations, play counts, percentages, timestamps, and queue counters.
  - **4/8dp Spacing Grid:** Use multiples of `4.dp` (`4.dp`, `8.dp`, `12.dp`, `16.dp`, `24.dp`, `32.dp`, `48.dp`). Zero arbitrary values (`7.dp`, `11.dp`, `13.dp`).
  - **Nested Radii (`outer = inner + padding`):** `VaultRadii` (`Hairline = 2.dp`, `Small = 8.dp`, `Medium = 12.dp`, `Large = 14.dp`, `Sheet = 18.dp`).
- **Motion Decision Gate (`theme/Motion.kt`):**
  - **Step 1 (Frequency Gate):** Never animate 100+/day rapid actions (e.g., instant tab/filter selection, keyboard enter). Keep frequent presses/toggles `<= 150ms` (`DURATION_QUICK = 120`, `DURATION_FAST = 150`). Standard dialogs/sheets `220ms` (`DURATION_BASE`), Full Player sheet `360ms` (`DURATION_SLOW`).
  - **Curves:** `TablynEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`, `TablynEaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)`, `TablynEaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)`, `TablynSpring = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)`.
  - **GPU-Only & Never-Ship Rules:** Animate ONLY `Modifier.graphicsLayer { }` properties (`alpha`, `scaleX/Y`, `translationX/Y`) and color. NEVER animate `width`/`height`/`padding` directly, NEVER start entrances at `scale(0f)` (use `0.95f` + `fadeIn`), NEVER use bare `ease-in`, and ALWAYS honor `chrome.reduceMotion` by swapping slides/scales for short opacity fades (`fadeIn(tween(150))` / `fadeOut(tween(120))`) and instant `scrollToItem`.
  - **Tactile Press Feedback:** Every clickable card/button provides Material 3 ripple or `vaultTactilePress` (`0.97f` scale over `120ms`).

---

## 4. Stack & Architecture Guardrails (Axis 3 — `cmp-tablyn-stack` + `compose-dev`)

- **Targets & Versions:** Kotlin `2.5.0`, Compose Multiplatform `1.11.1`, Material 3 `1.9.0`, Android (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`), Desktop JVM `21`.
- **Approved Libraries:** Koin (`koinInject` / `getKoin`), SQLDelight (`WAL + FTS5 + BEGIN IMMEDIATE`), Ktor Client `3.5.3`, Coil 3 (`coil-compose` + `coil-network-ktor3`), Media3 `1.10.0` (Android) / `mpv` IPC (Desktop), Haze (`dev.chrisbanes.haze`), `kotlinx.collections.immutable` (`ImmutableList`, `PersistentList`), Compose Multiplatform Resources (`Res.string.*`, `Res.font.*`, `Res.drawable.*`), authorial geometric Canvas icons (`VaultIcon` / `VaultIconGlyph`).
- **Prohibited Packages & Patterns:**
  - MUST NOT add Hilt, Dagger, Room, XML Views, `Fragment`, `Volley`, `HttpURLConnection`, or `material-icons-extended`.
  - MUST NOT use `collectAsState()`. ALWAYS collect `StateFlow` via `collectAsStateWithLifecycle()`.
  - MUST NOT use inline `Color(0xFF...)` outside `theme/` or inline `TextStyle(fontSize = ...)` outside `theme/Type.kt`.
  - MUST NOT use `mutableStateOf` + `LaunchedEffect` to compute derived values; compute inline, via `remember(key)`, or `derivedStateOf` only when input changes faster than output.
  - MUST NOT use `Modifier.composed {}` for new custom modifiers; implement `Modifier.Node` + `ModifierNodeElement`.
  - MUST NOT pass `VaultViewModel` or `PlayerController` into child Composables; follow **Route (stateful)** → **Screen (stateless)** with `@Immutable` state snapshots and grouped callback lambdas (`ScreenActions.kt`).
  - MUST NOT reference JVM-only APIs (`java.io.File`, `java.lang.Math.*`) in `commonMain`.
- **Decomposition & Ergonomics:**
  - Every public/internal `@Composable` MUST accept `modifier: Modifier = Modifier` as its first optional parameter after required parameters.
  - Keep Composable files targeted at `100–200` lines and strictly `<= 300` lines; extract widgets to `ui/components/` or sibling files.
  - Every visual Composable MUST have at least one `@Preview` (use `@PreviewLightDark` where supported in Android preview source sets or light/dark preview pairs in `commonMain`).
  - Interactive targets MUST be at least `48.dp × 48.dp` (`defaultMinSize(48.dp, 48.dp)` or `minimumInteractiveComponentSize()`).
  - Edge-to-edge & back: `MainActivity` calls `enableEdgeToEdge()` before `setContent`, `AndroidManifest.xml` declares `android:enableOnBackInvokedCallback="true"`, screens consume insets via `Scaffold` / `statusBarsPadding()` / `navigationBarsPadding()` / `safeDrawingPadding()`, and overlays/sub-views intercept back via `PlatformBackHandler`.
  - Accessibility: `contentDescription = null` on decorative icons, `stringResource(Res.string.*)` on meaningful icons, `Modifier.semantics(mergeDescendants = true) {}` on compound list rows, `LiveRegionMode.Polite` on dynamic status/error banners.
- **Verification Gates:**
  - `./gradlew allTests --console=plain --quiet`
  - `./gradlew ktlintCheck detekt --console=plain --quiet`
  - `./gradlew :composeApp:assembleDebug :composeApp:createDistributable --console=plain --quiet`
  - Zero `collectAsState()`, zero inline `Color(0x` outside `theme/`, zero `material-icons-extended`.

---

## 5. Shared Entities, State & Hoisted Actions (Confirmed Evidence)

All screens read immutable state from `VaultUiState`, `PlayerUiState`, and `VaultThemePreferences`, and emit callbacks through `VaultShellActions` (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/VaultViewModel.kt`, `ScreenActions.kt`, `player/PlayerController.kt`, `shared/src/commonMain/kotlin/dev/yesandbox/ytmvault/domain/VaultModels.kt`):

- **Core Domain Entities:**
  - `Playlist(id, ytBrowseId, title, description, coverLocalPath, syncMode: SyncMode[MANUAL|AUTO_OFFLINE], autoHealEnabled, lastSyncedAt, createdAt, updatedAt)`
  - `Track(videoId, replacementVideoId, title, artists: ImmutableList<String>, album, durationSec, thumbnailUrl, remoteStatus: RemoteStatus[AVAILABLE|UNAVAILABLE_ON_YT|REPLACED], localAudioPath, localCoverPath, audioCodec, bitrateKbps, fileSha256, downloadedAt, releaseYear, genre, isrc, mbid, hdCoverUrl, metadataEnrichedAt, metadataSource)`
  - `RemoteTrack(videoId, title, artists, album, durationSec, thumbnailUrl)` & `RemoteAccountPlaylist(browseId, title, subtitle, trackCount, thumbnailUrl)`
  - `DownloadJob(id, videoId, status: DownloadStatus[PENDING|RUNNING|DONE|FAILED|PAUSED], priority, attempts, lastError, nextRetryAt, createdAt, updatedAt)`
  - `VaultHealthSummary(totalPlaylists, totalTracks, downloadedTracks, unavailableTracks, pendingJobs, failedJobs, pausedJobs)`
  - `PlayerQueueItem(videoId, title, artist, album, durationSec, localAudioPath, localCoverPath, thumbnailUrl, isTombstoned)` with computed `isVaulted`
  - `PlayerUiState(queue, currentIndex, status: PlaybackStatus[IDLE|BUFFERING|PLAYING|PAUSED|ENDED|ERROR], positionMs, durationMs, repeatMode: RepeatMode[OFF|ALL|ONE], shuffleEnabled, errorMessage, isBackendAvailable)`
  - `LyricsUiState(videoId, status: LyricsLoadStatus[IDLE|LOADING|LOADED|NOT_FOUND|ERROR], lines: ImmutableList<LyricLine>, isSynced, source, errorMessage)`
  - `ListeningSummary`, `PeriodDeltaMetrics`, `DailyPlayBucket`, `ListeningStreaks`, `ListeningClock`, `DiscoveryMetrics`, `GenreStat`, `DecadeStat`, `ListeningFingerprint`, `ArtistPlayStat`, `TrackPlayStat`, `AlbumPlayStat`, `ListeningEvent`, `PeriodicReport`
  - `AutomationRules`, `VaultUserPreferences`, `VaultThemePreferences`
- **Shared Reusable Primitives (`ui/components/`):**
  - `VaultCard`, `VaultFrostedChrome`, `VaultPrimaryButton`, `VaultSecondaryButton`, `VaultSectionChip`, `VaultStatusBadge` (`VaultBadgeTone`: `VAULTED`, `TOMBSTONED`, `QUEUED`, `INFO`, `NEUTRAL`), `VaultEmptyStateCard`, `VaultFeedbackBanner`, `VaultSkeletonRow`, `TrackArtworkThumb`, `VaultTrackRow`, `VaultIcon` (`VaultIconGlyph`).

---

## 6. Explicit Boundaries & Fixture Discipline

- **Synthetic Mock Data Only:** Place any `@Preview` or UI test fixture data in dedicated files outside production screen Composables (e.g., `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/fixtures/VaultPreviewFixtures.kt`). NEVER embed real YouTube cookies (`SAPISID`, `SID`), Last.fm API secrets/session keys, ListenBrainz tokens, real LAN IPs, or personal PII.
- **Unsupported / Out-of-Scope Features (Do NOT invent):**
  - No multi-user RBAC, cloud account sync server, or social feed.
  - No inline Spotify OAuth UI screen unless explicitly requested (backend `SpotifyPlaylistImporter` exists in `shared/`, but no UI route is wired yet—mark as `[Unresolved]` rather than fabricating UI).
  - No iOS target specifics (`iOS` is deliberately deferred per `.agent/NOTES.md`).
  - No custom equalizer/DSP audio effects panel (not present in `AudioPlayer` contract).
- **Known Technical Constraints to Respect:**
  - `ExploreScreen` and `VaultShellLayouts` currently use `720.dp` width threshold; keep responsive parity and avoid hardcoding device types.
  - Existing files over 300 lines (e.g., `ExploreScreen.kt`, `InsightsScreen.kt`, `SettingsScreen.kt`, `FullPlayerSheet.kt`) MUST be decomposed when regenerated or refactored so every new/updated Composable file stays `<= 300` lines.
