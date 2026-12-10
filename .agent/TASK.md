# TASK.md — Current Task and Roadmap

> WHAT to do now. Detailed history lives in `git log`. User requests during conversation
> take precedence — report discrepancies before acting.

---

## Active Task

### [06.1] Last.fm Scrobbler, History Importer & Local Analytics Engine

Implement `LastFmScrobbleClient` (Ktor + OS Keystore `session_key`, `track.updateNowPlaying`, batched `track.scrobble` outbox with 14-day window handling, paginated idempotent `user.getRecentTracks` historical import) and `LocalAnalyticsEngine` (offline Top Artists/Tracks/Albums, Recent Tracks, streaks, listening clock across `7d`/`1m`/`3m`/`6m`/`1y`/`overall`).

- [ ] Implement `LastFmScrobbleClient` with MD5 `api_sig`, OS Keystore `session_key` persistence, `track.updateNowPlaying`, and batched `track.scrobble` outbox (`<= 50/batch`, 14-day window handling).
- [ ] Implement paginated idempotent `user.getRecentTracks` (`<= 200/page`) historical import into `listening_events`.
- [ ] Implement `LocalAnalyticsEngine` (offline Top Artists/Tracks/Albums, Recent Tracks, streaks, listening clock across `7d`/`1m`/`3m`/`6m`/`1y`/`overall`) and verify `./gradlew allTests detekt ktlintCheck` and `git diff --check` exit 0.

---

## Completed Tasks Log

| Task | Title | Commit(s) | Date |
|---|---|---|---|
| [00.0] | Initial greenfield scaffolding & architecture documentation | `5fa70d3` | 2026-12-08 |
| [00.1] | Project Bootstrap & Stack Setup | `93f787d` | 2026-12-08 |
| [01.1] | Domain Schema & Immutable Sync Engine (incl. Last.fm ADR-005 schema) | `8348e3b` | 2026-12-10 |
| [01.2] | Playlist Exporter & Importer (`portability`) | `678924d` | 2026-12-10 |
| [02.1] | Pluggable `YouTubeMediaProvider` & Auth Session Vault | `7e94d57` | 2026-12-10 |
| [03.1] | Lazy Download Queue & Auto-Heal | `ef0e6aa` | 2026-12-10 |
| [04.1] | Authorial Mobile-First UI & Audio Players | `fb5093f` | 2026-12-10 |
| [05.1] | Wi-Fi P2P Vault Sync | `HEAD` | 2026-12-10 |

---

## Backlog (Upcoming, in priority order)

- (Empty — all planned roadmap epics are active or completed.)

---

## Release / Cycle Wrap-up (Not the next task)

Release/tag only with explicit human request. When triggered, the ID is `[99.1]`. Do not number feature, hygiene, or CI tasks as `99.x`. Do not calculate next task ID from this section.
