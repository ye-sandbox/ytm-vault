@file:Suppress("TooManyFunctions")

package dev.yesandbox.ytmvault.repository

import dev.yesandbox.ytmvault.db.Listening_events
import dev.yesandbox.ytmvault.db.SelectDecadeStatsFilteredBetween
import dev.yesandbox.ytmvault.db.SelectGenreStatsFilteredBetween
import dev.yesandbox.ytmvault.db.SelectListeningSummaryBetween
import dev.yesandbox.ytmvault.db.SelectListeningSummaryFilteredBetween
import dev.yesandbox.ytmvault.db.SelectListeningTimestampsBetween
import dev.yesandbox.ytmvault.db.SelectListeningTimestampsFilteredBetween
import dev.yesandbox.ytmvault.db.SelectPendingScrobbles
import dev.yesandbox.ytmvault.db.SelectTopAlbumsBetween
import dev.yesandbox.ytmvault.db.SelectTopAlbumsFilteredBetween
import dev.yesandbox.ytmvault.db.SelectTopArtistsBetween
import dev.yesandbox.ytmvault.db.SelectTopArtistsFilteredBetween
import dev.yesandbox.ytmvault.db.SelectTopTracksBetween
import dev.yesandbox.ytmvault.db.SelectTopTracksFilteredBetween
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.ListeningTimestamp
import dev.yesandbox.ytmvault.domain.PendingScrobble
import dev.yesandbox.ytmvault.domain.ScrobbleOutboxStatus
import dev.yesandbox.ytmvault.domain.TrackPlayStat

internal fun Listening_events.toDomain(): ListeningEvent =
    ListeningEvent(
        id = id,
        videoId = video_id,
        trackTitle = track_title,
        artistName = artist_name,
        albumTitle = album_title,
        durationSec = duration_sec?.toInt(),
        durationListenedSec = duration_listened_sec.toInt(),
        mbid = mbid,
        source = ListeningEventSource.valueOf(source),
        playedAt = played_at,
    )

internal fun SelectListeningSummaryBetween.toDomain(): ListeningSummary =
    ListeningSummary(
        totalPlays = total_plays,
        uniqueArtists = unique_artists,
        uniqueTracks = unique_tracks,
        totalDurationSec = total_duration_sec ?: 0L,
    )

internal fun SelectTopArtistsBetween.toDomain(): ArtistPlayStat =
    ArtistPlayStat(
        artistName = artist_name,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
    )

internal fun SelectTopTracksBetween.toDomain(): TrackPlayStat =
    TrackPlayStat(
        artistName = artist_name,
        trackTitle = track_title,
        videoId = video_id,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
    )

internal fun SelectTopAlbumsBetween.toDomain(): AlbumPlayStat =
    AlbumPlayStat(
        artistName = artist_name,
        albumTitle = album_title,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
    )

internal fun SelectPendingScrobbles.toDomain(): PendingScrobble =
    PendingScrobble(
        outboxId = id,
        listeningEventId = listening_event_id,
        videoId = video_id,
        trackTitle = track_title,
        artistName = artist_name,
        albumTitle = album_title,
        durationSec = duration_sec?.toInt(),
        mbid = mbid,
        playedAtIso = played_at,
        status = ScrobbleOutboxStatus.valueOf(status),
        attempts = attempts.toInt(),
    )

internal fun SelectListeningTimestampsBetween.toDomain(): ListeningTimestamp =
    ListeningTimestamp(
        playedAtIso = played_at,
        durationListenedSec = duration_listened_sec.toInt(),
    )

internal fun SelectListeningSummaryFilteredBetween.toDomain(): ListeningSummary =
    ListeningSummary(
        totalPlays = total_plays,
        uniqueArtists = unique_artists,
        uniqueTracks = unique_tracks,
        totalDurationSec = total_duration_sec ?: 0L,
    )

internal fun SelectTopArtistsFilteredBetween.toDomain(): ArtistPlayStat =
    ArtistPlayStat(
        artistName = artist_name,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
        coverUrl = cover_url,
    )

internal fun SelectTopTracksFilteredBetween.toDomain(): TrackPlayStat =
    TrackPlayStat(
        artistName = artist_name,
        trackTitle = track_title,
        videoId = video_id,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
        coverUrl = cover_url,
    )

internal fun SelectTopAlbumsFilteredBetween.toDomain(): AlbumPlayStat =
    AlbumPlayStat(
        artistName = artist_name,
        albumTitle = album_title,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
        coverUrl = cover_url,
    )

internal fun SelectListeningTimestampsFilteredBetween.toDomain(): ListeningTimestamp =
    ListeningTimestamp(
        playedAtIso = played_at,
        durationListenedSec = duration_listened_sec.toInt(),
    )

internal fun SelectGenreStatsFilteredBetween.toDomain(): GenreStat =
    GenreStat(
        genre = genre,
        playCount = play_count,
        totalDurationSec = total_duration_sec,
    )

internal fun SelectDecadeStatsFilteredBetween.toDomain(): DecadeStat? {
    val start = decade_start?.toInt() ?: return null
    return DecadeStat(
        decadeLabel = "${start}s",
        decadeStartYear = start,
        playCount = play_count,
    )
}
