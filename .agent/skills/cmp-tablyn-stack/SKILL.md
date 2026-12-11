---
name: cmp-tablyn-stack
description: Author, refactor, and maintain Kotlin Multiplatform (Android + Desktop JVM) Compose UI in ytm-vault using Material 3, Koin, SQLDelight, Coil 3, Tablyn OKLCH tokens, and Haze.
---

# Compose Multiplatform + Tablyn + Haze Stack Guardrails (`cmp-tablyn-stack`)

Canonical Axis 3 (stack, architecture, and verification) specification for **ytm-vault** (`composeApp` + `shared`), designed to compose with Axis 1 (`modular-ui-prompts` / `ui-stitch-prompt`) and Axis 2 (`tablyn-design-system`).

## 1. Scope & Blast Radius

- **MUTABLE PATHS:** `composeApp/src/**`, `shared/src/**`, `gradle/libs.versions.toml`, `composeApp/build.gradle.kts`, `shared/build.gradle.kts`, `config/detekt/**`.
- **IMMUTABLE PATHS:** `.env`, `keystore/**`, `local.properties`, `.agent/NOTES.md` contracts.
- **FORBIDDEN ACTIONS:**
  - MUST NOT introduce Hilt, Dagger, Room, XML Views, `Fragment`, `Volley`, `HttpURLConnection`, or `material-icons-extended`.
  - MUST NOT use `collectAsState()` for `Flow` collection. ALWAYS use `collectAsStateWithLifecycle()`.
  - MUST NOT use `Color(0xFF...)` literals inline in screens or components. All colors through `MaterialTheme.colorScheme.*`, `LocalVaultSemanticColors`, or `theme/Color.kt`.
  - MUST NOT use `Modifier.composed {}`. Use `Modifier.Node`.
  - MUST NOT pass `ViewModel` instances to child Composable functions. Extract immutable state + action callbacks.
  - MUST NOT use JVM-only APIs (e.g., `java.lang.Math.toRadians`, `java.io.File`) in `commonMain`.

## 2. Target Stack & Module Boundaries

- **Language & Targets:** Kotlin `2.5.0`, Compose Multiplatform `1.11.1` (Material 3 `1.9.0`), Android (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`), Desktop JVM `21` (Windows/Linux).
- **Source Sets:**
  - `composeApp/src/commonMain`: Shared UI, `theme/`, screens, components, `VaultViewModel`, `PlayerController`.
  - `composeApp/src/androidMain` & `desktopMain`: Platform bindings (`Media3`, `WebView`, `POST_NOTIFICATIONS`, `enableEdgeToEdge()`, `mpv`/`vlcj`) behind interfaces or `expect`/`actual`.
  - `shared/`: Domain logic, SQLDelight (`.sq` WAL + FTS5 + `BEGIN IMMEDIATE`), Ktor Client, download/sync engines.
- **DI:** Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`).
- **Media & Images:** `Coil 3` (`coil-compose` + `coil-network-ktor3`); `Media3` (Android) / `mpv` (Desktop).
- **Translucent Chrome:** `dev.chrisbanes.haze` (`hazeSource` / `hazeEffect`) for frosted top bars, mini-player, and bottom navigation, always paired with a solid opaque fallback when solid/high-contrast mode is active.

## 3. Composable Architecture & State Discipline

1. **Route + Screen Pattern:** Stateful `XxxRoute` collects `StateFlow` via `collectAsStateWithLifecycle()`; stateless `XxxScreen(state, actions, modifier)` renders pure UI.
2. **Modifier Convention:** Every public/internal `@Composable` accepts `modifier: Modifier = Modifier` as its first optional parameter after required parameters.
3. **Size Target:** 100–200 lines per Composable file; MUST NOT exceed 300 lines.
4. **Immutable State & Lists:** Annotate UI state models with `@Immutable` where appropriate and pass `ImmutableList` / `PersistentList` (`kotlinx.collections.immutable`) to Composables.
5. **Derived State & Keys:** Compute cheap derived values inline or with `remember(key)`. Use `derivedStateOf` only when input `State` changes faster than output. Always provide stable `key` + `contentType` on `LazyColumn` / `LazyRow` / `LazyVerticalGrid`.

## 4. Tablyn Design System Mapping (KMP)

1. **OKLCH Tokens (`theme/Color.kt`):** Convert polar OKLCH to `ColorSpaces.Oklab` using pure Kotlin (`kotlin.math.PI / 180.0`) so it compiles in `commonMain`. Disable Android `dynamicColor` while Tablyn is active.
2. **4-Tier Surface Ladder:** Map `--canvas` → `background`/`surface`, `--sidebar` → `surfaceContainerLow`, `--surface` → `surfaceContainer`, `--surface-raised` → `surfaceContainerHigh`/`surfaceContainerHighest`. Expose extended roles (`hover`, `selected`, `subtle`, `vaulted`, `tombstoned`, `queued`) via `CompositionLocal`.
3. **Typography & Numerics (`theme/Type.kt`):** Use `MaterialTheme.typography.*` and `fontFeatureSettings = "tnum"` (or `FontFamily.Monospace`) for track durations, counters, file sizes, and progress percentages.
4. **Shapes & Grid (`theme/Shape.kt`):** Follow the 4/8dp grid (`4.dp`, `8.dp`, `12.dp`, `16.dp`, `24.dp`, `32.dp`, `48.dp`), nested corner radii (`outer = inner + padding`), and minimum `48.dp × 48.dp` touch targets.
5. **Icons:** Authorial geometric `Canvas` icons (`VaultIcons.kt`) or Compose Multiplatform `painterResource(Res.drawable.ic_*)`.

## 5. Adaptive Layout, Edge-to-Edge & Accessibility

- **Adaptive Shell:** Support compact mobile (bottom navigation + docked mini-player) and expanded Desktop/tablet widths (navigation rail/sidebar + expanded player/detail pane) in `commonMain`.
- **Edge-to-Edge & Permissions:** `MainActivity` calls `enableEdgeToEdge()` before `setContent`. Consume insets via `Scaffold` `innerPadding`, `safeDrawingPadding()`, or `windowInsetsPadding(...)`. Request `POST_NOTIFICATIONS` (API 33+) only via a dismissible contextual card, never at launch.
- **Accessibility:** `contentDescription = null` on decorative icons; `stringResource(Res.string.*)` on meaningful icons; `Modifier.semantics(mergeDescendants = true) {}` on compound rows; `LiveRegionMode.Polite` on live download/player status.

## 6. Verification Gates (Definition of Done)

1. `./gradlew allTests --console=plain --quiet` exits with code 0.
2. `./gradlew ktlintCheck detekt --console=plain --quiet` exits with code 0.
3. `./gradlew :composeApp:assembleDebug :composeApp:createDistributable --console=plain --quiet` exits with code 0.
4. Zero `collectAsState()` calls, zero inline `Color(0x` outside `theme/`, zero `material-icons-extended`.
