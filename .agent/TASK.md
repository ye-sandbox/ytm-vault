# TASK.md — Current Task and Roadmap

> WHAT to do now. Detailed history lives in `git log`. User requests during conversation
> take precedence — report discrepancies before acting.

---

## Active Task

### [00.1] Project Bootstrap & Stack Setup

Scaffold the Kotlin Multiplatform (KMP) + Compose Multiplatform project (`androidTarget` + `jvm` Desktop for Windows/Linux), Gradle `libs.versions.toml`, SQLite 3 WAL/FTS5 persistence setup, canonical test harness, and static checks.

- [ ] Initialize Gradle wrapper and KMP/CMP module structure (`shared` domain/data + `composeApp` Android/Desktop) with Kotlin `>= 2.0`, Android `targetSdk >= 36` / `compileSdk >= 36`.
- [ ] Configure SQLite 3 (`Room KMP` or `SQLDelight`) enforcing mandatory PRAGMAs (`WAL`, `busy_timeout=5000`, `foreign_keys=ON`, `BEGIN IMMEDIATE`) and FTS5 index.
- [ ] Configure shared Ktor Client, Coil 3, DI (Hilt on Android / lightweight KMP DI), and hermetic unit test runner (no outbound sockets).
- [ ] Configure `detekt` / `ktlintCheck` and verify `./gradlew allTests` + smoke build exit 0.
- [ ] Update validation commands in `AGENTS.md` and `.env.example` / `.gitignore` if new config entries are introduced.
- [ ] Keep `README.md` synchronized with repository maturity stage.

---

## Completed Tasks Log

| Task | Title | Commit(s) | Date |
|---|---|---|---|
| [00.0] | Initial greenfield scaffolding & architecture documentation | `HEAD` | 2026-12-08 |

---

## Backlog (Upcoming, in priority order)

- [ ] **[01.1]** Domain Schema & Immutable Sync Engine: Implement SQLite schema (`playlists`, `tracks`, `playlist_items`, `download_jobs`), UUIDv7 IDs, UTC timestamps, and additive/tombstone-first diff sync (`UNAVAILABLE_ON_YT` preservation).
- [ ] **[01.2]** Playlist Exporter & Importer (`portability`): Implement `.ytvault.json` (v1), `.m3u8`, `.csv`, and self-contained `.ytvault.zip` export/import with local vault deduplication.
- [ ] **[02.1]** Pluggable `YouTubeMediaProvider` & Auth Session Vault: Implement in-app WebView login for `music.youtube.com` (`SAPISID`/`__Secure-3PAPISID`/`X-Goog-AuthUser` in OS Keystore/Keychain, `SAPISIDHASH` signing) and InnerTube/NewPipe adapter (+ optional Desktop `yt-dlp` fallback).
- [ ] **[03.1]** Lazy Download Queue & Auto-Heal: Implement persistent single-concurrency worker (`WorkManager` on Android, coroutine worker on Desktop) with 2–6s jitter, cookie-decoupled public stream fetch, `.opus`/`.m4a` tag/cover embedding into `/vault/`, and metadata Auto-Heal fallback.
- [ ] **[04.1]** Authorial Mobile-First UI & Audio Players: Build original Compose Multiplatform UI (Vault health overview, Explore YTM feed, Queue & Sync, thumb-first Mini-Player/Player) wired to Media3/ExoPlayer (Android) and `mpv`/`vlcj` (Windows/Linux).
- [ ] **[05.1]** Wi-Fi P2P Vault Sync: Implement LAN HTTP manifest diff and missing `.opus`/`.m4a` transfer paired via QR code / short-lived PIN between Android, Windows, and Linux.

---

## Release / Cycle Wrap-up (Not the next task)

Release/tag only with explicit human request. When triggered, the ID is `[99.1]`. Do not number feature, hygiene, or CI tasks as `99.x`. Do not calculate next task ID from this section.
