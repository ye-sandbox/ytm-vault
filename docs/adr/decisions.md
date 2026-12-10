---
author_type: agent
author: Architecture & Planning Session
reviewed_by: Human Lead
date: 2026-12-08
status: accepted
type: architectural-decision-log
---

# Architectural Decisions Log

> **Progressive Disclosure:** Historical and cumulative decisions live here so AI agents do not load them into working context on every interaction.
> Active runtime contracts stay in [`.agent/NOTES.md`](../../.agent/NOTES.md).

---

## How to Record Architectural Decisions

1. When a substantive design decision or trade-off is approved, append it here chronologically.
2. Maintain decisions compact and falsifiable using the canonical schema below.
3. If an extraordinary architectural decision requires a massive specification or complex C4 diagrams, create an attachment at `docs/adr/ADR-XXX-<name>.md` and link it directly from the entry here.
4. In `.agent/NOTES.md`, maintain only **Active Contracts** and link to this file for background rationale.

---

## Cumulative Decisions

### [2026-12-08] ADR-001: Cross-Platform Mobile-First Stack and Authorial UI

- **Context:** Target personal-use application covering Android (mobile-first), Windows, and Linux, with an original UI designed around an offline music vault rather than cloning YouTube Music or Spotify layouts.
- **Decision:** Build from scratch in **Kotlin (`>= 2.0`) + Kotlin Multiplatform (KMP) + Compose Multiplatform (CMP)** with **Media3/ExoPlayer + WorkManager** on Android (`targetSdk >= 36`) and **`mpv`/`vlcj`** on Desktop JVM. Isolate YouTube InnerTube/stream extraction behind a pluggable `YouTubeMediaProvider` domain interface. See [ADR-001 Architecture Specification](ADR-001-architecture-and-vault.md).
- **Alternatives Considered:** Forking `Metrolist` or `SimpMusic` (rejected: large existing codebase tied to YTM/Spotify UI conventions); TypeScript/React Native + Electron with `youtubei.js` (rejected: weaker Android background media service, WorkManager, and Media3 integration); Flutter (rejected: smaller InnerTube/NewPipe ecosystem compared to JVM/Kotlin).
- **Consequences:** Single shared domain, persistence, and Compose UI codebase across Android, Windows, and Linux; extractor implementations (`NewPipeExtractor`, InnerTube Ktor client, optional Desktop `yt-dlp` fallback) can be swapped or updated independently of app business logic.

### [2026-12-08] ADR-002: Immutable Offline Vault and Tombstone-First Sync

- **Context:** Official YouTube Music and many third-party clients perform destructive playlist sync and store encrypted `.exo` or sandboxed player cache segments, causing downloaded tracks to disappear or become unplayable when upstream videos are deleted, made private, or geo-blocked.
- **Decision:** Use **SQLite 3** (`WAL`, `busy_timeout = 5000`, `foreign_keys = ON`, `BEGIN IMMEDIATE`, FTS5) as the local source of truth. Playlist sync is strictly **additive/tombstone-first**: missing remote tracks are marked `remote_status = UNAVAILABLE_ON_YT` with `removed_from_remote_at` (UTC RFC 3339) and never deleted locally unless explicitly removed by the user. Downloaded audio is stored as self-contained `.opus`/`.m4a` files with embedded tags and artwork in a permanent `/vault/` directory outside temporary player caches. See [ADR-001 §3–§4](ADR-001-architecture-and-vault.md).
- **Alternatives Considered:** Mirroring remote playlist state directly; reusing official YouTube Music `.exo` / browser IndexedDB caches (infeasible due to platform sandboxing and encryption, and still vulnerable to server-side invalidation).
- **Consequences:** Locally preserved tracks remain playable forever regardless of YouTube takedowns; storage usage grows until the user explicitly deletes tracks from the local vault.

### [2026-12-08] ADR-003: WebView Session Vault, Decoupled Lazy Queue, and Auto-Heal

- **Context:** Account login unlocks private playlists, Liked Songs, and personalized recommendations, while bulk authenticated downloading risks triggering Google anti-bot or account rate limits, and upstream tracks can vanish before a download finishes.
- **Decision:** Authenticate optionally via an in-app **WebView** on `music.youtube.com` capturing session cookies (`SAPISID`, `__Secure-3PAPISID`, `HSID`, `SSID`, `APISID`, `SID`, and `X-Goog-AuthUser`) into OS secure storage (Android Keystore / Desktop Keychain) to compute `SAPISIDHASH` headers. Decouple downloading via a persistent **single-concurrency lazy queue** (jittered delays, bounded retries with max 3 attempts and full jitter, Wi-Fi-only option, public unauthenticated stream resolution first with authenticated fallback only for private/restricted/Premium items). Add **Auto-Heal** metadata matching (`title + artists + duration_sec ±5s`) if an un-downloaded track disappears upstream.
- **Alternatives Considered:** Shared third-party OAuth credentials (broken since Nov 2024 Google Cloud TV/Limited Input restrictions); high-concurrency parallel downloader (high anti-bot risk).
- **Consequences:** Personal recommendations and private playlists remain available with minimal risk to the primary Google account; initial large playlist downloads take longer intentionally due to lazy pacing.

### [2026-12-08] ADR-004: Portable Playlist Export/Import and Wi-Fi P2P Vault Sync

- **Context:** Users need effortless backup/restore of playlists across devices and protection against device loss without re-downloading entire libraries from YouTube.
- **Decision:** Support two-tier export/import: (1) lightweight **`.ytvault.json`** manifest (+ `.m3u8` / `.csv` compatibility) with full track metadata enabling local deduplication and Auto-Heal on import, and (2) self-contained **`.ytvault.zip`** offline archives bundling the manifest, audio files, and cover art. Add **local Wi-Fi P2P sync** via an ephemeral LAN HTTP endpoint paired by QR/PIN to exchange SQLite diffs and missing `.opus`/`.m4a` blobs directly between Android, Windows, and Linux.
- **Alternatives Considered:** Mandatory cloud server / S3 backend (unnecessary infrastructure overhead for personal single-user usage; can be added later as an optional sync target).
- **Consequences:** Playlists and audio files remain fully portable and recoverable across devices even offline or after upstream video removal.

### [2026-12-10] ADR-005: Last.fm Scrobbling, Historical Import, and Local Listening Analytics

- **Context:** Users want direct Last.fm integration (Now Playing + resilient scrobbling) alongside Last.fm-style listening metrics (Top Artists, Top Tracks, Top Albums, Recent Tracks, listening clock, and streaks) calculated locally without requiring an internet connection or exposing credentials in SQLite. Users also want to import their existing Last.fm scrobble history so local metrics reflect their full listening history from day one.
- **Decision:**
  1. **Local Listening Ledger (`listening_events`):** Record every valid playback event (standard Last.fm threshold: `>= 50%` of track duration or `>= 4 minutes`, UTC RFC 3339 `played_at`) in SQLite WAL. Store canonical `track_title`, `artist_name`, `album_title`, `duration_listened_sec`, `source` (`LOCAL_VAULT | STREAM | LASTFM_IMPORT`), and a nullable `video_id` (`REFERENCES tracks(video_id) ON DELETE SET NULL`) so imported Last.fm history and local vault plays unify cleanly under one analytics schema.
  2. **Local Analytics Engine (`LocalAnalyticsEngine`):** Compute period-filtered rankings (`7d`, `1m`, `3m`, `6m`, `1y`, `overall`), total listening time, streaks, and hourly/weekday distribution directly via indexed SQLite queries, with optional YouTube noise normalization (e.g., `" - Topic"`, `"(Official Video)"`).
  3. **Direct Last.fm Integration (`LastFmScrobbleClient`):** Authenticate via Last.fm Web/Desktop Auth (`auth.getToken` → browser approval → `auth.getSession` signed with MD5 `api_sig`) using Ktor Client, persisting `session_key` and API credentials in OS secure storage (Android Keystore / Desktop Keychain), never in SQLite.
  4. **Offline-First Scrobble Outbox (`scrobble_outbox`):** Enqueue local plays as `PENDING` and flush batches via `track.scrobble` (up to 50 items per request) when online, honoring Last.fm's 14-day scrobble window (`EXPIRED` if older) and sending `track.updateNowPlaying` for live online plays.
  5. **Historical Import:** Support paginated, idempotent import from Last.fm `user.getRecentTracks` (up to 200 tracks/page, deduplicated by `(played_at, artist_name, track_title)`) into `listening_events` with `source = 'LASTFM_IMPORT'`.
- **Alternatives Considered:** Storing analytics only in Last.fm's cloud (fails offline and locks historical metrics to an external API); requiring `video_id` to be non-null on `listening_events` (breaks historical Last.fm imports for tracks not yet in the local vault).
- **Consequences:** Rich listening analytics work 100% offline, offline playback scrobbles reliably once connectivity returns, and existing Last.fm users retain their full historical stats inside `ytm-vault`.
