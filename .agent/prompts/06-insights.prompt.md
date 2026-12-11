# Prompt 6 — Offline Listening Insights & Charts (`VaultDestination.INSIGHTS`)

Refactor the **Insights** screen (`composeApp/src/commonMain/kotlin/dev/yesandbox/ytmvault/ui/screens/InsightsScreen.kt` + `ListeningClockChart.kt` so each file stays `<= 250` lines) into an expressive, 100% offline Last.fm-style analytics dashboard computed from SQLite `listening_events`.

## 1. Screen Identity & Verified Bindings

- **Destination:** `VaultDestination.INSIGHTS`.
- **User Goal:** Explore personal listening habits across 6 time windows (`7d`, `1m`, `3m`, `6m`, `1y`, `overall`) completely offline — totals, streaks, listening clock, ranked charts, and unified play ledger.
- **State Inputs (`VaultUiState`):** `insightsPeriod`, `listeningSummary` (`totalPlays`, `uniqueArtists`, `uniqueTracks`, `totalDurationSec`), `topArtists: ImmutableList<ArtistPlayStat>`, `topTracks: ImmutableList<TrackPlayStat>`, `topAlbums: ImmutableList<AlbumPlayStat>`, `recentPlays: ImmutableList<ListeningEvent>`, `listeningStreaks` (`currentStreakDays`, `longestStreakDays`, `activeDaysCount`), `listeningClock` (`hourlyCounts` 24 buckets, `weekdayCounts` 7 buckets, `peakHour`, `peakWeekday`).
- **Action Callbacks (`VaultShellActions`):** `onSelectInsightsPeriod`.

## 2. Layout Regions & Data Visualizations

1. **Period Selector Row:**
   - Horizontal scrollable pill row (`LazyRow` with subtle edge spacing/peek affordance on compact; full inline segmented strip on expanded) for `InsightsPeriod.entries` (`7d`, `1m`, `3m`, `6m`, `1y`, `overall`). Tapping calls `onSelectInsightsPeriod`.
2. **Summary KPI Band (`surfaceContainer` card):**
   - 4 tabular (`tnum`) metrics: `Plays`, `Listening Time` (`Xh Ym`), `Artists`, `Tracks`.
3. **Streaks & Listening Clock (`ListeningClockChart.kt`):**
   - 4 tabular metrics: `Current Streak` (`Nd`), `Longest Streak` (`Nd`), `Active Days` (`activeDaysCount`), `Peak Window` (`HH:00 · Day`).
   - **Pure-Compose `Canvas` Activity Charts (no extra chart libraries):**
     - **24-Hour Listening Clock bar chart** plotting `listeningClock.hourlyCounts` with peak hour highlighted in `MaterialTheme.colorScheme.primary`, subtle `00 / 06 / 12 / 18` axis labels (`tnum`).
     - **7-Weekday bar strip** (`Mon`..`Sun`) plotting `listeningClock.weekdayCounts` with `peakWeekday` highlighted.
     - Both charts provide concise accessibility summary descriptions via `Modifier.semantics { contentDescription = ... }`.
4. **Ranked Charts (`Top Artists`, `Top Tracks`, `Top Albums`):**
   - On compact (`< 720.dp`), clean local segmented tab (`Artists` | `Tracks` | `Albums`) or stacked sections with `#1..#10` tabular rank badges, proportional horizontal bars (`surfaceContainerHigh` track + `primary` fill), title, subtitle (duration or artist), and tabular `"N plays"`.
   - On expanded (`>= 720.dp`), multi-column card grid showing `Top Artists`, `Top Tracks`, and `Top Albums` side by side without excessive vertical scrolling.
5. **Recent Plays Ledger (`recentPlays`):**
   - Unified feed showing `trackTitle`, `artistName`, optional `albumTitle`, short source provenance badge (`LOCAL_VAULT` -> `vaulted`, `STREAM` -> neutral, `LASTFM_IMPORT` -> `info`), and tabular date/time from `playedAt`.

## 3. Applicable States

- **Empty Window (`listeningSummary.totalPlays == 0L`):** Keep the Period Selector and zeroed Summary KPI Band visible, followed by a helpful `VaultEmptyStateCard` explaining the Last.fm playback threshold (`>= 50%` or `>= 4 minutes`) and mentioning Last.fm history import in **Settings**.
- **Partial Data (e.g., `topAlbums.isEmpty()` or `hourlyCounts.isEmpty()`):** Gracefully hide empty sub-charts without crashing or dividing by zero (`coerceAtLeast(1L)`).
- **Populated:** Full KPIs, streaks, 24h/7d clock charts, ranked lists, and recent plays.

## 4. Responsive & Accessibility Behavior

- Compact: single-column scroll with segmented rankings to reduce scroll fatigue.
- Expanded (`>= 720.dp`): 2-column top row (Summary + Streaks/Clock) and 2- or 3-column rankings grid above Recent Plays.
- All numeric metrics strictly `fontFeatureSettings = "tnum"`; color contrast WCAG AA/AAA across all 18 Tablyn palettes.

## Carry-Forward Context

- **Shell & Routes:** Adaptive 5-tab shell (`720.dp` breakpoint).
- **Theme & Tokens:** Full Tablyn OKLCH theme, `LocalVaultSemanticColors`, `VaultTypography` (`tnum`).
- **Implemented Screens:** Prompts 0–5 + Prompt 6 Insights.

## Change Boundary

- **Adds / Updates:** `InsightsScreen.kt`, `ListeningClockChart.kt`, Insights preview fixtures.
- **Locked Shared Decisions:** Do NOT change `LocalAnalyticsEngine`, `AnalyticsPeriod`, or add third-party charting dependencies.
