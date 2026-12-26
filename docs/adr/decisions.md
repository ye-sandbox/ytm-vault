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
3. Keep long specifications and diagrams in a dedicated section of this diary. Link the decision summary to that section.
4. In `.agent/NOTES.md`, maintain only **Active Contracts** and link to this file for background rationale.

---

## Cumulative Decisions

### [2026-12-08] ADR-001: Cross-Platform Mobile-First Stack and Authorial UI

- **Context:** Target personal-use application covering Android (mobile-first), Windows, and Linux, with an original UI designed around an offline music vault rather than cloning YouTube Music or Spotify layouts.
- **Decision:** Build from scratch in **Kotlin (`>= 2.0`) + Kotlin Multiplatform (KMP) + Compose Multiplatform (CMP)** with **Media3/ExoPlayer + WorkManager** on Android (`targetSdk >= 36`) and **`mpv`/`vlcj`** on Desktop JVM. Isolate YouTube InnerTube/stream extraction behind a pluggable `YouTubeMediaProvider` domain interface. See [ADR-001 Architecture Specification](#adr-001-architecture-specification).
- **Alternatives Considered:** Forking `Metrolist` or `SimpMusic` (rejected: large existing codebase tied to YTM/Spotify UI conventions); TypeScript/React Native + Electron with `youtubei.js` (rejected: weaker Android background media service, WorkManager, and Media3 integration); Flutter (rejected: smaller InnerTube/NewPipe ecosystem compared to JVM/Kotlin).
- **Consequences:** Single shared domain, persistence, and Compose UI codebase across Android, Windows, and Linux; extractor implementations (`NewPipeExtractor`, InnerTube Ktor client, optional Desktop `yt-dlp` fallback) can be swapped or updated independently of app business logic.

### [2026-12-08] ADR-002: Immutable Offline Vault and Tombstone-First Sync

- **Context:** Official YouTube Music and many third-party clients perform destructive playlist sync and store encrypted `.exo` or sandboxed player cache segments, causing downloaded tracks to disappear or become unplayable when upstream videos are deleted, made private, or geo-blocked.
- **Decision:** Use **SQLite 3** (`WAL`, `busy_timeout = 5000`, `foreign_keys = ON`, `BEGIN IMMEDIATE`, FTS5) as the local source of truth. Playlist sync is strictly **additive/tombstone-first**: missing remote tracks are marked `remote_status = UNAVAILABLE_ON_YT` with `removed_from_remote_at` (UTC RFC 3339) and never deleted locally unless explicitly removed by the user. Downloaded audio is stored as self-contained `.opus`/`.m4a` files with embedded tags and artwork in a permanent `/vault/` directory outside temporary player caches. See [ADR-001 §3](#3-sqlite-3-mandatory-configuration--draft-schema) and [§4](#4-portable-manifest-contract-ytvaultjson-v1).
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

---

## ADR-001 Architecture Specification

> Specification for [ADR-001](#2026-12-08-adr-001-cross-platform-mobile-first-stack-and-authorial-ui) covering the 6 core modules, SQLite schema, immutable sync rules, lazy download pipeline, and portable `.ytvault.json` / `.ytvault.zip` format.

---

### 1. System Topology (Mobile-First + Desktop)

```mermaid
flowchart TB
    UI["Compose Multiplatform UI (Android / Windows / Linux)"]
    Auth["1. Auth & Session Vault (WebView + OS Keystore)"]
    Sync["2. Immutable Sync Engine (Diff + Tombstones)"]
    Queue["3. Lazy Download Queue (Single Worker + Jitter)"]
    Heal["4. Auto-Heal Matcher (Metadata Fallback)"]
    Peer["5. Wi-Fi P2P Sync (LAN HTTP Diff + Blob Transfer)"]
    Export["6. Playlist Exporter / Importer (.ytvault.json / .zip / .m3u8)"]
    Provider["YouTubeMediaProvider Interface (InnerTube / NewPipe / yt-dlp)"]
    DB[("SQLite 3 WAL + FTS5")]
    Vault[("Permanent Media Vault (/vault/audio & /vault/covers)")]

    UI --> Auth
    UI --> Sync
    UI --> Queue
    UI --> Export
    UI --> Peer

    Auth --> Provider
    Sync --> Provider
    Sync --> DB
    Sync --> Queue
    Queue --> Provider
    Queue --> Heal
    Heal --> Provider
    Queue --> Vault
    Queue --> DB
    Export --> DB
    Export --> Vault
    Peer --> DB
    Peer --> Vault
```

---

### 2. Module Responsibilities

1. **Auth & Session Vault (`auth`):**
   - Embedded WebView opens `music.youtube.com` for standard Google authentication (including 2FA/Passkey; the application never reads raw passwords).
   - Captures `SAPISID`, `__Secure-3PAPISID`, `HSID`, `SSID`, `APISID`, `SID`, and active channel identifiers (`X-Goog-AuthUser` / `pageId`).
   - Persists secrets in Android Keystore / Desktop Keychain (`SecretService` on Linux, Credential Manager on Windows).
   - Generates `Authorization: SAPISIDHASH <unix_ts>_<sha1>` for authenticated InnerTube requests; supports anonymous mode for public playlists.

2. **Immutable Sync Engine (`sync`):**
   - Synchronizes selected remote playlists (`offline_enabled = true`) into SQLite without ever deleting tracks removed upstream.
   - Tracks missing from the remote response are marked `remote_status = UNAVAILABLE_ON_YT` with `removed_from_remote_at` (UTC RFC 3339) and remain playable in the local playlist.
   - Only explicit user deletion inside the app sets `deleted_by_user_locally = true`; physical audio deletion checks reference counts across all playlists and favorites.

3. **Lazy Download Queue (`downloader`):**
   - Persists jobs in SQLite (`download_jobs`) and executes on Android via `WorkManager` (constraints: Wi-Fi-only toggle, battery-not-low) and on Desktop via a bounded coroutine worker.
   - Concurrency capped at `1` active track with `2–6s` randomized jitter between downloads and bounded retries (`max_attempts = 3`, exponential backoff + full jitter, honoring `Retry-After`).
   - **Cookie Decoupling:** Attempts unauthenticated public stream resolution first; falls back to session cookies only for private, age-restricted, or account-gated streams.
   - Writes real `.opus` or `.m4a` files with embedded metadata and cover art into `/vault/audio/<video_id>.<ext>`.

4. **Auto-Heal Matcher (`autoheal`):**
   - Triggered when a track marked for offline sync becomes `UNAVAILABLE_ON_YT` while `local_audio_path IS NULL` (or during manifest import if an original `video_id` is dead).
   - Queries `YouTubeMediaProvider` using stored `title`, `artists`, and `duration_sec` (±5s tolerance), binds the replacement `replacement_video_id`, and enqueues the download.

5. **Wi-Fi P2P Vault Sync (`peersync`):**
   - Opens an ephemeral local HTTP server on LAN paired via QR code / short-lived PIN.
   - Exchanges playlist/track manifest diffs (chunked `<= 1,000` records) and transfers only missing `.opus`/`.m4a` and cover files directly between Android, Windows, and Linux.

6. **Playlist Exporter & Importer (`portability`):**
   - **Export:**
     - `.ytvault.json`: lightweight UTF-8 JSON manifest with playlist metadata + full ordered track list.
     - `.m3u8`: standard extended M3U pointing to local audio files (interoperable with VLC, Poweramp, Foobar2000).
     - `.ytvault.zip`: self-contained archive containing `manifest.ytvault.json`, `audio/*`, and `covers/*`.
   - **Import:**
     - Accepts `.ytvault.json`, `.ytvault.zip`, `.m3u/.m3u8`, `.csv`, or a YouTube Music playlist URL.
     - Reuses existing local vault tracks by `video_id` or content hash, restores bundled audio directly from `.zip`, enqueues missing tracks in the lazy queue, and invokes Auto-Heal for dead `video_id` entries.

---

### 3. SQLite 3 Mandatory Configuration & Draft Schema

Every connection MUST apply:

```sql
PRAGMA journal_mode = WAL;
PRAGMA busy_timeout = 5000;
PRAGMA foreign_keys = ON;
PRAGMA synchronous = NORMAL;
PRAGMA temp_store = MEMORY;
PRAGMA journal_size_limit = 67108864;
```

All write transactions MUST begin with `BEGIN IMMEDIATE`. Public/primary IDs use **UUIDv7**; timestamps use **UTC RFC 3339** (`YYYY-MM-DDTHH:MM:SSZ`).

```sql
CREATE TABLE playlists (
    id TEXT PRIMARY KEY,                     -- UUIDv7
    yt_browse_id TEXT UNIQUE,                -- nullable for local-only playlists
    title TEXT NOT NULL,
    description TEXT,
    cover_local_path TEXT,
    sync_mode TEXT NOT NULL DEFAULT 'MANUAL', -- MANUAL | AUTO_OFFLINE
    auto_heal_enabled INTEGER NOT NULL DEFAULT 1,
    last_synced_at TEXT,                     -- UTC RFC 3339
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE tracks (
    video_id TEXT PRIMARY KEY,
    replacement_video_id TEXT,
    title TEXT NOT NULL,
    artists_json TEXT NOT NULL,              -- JSON array of strings
    album TEXT,
    duration_sec INTEGER NOT NULL,
    thumbnail_url TEXT,
    remote_status TEXT NOT NULL DEFAULT 'AVAILABLE', -- AVAILABLE | UNAVAILABLE_ON_YT | REPLACED
    local_audio_path TEXT,
    local_cover_path TEXT,
    audio_codec TEXT,
    bitrate_kbps INTEGER,
    file_sha256 TEXT,
    downloaded_at TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE playlist_items (
    id TEXT PRIMARY KEY,                     -- UUIDv7
    playlist_id TEXT NOT NULL REFERENCES playlists(id) ON DELETE CASCADE,
    video_id TEXT NOT NULL REFERENCES tracks(video_id),
    position INTEGER NOT NULL,
    origin TEXT NOT NULL DEFAULT 'REMOTE_SYNC', -- REMOTE_SYNC | LOCAL_USER | IMPORTED
    added_at TEXT NOT NULL,
    removed_from_remote_at TEXT,             -- non-null when vanished on YT (tombstone)
    deleted_by_user_locally INTEGER NOT NULL DEFAULT 0,
    UNIQUE(playlist_id, video_id)
);

CREATE TABLE download_jobs (
    id TEXT PRIMARY KEY,                     -- UUIDv7
    video_id TEXT NOT NULL UNIQUE REFERENCES tracks(video_id) ON DELETE CASCADE,
    status TEXT NOT NULL DEFAULT 'PENDING',  -- PENDING | RUNNING | DONE | FAILED | PAUSED
    priority INTEGER NOT NULL DEFAULT 0,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    next_retry_at TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE VIRTUAL TABLE tracks_fts USING fts5(
    video_id UNINDEXED,
    title,
    artists_json,
    album,
    content='tracks',
    content_rowid='rowid'
);
```

---

### 4. Portable Manifest Contract (`.ytvault.json` v1)

```json
{
  "schema_version": 1,
  "exported_at": "2026-12-08T14:00:00Z",
  "playlist": {
    "id": "019446a2-0000-7000-8000-000000000001",
    "yt_browse_id": "VLPL...",
    "title": "Favoritas Offline",
    "description": "Preserved offline collection",
    "sync_mode": "AUTO_OFFLINE"
  },
  "tracks": [
    {
      "position": 0,
      "video_id": "dQw4w9WgXcQ",
      "replacement_video_id": null,
      "title": "Example Track",
      "artists": ["Artist Name"],
      "album": "Album Name",
      "duration_sec": 213,
      "remote_status": "UNAVAILABLE_ON_YT",
      "removed_from_remote_at": "2026-12-01T10:15:00Z",
      "bundled_audio_relpath": "audio/dQw4w9WgXcQ.opus",
      "bundled_cover_relpath": "covers/dQw4w9WgXcQ.jpg",
      "file_sha256": "..."
    }
  ]
}
```

---

### 5. UI Navigation Pillars (Authorial Mobile-First Layout)

- **Vault (Default Home):** Offline-first collections showing preservation health (`downloaded / total · queued · preserved after YT deletion`), 1-tap offline sync toggle, and 1-tap Export/Import.
- **Explore (YTM Account):** Authenticated home feed, Quick Picks, mixes, and search with *"Save to Vault"* action on any playlist or album.
- **Queue & Sync:** Transparent lazy download queue (pause/resume, Wi-Fi-only toggle, prioritize next) and Wi-Fi P2P device pairing (`Android <-> Windows/Linux`).
- **Mini-Player & Full Player:** Persistent bottom bar optimized for thumb reach on Android, expanding to a distraction-free player with synced lyrics, equalizer, and offline/preservation badge.
