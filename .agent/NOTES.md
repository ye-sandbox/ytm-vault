# NOTES.md — Active Contracts and Runtime Memory

> Stores active runtime contracts, open technical debt, and critical gotchas.
> Historical architectural decisions live in [`docs/adr/decisions.md`](../docs/adr/decisions.md).

---

## How to Use this File

1. Read before planning. Active contracts and gotchas here take precedence over unstated defaults.
2. Keep this file lean: record only active contracts, open debt, and non-obvious gotchas.
3. **CRITICAL INVARIANT:** NEVER create task-specific headings (e.g., `## [Task XX.Y] Description`) in `NOTES.md`. Task history lives in `git log` and `.agent/ARCHIVE.md`; architectural decisions append to [`docs/adr/decisions.md`](../docs/adr/decisions.md).

---

## Active Contracts

| Channel / Route / Interface | Producer | Consumer | Schema / Protocol | Notes |
|---|---|---|---|---|
| `YouTubeMediaProvider` | Extractor adapter (`NewPipe` / `InnerTube` / Desktop `yt-dlp`) | `sync`, `downloader`, `autoheal`, `explore` | Kotlin interface (`search`, `fetchPlaylist`, `resolveAudioStream`) | Isolates InnerTube/PO-Token churn from domain logic; mocked in all unit tests |
| `AuthSessionVault` | WebView cookie capture | `YouTubeMediaProvider` | `SAPISID`, `__Secure-3PAPISID`, `HSID`, `SSID`, `APISID`, `SID`, `X-Goog-AuthUser` | Stored in OS Keystore/Keychain; computes `SAPISIDHASH` header; optional for public playlists |
| `ImmutableSyncEngine` | Playlist diff service | `SQLite WAL` + `LazyDownloadQueue` | Additive/tombstone diff on `playlists`, `tracks`, `playlist_items` | Never removes tracks missing upstream; marks `UNAVAILABLE_ON_YT` + `removed_from_remote_at` |
| `LazyDownloadQueue` | Background worker (`WorkManager` / Desktop coroutine) | `/vault/audio/*.opus` + `SQLite` | `download_jobs` (`PENDING/RUNNING/DONE/FAILED/PAUSED`) | Concurrency `1`, `2-6s` jitter, max `3` retries w/ full jitter, unauthenticated stream first |
| `VaultExportImport` | `portability` module | Local filesystem / share sheet | `.ytvault.json` (v1), `.ytvault.zip`, `.m3u8`, `.csv` | See [ADR-001 §4](../docs/adr/decisions.md#4-portable-manifest-contract-ytvaultjson-v1) |
| `WifiPeerSync` | Ephemeral LAN HTTP server | Paired Android/Desktop client | JSON manifest diff + binary `.opus`/`.m4a` range transfer | LAN-only pairing via QR/short-lived PIN; chunked `<= 1,000` manifest rows |
| `LastFmScrobbleClient` | `scrobbler` Ktor client + OS Keystore | `scrobble_outbox` + `listening_events` | Last.fm API 2.0 (`auth.getSession`, `track.updateNowPlaying`, `track.scrobble` <= 50/batch, `user.getRecentTracks` <= 200/page) | `session_key` stored in OS Keystore/Keychain; MD5 `api_sig`; 14-day scrobble window |
| `LocalAnalyticsEngine` | `analytics` domain service | UI Stats / Insights views | Indexed SQLite aggregations on `listening_events` (`7d`, `1m`, `3m`, `6m`, `1y`, `overall`) | 100% offline; unifies `LOCAL_VAULT`, `STREAM`, and `LASTFM_IMPORT` events |
| `CatalogProvider` / `AudioSourceProvider` | `DeezerPublicCatalogClient`, `YouTubeMediaProvider` | `MetadataEnrichmentPipeline`, `SpotifyPlaylistImporter`, `downloader` | `CatalogTrack` / `CatalogPlaylist` vs `AudioStream` | `YouTubeMediaProvider` bridges both interfaces for backwards compatibility |
| `MetadataEnrichmentPipeline` | `DeezerPublicCatalogClient` + `MusicBrainzEnricher` + `CoverArtArchiveClient` | `tracks` SQLite table + `AudioMetadataTagger` | Persists `release_year`, `genre`, `isrc`, `mbid`, `hd_cover_url`, `metadata_source`, `metadata_enriched_at` | Re-tags local `.opus`/`.m4a` files and updates `file_sha256` when `retagLocalAudio = true` |
| `SpotifyPlaylistImporter` | Spotify OAuth2 PKCE + Web API | `YouTubeMediaProvider` + `AutoHealMatcher` + `VaultRepository` | `buildAuthorizeUrl`, `exchangeAuthorizationCode`, `importPlaylist` | Resolves Spotify tracks to YT `video_id` and persists ISRC/year/HD cover |
| `ListenBrainzScrobbleClient` | `catalog` Ktor client | ListenBrainz v1 API (`/1/submit-listens`) | `playing_now`, `single`, `import` with `Authorization: Token <token>` | Optional scrobble target alongside Last.fm |

---

## Gotchas & Pitfalls

- **Official YTM Offline Storage Cannot Be Reused:** Official Android `.exo` chunks and Web IndexedDB caches are sandboxed, fragmented, and encrypted/tied to the official client lifecycle; always download self-contained streams into `/vault/audio/`.
- **Google Brand Accounts:** Google accounts with multiple YouTube channels/Brand Accounts can fail library sync or stream requests unless `X-Goog-AuthUser` / `pageId` is captured alongside session cookies during WebView login.
- **OAuth Device Flow Restrictions:** Since late 2024, Google blocks generic shared OAuth client IDs for third-party YTM access; in-app WebView cookie auth (`SAPISIDHASH`) is the primary personal auth path, with optional user-owned Google Cloud TV/Limited Input OAuth.
- **SQLite Lock Contention:** Always configure `PRAGMA journal_mode = WAL`, `busy_timeout = 5000`, `foreign_keys = ON`, and start write transactions with `BEGIN IMMEDIATE` to prevent `SQLITE_BUSY` errors bypassing `busy_timeout`.
- **Android Dependencies Prohibited by Organization Policy:** Do not introduce XML Views/Fragments, `material-icons-extended`, `Volley`, or `HttpURLConnection` when scaffolding Gradle modules in Task `[00.1]`.

---

## Deliberate Technical Debt

| Debt | Rationale | Revisit When |
|---|---|---|
| iOS target omitted from initial build matrix | User targets Android, Windows, and Linux first; KMP structure keeps iOS viable later | If iOS support is requested post-MVP |
| Wi-Fi P2P sync uses LAN pairing before TLS/mTLS automation | Keeps Epic `[05.x]` simple for personal home Wi-Fi; token/PIN + SHA-256 verification covers integrity | Before exposing any sync endpoint outside trusted LAN |
| Desktop fallback may invoke local `yt-dlp` binary | Shields Desktop from sudden YouTube JS signature changes while pure-Kotlin extractor catches up | Once pure-Kotlin extractor passes stability benchmarks |
