# Prompt 5 — Local Listening Insights & Periodic Reports (`VaultDestination.INSIGHTS`)

## 1. Screen Identity & Evidence

- **Screen Name:** Local Listening Insights (`InsightsScreen`, `InsightsCharts`, `ListeningClockChart`, `InsightsRankingsSection`, `RecentPlaysLedgerCard`, `PeriodicReportBannerCard`).
- **Route / Navigation Entry:** Primary navigation destination `VaultDestination.INSIGHTS` ("Insights"), or deep-linked from a `PeriodicReport` banner / Automation report row (`openPeriodicReport`, which switches to `INSIGHTS` and pre-selects `LAST_7D` or `LAST_1M` + `report.sourceFilter`).
- **User Goal:** Explore 100% offline listening analytics derived from SQLite `listening_events`, filter by time window (`7d`, `1m`, `3m`, `6m`, `1y`, `overall`) and data source (`ALL_SOURCES` vs `LOCAL_ONLY`), inspect comparative period-over-period deltas, daily series, streaks, 24h/7d listening clock, 5-axis listening fingerprint, decades/genres breakdown, top artists/tracks/albums with discovery badges, and recent plays ledger.
- **Verified Evidence Files:**
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/InsightsScreen.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/InsightsCharts.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/ListeningClockChart.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/InsightsRankingsSection.kt`
  - `composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/RecentPlaysLedgerCard.kt`
  - `shared/src/commonMain/kotlin/dev/yesandbox/ytmvault/domain/VaultModels.kt`
- **Relevant Entities:** `InsightsPeriod` (`7d`/`1m`/`3m`/`6m`/`1y`/`overall`), `InsightsSourceFilter` (`ALL_SOURCES` | `LOCAL_ONLY`), `ListeningSummary`, `PeriodDeltaMetrics`, `DailyPlayBucket`, `ListeningStreaks`, `ListeningClock`, `DiscoveryMetrics`, `GenreStat`, `DecadeStat`, `ListeningFingerprint`, `ArtistPlayStat`, `TrackPlayStat`, `AlbumPlayStat`, `ListeningEvent`, `PeriodicReport`.

---

## 2. Main Regions, Actions & Shell Relationships

1. **Period Selector (`InsightsPeriodSelector`):**
   - Compact (`< 720.dp`): Horizontally scrollable `LazyRow` of `VaultSectionChip` items (`minWidth = 56.dp`, `minHeight = 48.dp`) for `InsightsPeriod.entries`.
   - Expanded (`>= 720.dp`): Full-width segmented surface (`surfaceContainer`, `VaultRadii.Medium`, `4.dp` outer padding with `VaultRadii.Small` nested segments—strict `outer = inner + padding`).
   - Action: `onSelectPeriod(period)`.
2. **Source Filter Bar (`InsightsSourceFilterBar`):**
   - Two-option selector toggling `InsightsSourceFilter.ALL_SOURCES` (Local + Stream + Last.fm + ListenBrainz imports) vs. `InsightsSourceFilter.LOCAL_ONLY` (Local Vault + Stream).
   - Action: `onSelectSourceFilter(filter)`.
3. **Dismissible Periodic Report Banner (`PeriodicReportBannerCard`):**
   - Shown only when `uiState.pendingReportBanner != null`. Displays report type (`"Weekly Report Ready"` / `"Monthly Report Ready"`), date range + total plays, and `View` (`onOpenReport`) / `Dismiss` (`onDismissReportBanner`) actions.
4. **Core Analytics Cards (rendered when `summary.totalPlays > 0`):**
   - **`ComparativeHeroCard`:** Period plays headline, period-over-period delta chip (`playsDeltaPercent`), and daily comparison bar/sparkline chart (`insightsDailySeries`: current vs. previous equivalent period).
   - **`QuickFactsCard`:** Average daily plays + delta, most active day + play count, unique albums count + delta.
   - **`InsightsSummaryKpiCard`:** 2×2 metric tile grid (`Plays`, `Listening Time`, `Artists`, `Tracks`) with `"Local"` `VAULTED` badge and tabular mono numerals (`vaultMetricNumberStyle()`).
   - **`ListeningClockCard`:** Streak metrics (`currentStreakDays`, `longestStreakDays`, `activeDaysCount`) + 24-hour / 7-weekday `Canvas` distribution charts highlighting `peakHour` and `peakWeekday`.
   - **`MusicRatioCard`:** Plays-per-artist / plays-per-track / album concentration ratios with comparative deltas.
   - **`ListeningFingerprintCard`:** 5-axis normalized radar/bar visual (`consistency`, `discovery`, `variety`, `concentration`, `replay`, `0f..1f`), rendered only when `uiState.insightsFingerprint != null`.
   - **`DecadesAndGenresCard`:** Release decades histogram + top genres breakdown, rendered only when `insightsDecades.isNotEmpty() || insightsTopGenres.isNotEmpty()`.
   - **Rankings (`InsightsCompactRankingsSection` / `InsightsExpandedRankingsGrid`):**
     - Compact: Segmented tabs switching `Top Artists`, `Top Tracks`, `Top Albums`, plus discovery novelty summary (`insightsDiscovery`: new artists/albums/tracks %).
     - Expanded: Side-by-side multi-column rankings grid displaying Artists, Tracks, and Albums simultaneously.
   - **`RecentPlaysLedgerCard`:** Chronological list of `recentPlays` (`ListeningEvent`) with source badge (`LOCAL_VAULT`, `STREAM`, `LASTFM_IMPORT`, `LISTENBRAINZ_IMPORT`) and timestamp, rendered only when `recentPlays.isNotEmpty()`.

---

## 3. Applicable States

- **Zero Plays in Selected Period/Source (`summary.totalPlays == 0L`) `[Confirmed]`:** Renders `InsightsSummaryKpiCard` (zeroed tabular counters) followed by `VaultEmptyStateCard` (`VaultIconGlyph.INSIGHTS`) inviting the user to play tracks or import history. Hides charts, rankings, and ledger cleanly.
- **Partial Enrichment Data (`insightsDecades.isEmpty() && insightsTopGenres.isEmpty()`, or `insightsFingerprint == null`) `[Confirmed]`:** Gracefully omits unpopulated cards instead of showing empty broken charts.
- **No Previous-Period Baseline (`deltaMetrics == null` or `OVERALL` period) `[Confirmed]`:** Hides percentage delta badges cleanly without showing `NaN%` or `+0%` noise.
- **Pending Periodic Report Banner `[Confirmed]`:** Appears at top below filters; tapping `View` applies report period/source filter and marks report notified; tapping `Dismiss` clears and marks notified.
- **Populated State `[Confirmed]`:** Full adaptive card composition with `bottomPadding` clearing `MiniPlayerBar`.

---

## 4. Responsive, Accessibility & Implementation Requirements

- **Responsive:**
  - Compact (`< 720.dp`): Single-column `LazyColumn` with horizontal period chips and tabbed rankings (`ARTISTS` / `TRACKS` / `ALBUMS`).
  - Expanded (`>= 720.dp`): Full-width segmented period strip + paired 2-column rows (`ComparativeHero` 0.55f / `QuickFacts` 0.45f; `SummaryKpi` 0.42f / `ListeningClock` 0.58f; `MusicRatio` 1f / `Fingerprint` 1f) + 3-column rankings grid.
- **Accessibility & Colorblind Safety:**
  - Every chart (`Canvas`) provides a semantic summary `contentDescription` on its container so screen readers announce key values (peak hour, peak day, total plays, delta).
  - Never rely solely on green/red for positive/negative deltas; prefix explicit `+`/`-` signs and use `LocalVaultSemanticColors` (which automatically shift to Okabe-Ito hues under `VaultPalette.COLORBLIND`).
  - Every numeric KPI, percentage, duration, and chart axis label uses `fontFeatureSettings = "tnum"`.
  - All filter chips, report buttons, and ranking tabs meet `>= 48.dp` touch target height.
- **Architecture & File Boundaries:**
  - Decompose `InsightsScreen.kt` (currently ~446 lines) so each file (`InsightsScreen.kt`, `InsightsFilterControls.kt`, `InsightsCharts.kt`, `ListeningClockChart.kt`, `InsightsRankingsSection.kt`, `RecentPlaysLedgerCard.kt`) stays `<= 300` lines.
  - Keep synthetic preview datasets (populated 7d with deltas + empty zero-play period + pending weekly report banner) in `ui/fixtures/InsightsPreviewFixtures.kt`.

---

## 5. Carry-Forward Context

- **Shell & Routes:** Adaptive `product-customer` shell (`LIBRARY` / `EXPLORE` / `INSIGHTS` + `SETTINGS`), `< 720.dp` compact vs `>= 720.dp` expanded, `MiniPlayerBar` bottom padding contract.
- **Theme & Motion:** `VaultTheme` OKLCH 4-tier surfaces, `LocalVaultSemanticColors` (colorblind-safe), `LocalVaultThemeChromeConfig`, `VaultRadii`, `VaultMotion`, tabular `JetBrains Mono` numerics.
- **Established Screens:** Prompts 1–4 (`VaultScreen`, `PlaylistDetailView`, `ExploreScreen`, `MiniPlayerBar` + `FullPlayerSheet`) + Prompt 5 (`InsightsScreen`).
- **Shared State & Actions:** `VaultUiState` insights/report fields, `VaultShellActions` (`onSelectInsightsPeriod`, `onSelectInsightsSourceFilter`, `settings.onOpenPeriodicReport`, `settings.onDismissReportBanner`).
- **Stack Invariants:** KMP `commonMain`, Koin, `collectAsStateWithLifecycle()` at root Route, `ImmutableList`, 4/8dp grid, `>= 48.dp` touch targets, `<= 300`-line files.

## 6. Change Boundary

- **Adds / Updates in This Step:** Decomposed `InsightsScreen.kt`, `InsightsFilterControls.kt`, `InsightsCharts.kt`, `ListeningClockChart.kt`, `InsightsRankingsSection.kt`, `RecentPlaysLedgerCard.kt`, and synthetic Insights preview fixtures.
- **May Change Shared Decisions:** None. Do NOT add cloud sync or export-as-image sharing features not backed by `LocalAnalyticsEngine` or `ScreenActions`.
