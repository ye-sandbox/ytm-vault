# Prompt 6 — Settings Hub (Appearance, Playback, Automation & Accounts)

## 1. Screen Identity & Evidence

- **Screen Name:** Settings Hub (`SettingsScreen`, `SettingsCategoryList`) + 4 Primary Category Detail Cards (`AppearanceSettingsCard`, `PlaybackSettingsCard`, `AutomationSettingsCard`, `AccountsSettingsCard` + `LastFmAuthFlow`) + Modals (`PaletteBrowserSheet`, `YouTubeLoginDialog`).
- **Route / Navigation Entry:** Utility destination `VaultDestination.SETTINGS` (top bar gear icon on compact `< 720.dp`; bottom-anchored sidebar item on expanded `>= 720.dp`). Everyday **Downloads & Wi-Fi P2P Sync** are also surfaced directly from the top-bar/sidebar live Activity indicator (`QuickActivitySheet`, Prompt 7), while `Settings` keeps the 4 primary user-facing groups (`Accounts`, `Appearance`, `Playback`, `Automation`) plus a clean `Backup & Advanced` entry (`VaultAdvancedHubScreen`, Prompt 7) for Portability and Diagnostics.
- **User Goal:** Customize visual appearance and accessibility with instant live feedback, configure playback/library behavior, manage background automation schedules and periodic listening reports, connect/disconnect YouTube Music, Last.fm, and ListenBrainz accounts, and enter the `Vault & Advanced` maintenance hub.
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/SettingsScreen.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/SettingsCategoryList.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/AppearanceSettingsCard.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/ThemePreviewControls.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PaletteBrowserSheet.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/PlaybackSettingsSection.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/AutomationSettingsCard.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/AccountsSettingsCard.kt` & `LastFmAuthFlow.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/auth/YouTubeLoginFlow.kt`
- **Relevant Entities:** `SettingsCategory` (`APPEARANCE`, `PLAYBACK`, `AUTOMATION`, `ACCOUNTS`, `VAULT_ADVANCED`), `VaultThemePreferences`, `VaultColorSchemeMode`, `VaultPalette` (18), `VaultBrandAccent` (7), `VaultArtworkCornerStyle`, `VaultUserPreferences`, `AutomationRules`, `PeriodicReport`, `LastFmImportProgress`, `VaultThemeActions`, `SettingsScreenActions`.

---

## 2. Main Regions, Actions & Shell Relationships

### A. Master–Detail Category Hub (`SettingsCategoryList` + `SettingsCategoryDetailPane`)
- 5 categories (`SettingsCategory`), each row (`>= 64.dp`, `mergeDescendants`, `selected` semantics) displaying icon badge, localized title, and live dynamic summary:
  1. `APPEARANCE`: `"<Scheme> · <Palette or Contrast AAA> · <Accent>"`
  2. `PLAYBACK`: Active flag summary (e.g., `"Auto-open player · Lyrics on · Safe delete"`) or `"Standard playback & library defaults"`
  3. `AUTOMATION`: `"<N>/4 background tasks · <Wi-Fi only | Any network>"`
  4. `ACCOUNTS`: `"Connected: YouTube, Last.fm, ListenBrainz"` or `"No accounts connected"`
  5. `VAULT_ADVANCED`: `"<downloaded> offline · <pending> queued"`

### B. Category Detail Views
1. **`AppearanceSettingsCard` + `PaletteBrowserSheet`:**
   - `LiveThemeMiniPreviewStrip` showing live surface ladder + accent + artwork corner preview.
   - Color scheme segmented row (`System` / `Dark` / `Light` → `themeActions.onSetScheme`).
   - Horizontal `LazyRow` of 7 brand accent swatch pills (`Neutral`, `Blue`, `Emerald`, `Violet`, `Amber`, `Rose`, `Teal` → `themeActions.onSetAccent`).
   - Featured palettes row + `"Browse All 18 Palettes"` trigger opening `PaletteBrowserSheet` (opaque adaptive sheet listing Core/Editor Classics, Editorial, and Accessibility `Contrast` / `Colorblind` palettes with live swatch previews).
   - Collapsible **Interface & Accessibility** section (`AnimatedVisibility`): toggles for `Solid Surfaces` (`onSetSolidSurfaces`), `High Contrast (AAA)` (`onSetHighContrast`), `Reduce Motion` (`onSetReduceMotion`), `Compact Density` (`onSetCompactDensity`), `Artwork Corner Style` (`ROUNDED` / `SOFT` → `onSetArtworkCornerStyle`), and `"Reset Appearance"` button (`onResetDefaults`).
2. **`PlaybackSettingsCard`:**
   - 4 `SettingsSwitchRow` controls (`VaultUserPreferences`):
     - `Auto-Open Player on Play` (`autoOpenPlayerOnPlay`)
     - `Show Lyrics by Default` (`showLyricsByDefault`)
     - `Confirm Local Removal` (`confirmLocalRemoval`)
     - `Show Unavailable Tracks` (`showUnavailableTracks`)
   - Conditional `"Reset Playback Defaults"` button shown only when `preferences != VaultUserPreferences()`.
3. **`AutomationSettingsCard`:**
   - Header with network constraint badge (`WI-FI ONLY` `VAULTED` vs `ANY NETWORK` `INFO`).
   - 4 background task toggles: `Auto-Sync Playlists`, `Auto-Download Audio`, `Auto-Enrich Metadata & Lyrics`, `Silent Auto-Heal`.
   - 2 constraint toggles: `Wi-Fi Only`, `Battery-Friendly`.
   - Inline `automationStatusMessage` + `"Run Automation Now"` button (`CircularProgressIndicator` when `isRunningAutomation == true`).
   - **Periodic Listening Reports** sub-section: toggles for Weekly & Monthly reports, source filter (`ALL_SOURCES` vs `LOCAL_ONLY`), on-demand `"Generate Weekly"` / `"Generate Monthly"` buttons (`isGeneratingReport`), and recent persisted reports list tapping through to `onOpenReport`.
4. **`Accounts` Category (3 cards + `YouTubeLoginDialog`):**
   - **`YouTubeAccountSettingsCard`:** Status pill (`Connected (AuthUser N)` vs `Disconnected`), primary `Connect` / `Reconnect` button opening platform `YouTubeLoginDialog` (WebView/cookie capture returning `YouTubeLoginResult`), and conditional `Sign Out` button.
   - **`LastFmAccountSettingsCard` + `LastFmAuthFlow`:** Status pill (`@username` vs `Disconnected`), `LiveRegionMode.Polite` status message, busy `LinearProgressIndicator`, progressive-disclosure setup form (API Key + masked API Secret → Step 1 request token & copyable approval URL → Step 2 complete session), and connected actions (`Flush Pending Scrobbles`, collapsible `Import History` with username + live `LastFmImportProgress` bar, and `Disconnect`).
   - **`ListenBrainzAccountSettingsCard`:** Status pill, masked token input (`PasswordVisualTransformation`), `Save Token` primary CTA, and `Disconnect` secondary CTA when connected.
5. **`VaultAdvancedEntryCard` (`VAULT_ADVANCED` category):**
   - Summary card showing queued + unavailable counts and `"Open Vault & Advanced"` button (`actions.onOpenVaultAdvancedHub`, covered in Prompt 7).

---

## 3. Applicable States

- **Compact Category List vs. Category Detail `[Confirmed]`:** Compact starts at `SettingsCategoryList` (`compactCategory == null`); selecting a category opens detail view with a `>= 48.dp` back bar and `PlatformBackHandler` returning to the list.
- **Expanded Split-Pane `[Confirmed]`:** Left `300.dp` `SettingsCategoryList` + right flexible `SettingsCategoryDetailPane` inside `widthIn(max = 1120.dp)` centered container.
- **High-Contrast Override `[Confirmed]`:** When `preferences.highContrast == true`, summary and palette indicator reflect `Contrast AAA` (`2.dp` borders, frosted chrome disabled).
- **Account Connection, Busy & Import Progress `[Confirmed]`:** Distinct disconnected, pending-approval (Last.fm), busy (`isLastFmBusy` / `isListenBrainzBusy`), active history-import progress (`lastFmImportProgress`), and connected states.
- **Automation Running / Report Generating `[Confirmed]`:** Disables trigger buttons and displays inline progress indicator + live status text.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): Single-column category list drilling into single-column category detail; `PaletteBrowserSheet` renders as `ModalBottomSheet`.
  - Expanded (`>= 720.dp`): Two-pane master-detail (`300.dp` master + `weight(1f)` detail, max width `1120.dp`); `PaletteBrowserSheet` renders as centered `AlertDialog` or wide sheet.
- **Accessibility & Security:**
  - All secret/token inputs (`Last.fm API Secret`, `ListenBrainz Token`) MUST use `PasswordVisualTransformation` and MUST NEVER display real secrets in `@Preview` fixtures (use synthetic placeholders like `"SYNTH_DEMO_TOKEN"`).
  - Every `Switch` row merges label + subtitle + toggle state cleanly with `>= 48.dp` height.
  - Status messages (`lastFmStatusMessage`, `listenBrainzStatusMessage`, `automationStatusMessage`) use `LiveRegionMode.Polite`.
- **Architecture & File Boundaries:**
  - Decompose `SettingsScreen.kt` (~388 lines), `AutomationSettingsCard.kt` (~343 lines), and `AccountsSettingsCard.kt` (~425 lines) so every file stays strictly `<= 300` lines (e.g., split `PeriodicReportsSettingsSection.kt`, `LastFmAccountCard.kt`, `ListenBrainzAccountCard.kt`, `YouTubeAccountCard.kt`).
  - Provide synthetic `@Preview` fixtures in `ui/fixtures/SettingsPreviewFixtures.kt`.

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell; `VaultDestination.SETTINGS` hosts master-detail Settings Hub and transitions into `VaultAdvancedHubScreen` when `isVaultAdvancedHubOpen == true`.
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces, 18 palettes, 7 accents, `LocalVaultSemanticColors`, `LocalVaultThemeChromeConfig`, `VaultRadii`, `VaultMotion` (no animation on instant category switches; smooth `<= 220ms` reveals for collapsible panels respecting `reduceMotion`).
- **Established Screens:** Prompts 1–5 (`VaultScreen`, `PlaylistDetailView`, `ExploreScreen`, `MiniPlayerBar` + `FullPlayerSheet`, `InsightsScreen`) + Prompt 6 (`SettingsScreen` + Appearance/Playback/Automation/Accounts cards + `PaletteBrowserSheet` + `YouTubeLoginDialog`).
- **Shared State & Actions:** `VaultUiState`, `VaultThemePreferences`, `VaultThemeActions`, `SettingsScreenActions`.
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files.

## 6. Change Boundary

- **Adds / Updates in This Step:** Decomposed `SettingsScreen`, `SettingsCategoryList`, `AppearanceSettingsCard`, `ThemePreviewControls`, `PaletteBrowserSheet`, `PlaybackSettingsCard`, `AutomationSettingsCard` + `PeriodicReportsSettingsSection`, split Account cards + `LastFmAuthFlow`, and synthetic Settings preview fixtures.
- **May Change Shared Decisions:** None. Do NOT add a Spotify OAuth UI card unless explicitly added to `SettingsScreenActions` and `VaultUiState`.
