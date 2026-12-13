# TASK.md — Current Task and Roadmap

> WHAT to do now. Detailed history lives in `git log`. User requests during conversation
> take precedence — report discrepancies before acting.

---

## Active Task

### `[10.1]` Multi-Source Metadata & Catalog Enrichment Pipeline
> Status: Planned (awaiting explicit approval to begin implementation)

- [ ] Separate `CatalogProvider` (metadata/playlists/ISRC) from `AudioSourceProvider` (playable streams)
- [ ] Add enrichment clients (`DeezerPublicCatalogClient`, `MusicBrainzEnricher`, `CoverArtArchiveClient`, optional `ListenBrainzScrobbleClient`) and Spotify OAuth2 PKCE playlist importer resolved via `AutoHealMatcher` + `YouTubeMediaProvider`
- [ ] Persist enriched album/year/genre/ISRC/HD cover metadata in SQLite and embed into `/vault/audio/` via `AudioMetadataTagger`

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
| [05.1] | Wi-Fi P2P Vault Sync | `8a536d3` | 2026-12-10 |
| [06.1] | Last.fm Scrobbler, History Importer & Local Analytics Engine | `46ea755` | 2026-12-10 |
| [07.1] | Backend & ViewModel Readiness for New UI | `HEAD` | 2026-12-10 |
| [08.1] | Local Diagnostics JSONL Ring Buffer, Error Capture & Settings Export | `HEAD` | 2026-12-13 |
| [09.1] | Spotify-Style Synchronized Lyrics (`LRCLIB` + SQLite Cache + Player UI) | `HEAD` | 2026-12-13 |

---

## Backlog (Upcoming, in priority order)

- **`[11.1]` Player-First UI/UX Simplification & Automation Hub:**
  - Simplify primary navigation to a standard music-player layout (`Library`, `Explore`, `Insights`) and remove technical badges (`X/Y OFFLINE`, raw queue status) from the default chrome.
  - Consolidate technical/vault features (`Queue`, `Sync`, `Wi-Fi P2P`, `Portability`, `Vault Health`, `Diagnostics`) into a dedicated `Vault & Advanced` hub inside Settings/top menu.
  - Add background automation rules (`Auto-Sync`, `Auto-Download`, `Auto-Enrich Metadata & Lyrics`, `Silent Auto-Heal`) with Wi-Fi-only / battery-friendly defaults.

---

## Release / Cycle Wrap-up (Not the next task)

Release/tag only with explicit human request. When triggered, the ID is `[99.1]`. Do not number feature, hygiene, or CI tasks as `99.x`. Do not calculate next task ID from this section.
