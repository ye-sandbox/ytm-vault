# Operator Guide, Route Coverage & Unresolved Assumptions (`ytm-vault`)

`Composition: Purpose=product-customer (confirmed); Style=design-system-tactile (Compose OKLCH mapping); Stack=ytm-vault KMP Compose Multiplatform (cmp-tablyn-stack + compose-dev guardrails); Output=application-ready`

---

## 1. Operator Execution Sequence

Execute the prompt sequence one step at a time—never merge multiple screen prompts into one turn:

1. **Step 1 (Foundation + Entry Screen):** Submit [00-prompt-foundation.prompt.md](./00-prompt-foundation.prompt.md) **together with** [01-prompt-library-vault.prompt.md](./01-prompt-library-vault.prompt.md).
   - Inspect generated shell, OKLCH `VaultTheme`, `VaultScreen`, `VaultSyncSheet`, and preview fixtures.
   - Verify `./gradlew ktlintCheck detekt` and `./gradlew allTests` pass before advancing.
2. **Step 2:** Submit [02-prompt-playlist-detail.prompt.md](./02-prompt-playlist-detail.prompt.md). Verify split-pane vs. compact back navigation, tombstoned/vaulted dual badge state, `ManualReplacementSheet`, and `LocalRemovalConfirmDialog`.
3. **Step 3:** Submit [03-prompt-explore.prompt.md](./03-prompt-explore.prompt.md). Verify `ExploreScreen` file decomposition (`<= 300` lines each), reduced-motion skeleton guard, and 1-col / 2-col responsive switch.
4. **Step 4:** Submit [04-prompt-player-lyrics-queue.prompt.md](./04-prompt-player-lyrics-queue.prompt.md). Verify `MiniPlayerBar` bottom-padding clearance, `FullPlayerSheet` decomposition, synchronized tap-to-seek lyrics, and `reducedMotion` instant scroll/fade fallbacks.
5. **Step 5:** Submit [05-prompt-insights.prompt.md](./05-prompt-insights.prompt.md). Verify zero-play empty state, period + source filters, tabular numerals, colorblind-safe deltas, and periodic report banner flow.
6. **Step 6:** Submit [06-prompt-settings-hub.prompt.md](./06-prompt-settings-hub.prompt.md). Verify master–detail Settings Hub, live theme preview, 18-palette browser, masked secret fields, and file decomposition (`<= 300` lines each).
7. **Step 7:** Submit [07-prompt-vault-advanced-hub.prompt.md](./07-prompt-vault-advanced-hub.prompt.md). Verify Health, contextual notification permission card, Download Queue filters, Wi-Fi P2P host/client sync, Portability modal, and Diagnostics export.
8. **Final Verification Gate (after Step 7):**
   - `./gradlew allTests --console=plain --quiet`
   - `./gradlew ktlintCheck detekt --console=plain --quiet`
   - `./gradlew :composeApp:assembleDebug :composeApp:createDistributable --console=plain --quiet`
   - Confirm zero `collectAsState()` calls, zero inline `Color(0x` outside `theme/`, zero `material-icons-extended`, and zero files `> 300` lines across touched Composables.

*(If any step changes a shared contract or component signature, update the **Carry-Forward Context** block of the next prompt before submitting it.)*

---

## 2. Route, Screen & User Task Coverage Matrix

| User Task / Route / Overlay | Evidence Source | Prompt File |
|---|---|---|
| Product foundation, OKLCH 4-tier tokens, 18 palettes, 7 accents, motion gate, 3-region Desktop + Compact shell, KMP + `compose-dev` guardrails | `YtmVaultApp.kt`, `VaultShellLayouts.kt`, `theme/*`, `VaultViewModel.kt`, `ScreenActions.kt`, `.agent/NOTES.md`, `.agent/skills/cmp-tablyn-stack/SKILL.md` | [00-prompt-foundation.prompt.md](./00-prompt-foundation.prompt.md) |
| `VaultDestination.LIBRARY`: Player-first home (Continue Listening, discreet health chip, dense Downloaded & Recent tracks, Playlists), FTS5 search, `VaultSyncSheet` | `VaultScreen.kt`, `VaultListComponents.kt`, `VaultSyncSheet.kt` | [01-prompt-library-vault.prompt.md](./01-prompt-library-vault.prompt.md) |
| Playlist Detail hero stats, Play All, sync mode toggle, batch Vault Missing, Auto-Heal, `ManualReplacementSheet`, `LocalRemovalConfirmDialog` | `PlaylistDetailView.kt`, `PlaylistDetailHeroHeader.kt`, `ManualReplacementSheet.kt`, `LocalRemovalConfirmDialog.kt`, `VaultTrackRow.kt` | [02-prompt-playlist-detail.prompt.md](./02-prompt-playlist-detail.prompt.md) |
| `VaultDestination.EXPLORE`: Remote YouTube Music track search, skeleton loading, error retry, borderless dense 1-col/2-col streaming results | `ExploreScreen.kt` | [03-prompt-explore.prompt.md](./03-prompt-explore.prompt.md) |
| Compact `MiniPlayerBar` + `FullPlayerSheet`, Expanded full-width `ExpandedPlayerBar` + docked `LyricsPanel` & `UpNextQueuePanel` | `MiniPlayerBar.kt`, `FullPlayerSheet.kt`, `FullPlayerStage.kt`, `FullPlayerControls.kt`, `FullPlayerChrome.kt`, `LyricsPanel.kt`, `UpNextQueuePanel.kt`, `PlayerController.kt` | [04-prompt-player-lyrics-queue.prompt.md](./04-prompt-player-lyrics-queue.prompt.md) |
| `VaultDestination.INSIGHTS`: Period/source filters, periodic report banner, comparative hero, quick facts, KPIs, streaks & clock, music ratio, fingerprint, decades/genres, rankings, recent plays ledger | `InsightsScreen.kt`, `InsightsCharts.kt`, `ListeningClockChart.kt`, `InsightsRankingsSection.kt`, `RecentPlaysLedgerCard.kt` | [05-prompt-insights.prompt.md](./05-prompt-insights.prompt.md) |
| `VaultDestination.SETTINGS`: Master-detail Settings Hub, Appearance + `PaletteBrowserSheet`, Playback prefs, Automation + Periodic Reports, YouTube/Last.fm/ListenBrainz accounts + `YouTubeLoginDialog` | `SettingsScreen.kt`, `SettingsCategoryList.kt`, `AppearanceSettingsCard.kt`, `PaletteBrowserSheet.kt`, `PlaybackSettingsSection.kt`, `AutomationSettingsCard.kt`, `AccountsSettingsCard.kt`, `LastFmAuthFlow.kt` | [06-prompt-settings-hub.prompt.md](./06-prompt-settings-hub.prompt.md) |
| Quick Activity (`QuickActivitySheet` for Queue & Wi-Fi P2P) + `VaultAdvancedHubScreen` (Health, Queue, Wi-Fi P2P, Portability modal, Diagnostics) | `VaultAdvancedHubScreen.kt`, `VaultHealthCard.kt`, `QueueScreen.kt`, `QueueDownloadComponents.kt`, `NotificationPermissionCard.kt`, `WifiPeerSyncPanel.kt`, `PeerPairingDetailsBox.kt`, `PortabilitySheet.kt`, `DiagnosticsSettingsCard.kt` | [07-prompt-vault-advanced-hub.prompt.md](./07-prompt-vault-advanced-hub.prompt.md) |

---

## 3. Unresolved Assumptions & Labeled Proposals

Items below are **NOT** confirmed as wired UI contracts today; each prompt labels them explicitly so the generator never silently fabricates unsupported backend behavior:

1. **Spotify Playlist Import UI (`[Unresolved]`):** `SpotifyPlaylistImporter` exists in `shared/src/commonMain/kotlin/dev/yesandbox/ytmvault/catalog/SpotifyPlaylistImporter.kt`, but no route, `VaultUiState` fields, or `SettingsScreenActions` callbacks are currently wired for it. Omitted from Prompts 1–7 until explicitly requested.
2. **Direct Sync Button in Populated Library Header (`[Proposal]` in Prompt 1):** Currently `VaultSyncSheet` is triggered from the Empty Vault CTA and from `VaultAdvancedHubScreen`; adding a compact 1-tap Sync trigger in `LibrarySearchHeader` is labeled as a proposal.
3. **`VaultUserPreferences` UI Wiring Parity (`[Proposal]` in Prompts 2 & 4):** `VaultUserPreferences` defines `showLyricsByDefault`, `confirmLocalRemoval`, and `showUnavailableTracks` in `PlaybackSettingsCard`; wiring `confirmLocalRemoval` (bypassing `LocalRemovalConfirmDialog` when disabled), `showUnavailableTracks` (filtering tombstones in `PlaylistDetailView`), and `showLyricsByDefault` (defaulting `FullPlayerSheet` pane to `LYRICS`) are explicitly labeled as proposals where not yet wired in the current screen Composables.
4. **Material 3 Adaptive `WindowSizeClass` vs `720.dp` Threshold (`[Proposal]` in Prompt 0):** Existing screens branch on `720.dp` via `BoxWithConstraints`; migrating to `currentWindowAdaptiveInfo().windowSizeClass` aligns with `compose-dev` Step 4b if `material3-adaptive` KMP support is added to `gradle/libs.versions.toml` (requires explicit user approval before adding a dependency).
5. **Existing Composable Files Above 300 Lines (Confirmed Technical Debt):** `ExploreScreen.kt` (726 lines), `InsightsScreen.kt` (446 lines), `AccountsSettingsCard.kt` (425 lines), `FullPlayerSheet.kt` (421 lines), `SettingsScreen.kt` (388 lines), `AutomationSettingsCard.kt` (343 lines), and `VaultSyncSheet.kt` (478 lines) currently exceed `compose-dev` / `cmp-tablyn-stack`'s 300-line ceiling; Prompts 1–7 explicitly instruct decomposition when generating or refactoring those screens.
