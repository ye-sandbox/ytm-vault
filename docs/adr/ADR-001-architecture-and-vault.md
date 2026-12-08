# ADR-001: ytm-vault Architecture & Specification

> Companion specification to [`docs/adr/decisions.md`](decisions.md) covering the 6 core modules, SQLite schema, immutable sync rules, lazy download pipeline, and portable `.ytvault.json` / `.ytvault.zip` format.

---

## 1. System Topology (Mobile-First + Desktop)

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

## 2. Module Responsibilities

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

## 3. SQLite 3 Mandatory Configuration & Draft Schema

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

## 4. Portable Manifest Contract (`.ytvault.json` v1)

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

## 5. UI Navigation Pillars (Authorial Mobile-First Layout)

- **Vault (Default Home):** Offline-first collections showing preservation health (`downloaded / total · queued · preserved after YT deletion`), 1-tap offline sync toggle, and 1-tap Export/Import.
- **Explore (YTM Account):** Authenticated home feed, Quick Picks, mixes, and search with *"Save to Vault"* action on any playlist or album.
- **Queue & Sync:** Transparent lazy download queue (pause/resume, Wi-Fi-only toggle, prioritize next) and Wi-Fi P2P device pairing (`Android <-> Windows/Linux`).
- **Mini-Player & Full Player:** Persistent bottom bar optimized for thumb reach on Android, expanding to a distraction-free player with synced lyrics, equalizer, and offline/preservation badge.
