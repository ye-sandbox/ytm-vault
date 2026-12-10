# TASK.md — Current Task and Roadmap

> WHAT to do now. Detailed history lives in `git log`. User requests during conversation
> take precedence — report discrepancies before acting.

---

## Active Task

### [02.1] Pluggable `YouTubeMediaProvider` & Auth Session Vault

Implement in-app WebView login for `music.youtube.com` (`SAPISID`/`__Secure-3PAPISID`/`X-Goog-AuthUser` in OS Keystore/Keychain, `SAPISIDHASH` signing) and InnerTube/NewPipe adapter (+ optional Desktop `yt-dlp` fallback).

- [ ] Implement `AuthSessionVault` (OS Keystore/Keychain cookie persistence + `SAPISIDHASH` header signing).
- [ ] Implement in-app WebView login flow capturing session cookies and `X-Goog-AuthUser` / `pageId`.
- [ ] Implement `YouTubeMediaProvider` adapter (InnerTube/NewPipe + optional Desktop `yt-dlp` fallback).
- [ ] Write hermetic unit/mocked Ktor tests for `SAPISIDHASH` signing and InnerTube parsing.
- [ ] Verify `./gradlew allTests detekt ktlintCheck` and `git diff --check` exit 0.

---

## Completed Tasks Log

| Task | Title | Commit(s) | Date |
|---|---|---|---|
| [00.0] | Initial greenfield scaffolding & architecture documentation | `5fa70d3` | 2026-12-08 |
| [00.1] | Project Bootstrap & Stack Setup | `93f787d` | 2026-12-08 |
| [01.1] | Domain Schema & Immutable Sync Engine (incl. Last.fm ADR-005 schema) | `8348e3b` | 2026-12-10 |
| [01.2] | Playlist Exporter & Importer (`portability`) | `HEAD` | 2026-12-10 |

---

## Backlog (Upcoming, in priority order)

- [ ] **[03.1]** Lazy Download Queue & Auto-Heal: Implement persistent single-concurrency worker (`WorkManager` on Android, coroutine worker on Desktop) with 2–6s jitter, cookie-decoupled public stream fetch, `.opus`/`.m4a` tag/cover embedding into `/vault/`, and metadata Auto-Heal fallback.
- [ ] **[04.1]** Authorial Mobile-First UI & Audio Players: Build original Compose Multiplatform UI (Vault health overview, Explore YTM feed, Queue & Sync, Last.fm-style Local Listening Insights/Charts, thumb-first Mini-Player/Player) wired to Media3/ExoPlayer (Android) and `mpv`/`vlcj` (Windows/Linux).
- [ ] **[05.1]** Wi-Fi P2P Vault Sync: Implement LAN HTTP manifest diff and missing `.opus`/`.m4a` transfer paired via QR code / short-lived PIN between Android, Windows, and Linux.
- [ ] **[06.1]** Last.fm Scrobbler, History Importer & Local Analytics Engine: Implement `LastFmScrobbleClient` (Ktor + OS Keystore `session_key`, `track.updateNowPlaying`, batched `track.scrobble` outbox with 14-day window handling, paginated idempotent `user.getRecentTracks` historical import) and `LocalAnalyticsEngine` (offline Top Artists/Tracks/Albums, Recent Tracks, streaks, listening clock across `7d`/`1m`/`3m`/`6m`/`1y`/`overall`).

---

## Release / Cycle Wrap-up (Not the next task)

Release/tag only with explicit human request. When triggered, the ID is `[99.1]`. Do not number feature, hygiene, or CI tasks as `99.x`. Do not calculate next task ID from this section.
