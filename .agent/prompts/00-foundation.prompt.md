# Prompt 0 — Foundation: Tablyn OKLCH Theme System, Haze Chrome, Adaptive 5-Tab Shell & Shared Primitives

Composition: Purpose=product-customer (inferred from ADR-001..005 & confirmed); Style=tablyn-design-system (Full Tablyn OKLCH Theme Picker: 4-tier surfaces, 18 palettes, 7 decoupled brand accents, solid & high-contrast toggles); Stack=cmp-tablyn-stack (Kotlin 2.5.0, CMP 1.11.1, Material 3 1.9.0, Koin 4.2.2, SQLDelight 2.4.1, Coil 3.5.0, Haze 1.3.1, Media3 1.10.0 / Desktop mpv); Output=application-ready implementation

You are refactoring the UI foundation of **ytm-vault** in `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/` against the existing backend and ViewModel contracts. Do NOT modify `shared/` domain/persistence contracts unless an explicit proposal below is approved.

## 1. Product Identity, Voice & Domain Terminology

- **Product:** `ytm-vault` — a personal-use, offline-first YouTube Music vault & cross-platform audio player (Android mobile-first + Desktop JVM Windows/Linux).
- **Intended Users & Core Jobs:** Personal music archivists who want permanent local audio ownership (immutable additive playlist sync, lazy single-concurrency downloads, tombstone preservation + Auto-Heal, portable backup/export, LAN P2P sync, and 100% offline Last.fm-style listening insights).
- **Canonical Terminology:**
  - **Vaulted / Offline:** Track with non-blank `localAudioPath` (self-contained `.opus`/`.m4a`).
  - **Stream:** Track without local file, played on demand via `YouTubeMediaProvider`.
  - **Tombstoned:** Track with `RemoteStatus.UNAVAILABLE_ON_YT` preserved locally rather than deleted.
  - **Auto-Heal:** Metadata-based replacement search (`title + artists + duration ±5s`) or manual replacement binding.
  - **Lazy Queue:** Single-concurrency jittered background downloader (`2–6s` pacing, max 3 retries).
- **Voice:** Crisp, reassuring, music-library focused (zero ops-console jargon; clear ownership badges and calm recovery copy for tombstones).

## 2. Shared Navigation & Responsive Shell (`YtmVaultApp.kt` + `ui/shell/`)

- **Breakpoint:** `COMPACT_WIDTH_THRESHOLD = 720.dp` (via `BoxWithConstraints` or window width in `commonMain`).
- **Destinations (`VaultDestination`):** `VAULT` (entry), `EXPLORE`, `QUEUE`, `INSIGHTS`, `SETTINGS`.
- **Compact Layout (`< 720.dp`):**
  - Frosted `TopAppBar` (Haze `hazeEffect` over `hazeSource` scroll content; solid opaque fallback when `solidSurfaces || highContrast`).
  - Stacked bottom chrome: docked frosted `MiniPlayerBar` (when `playerState.currentItem != null`) directly above a frosted 5-tab `NavigationBar`.
  - Consume system bars cleanly (`enableEdgeToEdge()` is already active in `MainActivity.kt`; consume via `Scaffold` `innerPadding` / `navigationBarsPadding()` / `statusBarsPadding()`).
- **Expanded Desktop/Tablet Layout (`>= 720.dp`):**
  - Recessed left `NavigationRail` (`surfaceContainerLow`, using Tablyn's `--sidebar` surface role) with authorial geometric icons and labels.
  - Primary workspace area supporting a 2-pane split where relevant (e.g., Vault playlist list + Playlist Detail pane; or Queue + LAN P2P side-by-side).
  - Docked `MiniPlayerBar` along the bottom of the workspace pane (clicking opens `FullPlayerSheet` or expands the player pane).
- **Contextual Overlays:** Use Material 3 `ModalBottomSheet` (compact) or centered `AlertDialog`/sheet panel (expanded) ONLY for focused sub-workflows: Sync Playlist, Manual Replacement binding, Portability Export/Import, `FullPlayerSheet`, and existing `expect fun YouTubeLoginDialog`.
- **Axis 2 Layout Decoupling Rule:** Tablyn's `--sidebar` token is a recessed surface color role (`surfaceContainerLow`), NOT a mandate to force a left sidebar on mobile. Tablyn overlay styles (`dialog`/`drawer`) are opt-in and used ONLY for the contextual sheets/dialogs listed above.

## 3. Visual System (`theme/` — Axis 2 `tablyn-design-system` Full Theme Picker)

- **`theme/Color.kt` & `theme/Palettes.kt`:**
  - Keep pure-Kotlin `oklch(l, c, hDeg, alpha)` using `kotlin.math.PI / 180.0` and `ColorSpaces.Oklab` (NEVER `java.lang.Math.toRadians`).
  - Remove legacy raw `Color(0xFF...)` definitions from `Color.kt`; define ALL colors via `oklch(...)` inside `theme/` only.
  - Implement Tablyn's 4-tier surface ladder mapped to Material 3 `ColorScheme`:
    - `--sidebar` -> `surfaceContainerLow`
    - `--canvas` -> `background`, `surface`
    - `--surface` -> `surfaceContainer`
    - `--surface-raised` -> `surfaceContainerHigh`, `surfaceContainerHighest`
    - `--ink` -> `onBackground`, `onSurface`; `--muted` -> `onSurfaceVariant`; `--line` -> `outlineVariant`; `--line-strong` -> `outline`; `--selected` -> `secondaryContainer`; `--danger`/`-ink`/`-soft` -> `error`/`onError`/`errorContainer`.
  - Port Tablyn's **18 palettes** (`VaultPalette`: `TABLYN`, `NORD`, `DRACULA`, `CATPPUCCIN`, `SOLARIZED`, `GRUVBOX`, `TOKYONIGHT`, `ONEDARK`, `GITHUB`, `ROSEPINE`, `KANAGAWA`, `EVERFOREST`, `FLEXOKI`, `AYU`, `MONOKAI`, `PAPER`, `CONTRAST`, `COLORBLIND`, each with dark + light OKLCH definitions) and **7 decoupled brand accents** (`VaultBrandAccent`: `NEUTRAL`, `BLUE`, `EMERALD`, `VIOLET`, `AMBER`, `ROSE`, `TEAL`; default `EMERALD` on `TABLYN` dark/system to preserve ytm-vault's recognizable identity while letting users switch freely).
  - Expose extended semantic roles via `LocalVaultSemanticColors` (`staticCompositionLocalOf`): `hover`, `selected`, `subtle`, `vaulted`, `vaultedContainer`, `tombstoned`, `tombstonedContainer`, `queued`, `queuedContainer`, `info`, `infoContainer`.
  - Support `highContrast = true` (forces WCAG AAA `CONTRAST` contrast tokens, `2.dp` hairline borders, and disables Haze translucency) and `solidSurfaces = true` (disables Haze blur across all chrome).
- **`theme/Theme.kt`:**
  - `[Proposal — UI Preference State]` Introduce `@Immutable data class VaultThemePreferences(val scheme: VaultColorSchemeMode = SYSTEM, val palette: VaultPalette = TABLYN, val accent: VaultBrandAccent = EMERALD, val solidSurfaces: Boolean = false, val highContrast: Boolean = false)` held in an observable `VaultThemeController` (`StateFlow` in `composeApp`; persistence hook left cleanly abstracted behind an interface so `shared/` schema stays untouched).
  - Disable Android `dynamicColor` unconditionally while Tablyn is active.
- **`theme/Type.kt` & `theme/Shape.kt` & `theme/Motion.kt`:**
  - Keep `VaultTypography` with `fontFeatureSettings = "tnum"` on numeric labels, counters, durations, rankings, and progress text.
  - Keep `VaultShapes` aligned to Tablyn nested radii (`2.dp`, `8.dp`, `12.dp`, `14.dp`, `18.dp`; `outer = inner + padding`).
  - Add `theme/Motion.kt` defining Tablyn motion constants: `DURATION_QUICK = 120`, `DURATION_FAST = 150`, `DURATION_BASE = 220`, `DURATION_SLOW = 360`; `TablynEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`, `TablynEaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)`, `TablynEaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)`, `TablynSpring = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)`.
  - Enforce Tablyn 4-step motion gate: NO animations on high-frequency tab/list taps (`<= 150ms` or instant), NO `scale(0)` entrances (use `0.95f` + opacity fade), tactile press feedback `0.97f` over `120ms`, and gentle opacity-only fallback when reduced motion is active.

## 4. Stack & Architecture Guardrails (Axis 3 `cmp-tablyn-stack`)

- **State Collection:** ALWAYS `collectAsStateWithLifecycle()`. NEVER `collectAsState()`.
- **Route + Screen Split:** Keep `YtmVaultApp` stateful (collects `viewModel.uiState`, `viewModel.playerState`, `themeController.state`); pass immutable state + `VaultShellActions` downward. NEVER pass `VaultViewModel` or `PlayerController` to child Composables.
- **Composable Rules:** Every public/internal `@Composable` takes `modifier: Modifier = Modifier` as its first optional parameter. Target 100–200 lines per file; HARD MAX 300 lines. No `Modifier.composed {}`. No inline `Color(0xFF...)` outside `theme/`. No `material-icons-extended`, Hilt, Room, XML Views, or JVM-only APIs in `commonMain`.
- **Lists & Performance:** Pass `ImmutableList` / `PersistentList` to Composables; provide stable `key` AND `contentType` on every `LazyColumn`, `LazyRow`, and `LazyVerticalGrid`.
- **Icons (`ui/components/VaultIcons.kt`):** Authorial geometric `Canvas` icons for navigation (`Vault`, `Explore`, `Queue`, `Insights`, `Settings`), playback (`Play`, `Pause`, `SkipNext`, `SkipPrevious`, `Shuffle`, `Repeat`, `RepeatOne`), actions (`Download`, `Sync`, `Search`, `Heal`, `Link`, `Trash`, `Share`, `Export`, `Import`, `ChevronBack`, `Close`, `Check`, `Warning`), all `contentDescription` handled by parent semantics or `null` when decorative.
- **Shared Components (`ui/components/`):** Split into concise files (`<= 250` lines each): `VaultSurfacePrimitives.kt` (Tablyn crisp `1.dp` / `2.dp` high-contrast ring border cards, frosted Haze bar wrapper with solid fallback), `VaultTrackRow.kt` (artwork via Coil 3 `AsyncImage`, metadata, `VAULTED`/`OPUS`/`STREAM`/`TOMBSTONED` pills, overflow/trailing actions), `VaultBadgesAndStates.kt` (`VaultStatusBadge`, `VaultEmptyStateCard`, `VaultFeedbackBanner`, `VaultSkeletonRow`).
- **Accessibility:** Minimum `48.dp x 48.dp` touch targets; `Modifier.semantics(mergeDescendants = true) {}` on compound rows; `LiveRegionMode.Polite` on live status banners, playback status, and download/import progress.

## 5. Verified Shared Entities, State & Explicit Boundaries

- **Verified Contracts (DO NOT BREAK):** `VaultUiState`, `VaultDestination`, `InsightsPeriod`, `VaultShellActions`, `FullPlayerActions`, `VaultScreenActions`, `QueueScreenActions`, `SettingsScreenActions`, `VaultExportFormat`, `PlayerUiState`, `PlayerQueueItem`, `PlaybackStatus`, `RepeatMode`, `Playlist`, `Track`, `RemoteTrack`, `DownloadJob`, `DownloadStatus`, `VaultHealthSummary`, `ListeningSummary`, `ArtistPlayStat`, `TrackPlayStat`, `AlbumPlayStat`, `ListeningEvent`, `ListeningStreaks`, `ListeningClock`, `LastFmImportProgress`, `YouTubeLoginDialog`.
- **Explicit Boundaries / Out of Scope:**
  - Do NOT add new Gradle dependencies (no QR scanner library, no `material-icons-extended`).
  - Do NOT invent backend mutations not present in `VaultViewModel` (e.g., playlist creation/reordering, audio equalizer, cloud sync).
  - Preview/sample fixtures MUST live in a dedicated `ui/preview/VaultPreviewFixtures.kt` file with 100% synthetic data (zero real tokens, cookies, API keys, or PII).

## 6. Verification Gates for Prompt 0

- `./gradlew allTests --console=plain --quiet`
- `./gradlew ktlintCheck detekt --console=plain --quiet`
- `./gradlew :composeApp:assembleDebug :composeApp:createDistributable --console=plain --quiet`
- Confirm zero `collectAsState()`, zero inline `Color(0x` outside `theme/`, and all new files `<= 300` lines.

---

## Operator Execution Sequence

1. Submit `00-foundation.prompt.md` together with `01-vault-overview.prompt.md`.
2. Run `./gradlew allTests ktlintCheck detekt :composeApp:assembleDebug :composeApp:createDistributable --console=plain --quiet` and inspect the result.
3. Submit `02-playlist-detail.prompt.md` through `07-settings.prompt.md` one at a time, running the verification gates after each step and updating Carry-Forward Context if any shared signature changes.
