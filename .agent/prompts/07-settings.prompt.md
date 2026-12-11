# Prompt 7 — Settings, Full Tablyn Theme Picker, Accounts & Portability (`VaultDestination.SETTINGS`)

Refactor the **Settings** screen (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/SettingsScreen.kt`, split into focused section files `AppearanceSettingsCard.kt`, `AccountsSettingsCard.kt`, `PortabilitySheet.kt` so every file stays `<= 250` lines) to deliver the **Full Tablyn Theme Picker (Option 2)** alongside YouTube Music auth, Last.fm scrobbling/import, full 4-format Portability, and Vault Maintenance.

## 1. Screen Identity & Verified Bindings

- **Destination:** `VaultDestination.SETTINGS`.
- **User Goal:** Customize visual theme & accessibility preferences, connect/disconnect YouTube Music and Last.fm accounts, flush scrobbles or import historical Last.fm plays, export/import playlists in all 4 supported formats, and run batch Auto-Heal maintenance.
- **State Inputs:**
  - `VaultUiState`: `playlists`, `unavailableTracks`, `isHealingTracks`, `isYouTubeAuthenticated`, `youTubeAuthUser`, `isLastFmConnected`, `lastFmUsername`, `pendingLastFmAuthToken`, `lastFmAuthApprovalUrl`, `isLastFmBusy`, `lastFmImportProgress`, `lastFmStatusMessage`, `isPortabilityBusy`, `portabilityStatusMessage`.
  - `VaultThemePreferences` (`[Proposal]` from Prompt 0): `scheme`, `palette`, `accent`, `solidSurfaces`, `highContrast` + theme callbacks (`onSetScheme`, `onSetPalette`, `onSetAccent`, `onSetSolidSurfaces`, `onSetHighContrast`).
- **Action Callbacks (`SettingsScreenActions`):** `onYouTubeLoginResult`, `onYouTubeLogout`, `onBeginLastFmAuth`, `onCompleteLastFmAuth`, `onDisconnectLastFm`, `onFlushLastFmScrobbles`, `onImportLastFmHistory`, `onExportPlaylist`, `onImportPlaylist`, `onHealAllUnavailable`.

## 2. Layout Regions & Contextual Overlays

1. **Appearance & Tablyn Theme Picker (`AppearanceSettingsCard.kt` — Option 2):**
   - **Live Mini Preview Strip:** Compact preview showing current 4-tier surface ladder (`surfaceContainerLow` / `background` / `surfaceContainer` / `surfaceContainerHigh`), primary accent button, and `VAULTED` / `TOMBSTONED` badges updating instantaneously on change.
   - **Color Scheme Segmented Row:** `System` | `Dark` | `Light`.
   - **Brand Accent Selector (7 decoupled Tablyn accents):** Horizontal row of tactile circular/pill swatches (`Neutral`, `Blue`, `Emerald`, `Violet`, `Amber`, `Rose`, `Teal`) with active check indicator and `48.dp` hit targets.
   - **Palette Preset Picker (18 Tablyn OKLCH palettes):** Grouped into **Core & Classics** (`Tablyn`, `Nord`, `Dracula`, `Catppuccin`, `Solarized`, `Gruvbox`, `Tokyo Night`, `One Dark`, `GitHub`, `Rose Pine`), **Editorial & Reading** (`Kanagawa`, `Everforest`, `Flexoki`, `Ayu`, `Monokai`, `Paper`), and **Accessibility** (`Contrast AAA`, `Colorblind`). Present compact horizontal swatch chips or an expandable **Browse All 18 Palettes** modal sheet so Settings remains uncluttered. Each palette swatch renders its own 3-dot OKLCH preview (canvas, surface, ink).
   - **Accessibility Toggles:**
     - **Solid surfaces** (`Switch` — disables Haze translucency across bars & mini-player).
     - **High Contrast (WCAG AAA)** (`Switch` — activates `CONTRAST` AAA contrast, `2.dp` borders, and forces solid surfaces).
2. **YouTube Music Account Card:**
   - Status pill (`Connected · AuthUser ${youTubeAuthUser ?: "0"}` vs `Public playlists only`).
   - Primary **"Connect YouTube Music"** / **"Reconnect"** button opening existing `YouTubeLoginDialog(onResult = actions.onYouTubeLoginResult)`.
   - Secondary **"Sign Out"** (`onYouTubeLogout`, shown only when authenticated).
3. **Last.fm Scrobbler & History Card:**
   - Status pill (`Connected as ${lastFmUsername}` vs `Not connected`) + `lastFmStatusMessage` (`LiveRegionMode.Polite`).
   - **Disconnected Flow:** `API Key` and `API Secret` inputs (masked `PasswordVisualTransformation` on secret), **"1. Get Auth URL"** (`onBeginLastFmAuth`), approval URL box with copy/open hint when `lastFmAuthApprovalUrl != null`, and **"2. Complete Auth"** (`onCompleteLastFmAuth`, shown when `pendingLastFmAuthToken != null`).
   - **Connected Flow:** Optional `Import username` field, **"Flush Scrobbles"** (`onFlushLastFmScrobbles`), **"Import History"** (`onImportLastFmHistory`), and **"Disconnect"** (`onDisconnectLastFm`).
   - **Live Import Progress:** When `lastFmImportProgress != null`, show deterministic `LinearProgressIndicator` (`page / totalPages`) + tabular `"Page ${p.page}/${p.totalPages} · ${p.importedCount} imported · ${p.skippedCount} skipped"` (`LiveRegionMode.Polite`).
4. **Portability Card + Export/Import Modal Sheet (`PortabilitySheet.kt`):**
   - Summary card showing `portabilityStatusMessage` and two triggers: **"Export Playlist..."** and **"Import Backup..."** opening a clean modal sheet/dialog.
   - **Export Sheet:** Select target playlist from `uiState.playlists`, select format across all 4 `VaultExportFormat` options (`JSON`, `ZIP`, `M3U8`, `CSV` with extension hint `.ytvault.json` / `.ytvault.zip` / `.m3u8` / `.csv`), enter destination path (noting OS file-picker integration as a future platform seam), and confirm (`onExportPlaylist`).
   - **Import Sheet:** Format selector (`JSON`, `ZIP`, `M3U8`, `CSV`), source file path input, and confirm (`onImportPlaylist`).
5. **Vault Maintenance & Auto-Heal Card:**
   - Tabular count `"Unavailable tracks pending heal: ${uiState.unavailableTracks.size}"`.
   - Primary/Tonal **"Run Auto-Heal All"** (`onHealAllUnavailable`, disabled when `isHealingTracks || unavailableTracks.isEmpty()`).

## 3. Applicable States

- **Busy States:** `isLastFmBusy`, `isPortabilityBusy`, `isHealingTracks` disable only their respective action groups and display inline progress.
- **No Playlists to Export:** Export trigger shows helpful disabled state explaining a playlist must be synced first.
- **Credentials Hygiene:** Never pre-populate or log real API keys/secrets; preview fixtures use obvious synthetic placeholders (`"demo-key-placeholder"`).

## 4. Responsive & Accessibility Behavior

- **Compact (`< 720.dp`):** Single-column `LazyColumn` of grouped cards with bottom clearance for `MiniPlayerBar` + `NavigationBar`.
- **Expanded (`>= 720.dp`):** 2-column balanced grid (Left: Appearance + Maintenance; Right: YouTube Music + Last.fm + Portability) capped at `1120.dp` max width.
- Every `Switch` row merges semantics and spans full row width (`>= 48.dp` height); all palette/accent chips include accessible labels (`"Select Nord palette"`, `"Select Emerald accent"`).

## Carry-Forward Context

- **Shell & Routes:** Complete adaptive 5-tab shell (`VAULT`, `EXPLORE`, `QUEUE`, `INSIGHTS`, `SETTINGS`) + `FullPlayerSheet` + contextual sheets (`Sync`, `Manual Replacement`, `Portability`, `Palette Browser`, `YouTubeLoginDialog`).
- **Theme & Tokens:** Full 18-palette + 7-accent Tablyn OKLCH theme wired live into `VaultTheme` with solid & high-contrast fallbacks.
- **Implemented Screens:** Prompts 0–7 (full UI refactor complete).

## Change Boundary

- **Adds / Updates:** `SettingsScreen.kt`, `AppearanceSettingsCard.kt`, `AccountsSettingsCard.kt`, `PortabilitySheet.kt`, `VaultShellActions` / `YtmVaultApp` wiring for `VaultThemePreferences`, Settings preview fixtures.
- **Locked Shared Decisions:** Do NOT break `SettingsScreenActions`, `YouTubeLoginDialog`, `VaultSettingsCoordinator`, or `shared/` persistence schemas.
