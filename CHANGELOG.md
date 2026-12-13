# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-12-13

### Added

- **Immutable Sync Engine & Local Vault:** Additive/tombstone YouTube Music playlist synchronization backed by SQLite WAL + FTS5/FTS4, preserving unavailable tracks (`UNAVAILABLE_ON_YT`) and local audio files.
- **Pluggable Media & Auth Providers:** WebView cookie capture (`AuthSessionVault` with OS Keystore/Keychain storage) and InnerTube/Desktop extraction with stream caching, lazy download queue, and auto-heal matching.
- **Multiplatform Player & UI:** Compose Multiplatform (Android + Desktop JVM) player-first UI with Tablyn design tokens, Haze glassmorphism, dynamic Archive Disc app icon, Android Media3 `MediaSessionService`, and Desktop `mpv` IPC playback.
- **Synchronized Lyrics & Metadata Enrichment:** `LRCLIB` synchronized lyrics with SQLite caching, plus multi-source metadata enrichment (Deezer, MusicBrainz, Cover Art Archive) and Spotify playlist import.
- **Scrobbling, Analytics & Reports:** Full Last.fm and ListenBrainz scrobbling and history import, offline `LocalAnalyticsEngine` with comparative deltas and visual charts, and periodic weekly/monthly listening reports.
- **Portability, P2P Sync & Automation:** Playlist export/import (`.ytvault.json`, `.ytvault.zip`, `.m3u8`, `.csv`), Wi-Fi P2P LAN vault sync, periodic background sync scheduling, and local JSONL diagnostics export.
