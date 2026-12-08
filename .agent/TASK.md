# TASK.md — Current Task and Roadmap

> WHAT to do now. Detailed history lives in `git log`. User requests during conversation
> take precedence — report discrepancies before acting.

---

## Active Task

### [01.1] Domain Schema & Immutable Sync Engine

Implement the core domain repositories and additive/tombstone-first playlist synchronization engine backed by SQLite 3 WAL + FTS5, ensuring upstream deletions preserve local tracks (`UNAVAILABLE_ON_YT`).

- [ ] Expand `VaultDatabase.sq` queries for `playlists`, `tracks`, `playlist_items`, and `download_jobs` (using `BEGIN IMMEDIATE` write transactions and chunked batching `<= 1,000` rows).
- [ ] Implement `VaultRepository` and `ImmutableSyncEngine` (additive insert/update, `removed_from_remote_at` tombstone marking, explicit local-only deletion with ref-count safety).
- [ ] Write hermetic unit and SQLite WAL integration tests covering track removal upstream, re-appearance upstream, and multi-playlist shared track retention.
- [ ] Verify `./gradlew allTests detekt ktlintCheck` and `git diff --check` exit 0.

---

## Completed Tasks Log

| Task | Title | Commit(s) | Date |
|---|---|---|---|
| [00.0] | Initial greenfield scaffolding & architecture documentation | `5fa70d3` | 2026-12-08 |
| [00.1] | Project Bootstrap & Stack Setup | `HEAD` | 2026-12-08 |

---

## Backlog (Upcoming, in priority order)

- [ ] **[01.2]** Playlist Exporter & Importer (`portability`): Implement `.ytvault.json` (v1), `.m3u8`, `.csv`, and self-contained `.ytvault.zip` export/import with local vault deduplication.
- [ ] **[02.1]** Pluggable `YouTubeMediaProvider` & Auth Session Vault: Implement in-app WebView login for `music.youtube.com` (`SAPISID`/`__Secure-3PAPISID`/`X-Goog-AuthUser` in OS Keystore/Keychain, `SAPISIDHASH` signing) and InnerTube/NewPipe adapter (+ optional Desktop `yt-dlp` fallback).
- [ ] **[03.1]** Lazy Download Queue & Auto-Heal: Implement persistent single-concurrency worker (`WorkManager` on Android, coroutine worker on Desktop) with 2–6s jitter, cookie-decoupled public stream fetch, `.opus`/`.m4a` tag/cover embedding into `/vault/`, and metadata Auto-Heal fallback.
- [ ] **[04.1]** Authorial Mobile-First UI & Audio Players: Build original Compose Multiplatform UI (Vault health overview, Explore YTM feed, Queue & Sync, thumb-first Mini-Player/Player) wired to Media3/ExoPlayer (Android) and `mpv`/`vlcj` (Windows/Linux).
- [ ] **[05.1]** Wi-Fi P2P Vault Sync: Implement LAN HTTP manifest diff and missing `.opus`/`.m4a` transfer paired via QR code / short-lived PIN between Android, Windows, and Linux.

---

## Release / Cycle Wrap-up (Not the next task)

Release/tag only with explicit human request. When triggered, the ID is `[99.1]`. Do not number feature, hygiene, or CI tasks as `99.x`. Do not calculate next task ID from this section.
