package dev.yesandbox.ytmvault.ui.components

import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DailyPlayBucket
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningFingerprint
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.scrobbler.LastFmImportProgress
import kotlin.math.roundToInt

val Track.isVaulted: Boolean
    get() = !localAudioPath.isNullOrBlank()

val Track.isTombstoned: Boolean
    get() = remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT

val Track.isReplaced: Boolean
    get() = remoteStatus == RemoteStatus.REPLACED || replacementVideoId != null

val Track.artistsLabel: String
    get() = artists.joinToString(", ").ifBlank { "Unknown Artist" }

val Track.primaryArtist: String
    get() = artistsLabel

val Track.coverPath: String?
    get() = localCoverPath ?: thumbnailUrl

val Track.coverResKey: String
    get() = ""

val Playlist.coverResKey: String
    get() = ""

val RemoteTrack.coverResKey: String
    get() = ""

val RemoteTrack.primaryArtist: String
    get() = artists.joinToString(", ").ifBlank { "Unknown Artist" }

val PlayerQueueItem.artistsLabel: String
    get() = artist.ifBlank { "Unknown Artist" }

val PlayerQueueItem.primaryArtist: String
    get() = artistsLabel

val PlayerQueueItem.coverPath: String?
    get() = localCoverPath ?: thumbnailUrl

val PlayerQueueItem.coverResKey: String
    get() = ""

val TrackPlayStat.coverResKey: String?
    get() = null

val AlbumPlayStat.coverResKey: String?
    get() = null

val DailyPlayBucket.dayLabel: String
    get() = label

val DailyPlayBucket.playCount: Int
    get() = currentPlays.toInt()

val DailyPlayBucket.plays: Int
    get() = currentPlays.toInt()

val ArtistPlayStat.artist: String
    get() = artistName

val ArtistPlayStat.plays: Int
    get() = playCount.toInt()

val TrackPlayStat.title: String
    get() = trackTitle

val TrackPlayStat.artist: String
    get() = artistName

val TrackPlayStat.plays: Int
    get() = playCount.toInt()

val AlbumPlayStat.album: String
    get() = albumTitle

val AlbumPlayStat.artist: String
    get() = artistName

val AlbumPlayStat.plays: Int
    get() = playCount.toInt()

val GenreStat.plays: Int
    get() = playCount.toInt()

val DecadeStat.label: String
    get() = decadeLabel

val DecadeStat.plays: Int
    get() = playCount.toInt()

val PeriodicReport.type: PeriodicReportType
    get() = reportType

val PeriodicReport.dateRangeLabel: String
    get() = "${periodStart.take(10)} – ${periodEnd.take(10)}"

val PeriodicReport.totalPlays: Int
    get() = summary.totalPlays.toInt()

val PeriodicReport.notified: Boolean
    get() = notifiedAt != null

val LastFmImportProgress.currentPage: Int
    get() = page

val LastFmImportProgress.totalCount: Int
    get() = totalPages

val LastFmImportProgress.fraction: Float
    get() = if (totalPages > 0) (page.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f) else 0f

val LastFmImportProgress.username: String
    get() = ""

val VaultUserPreferences.hasCustomPlaybackSettings: Boolean
    get() = autoOpenPlayerOnPlay || showLyricsByDefault || !confirmLocalRemoval || !showUnavailableTracks

val AutomationRules.enabledTaskCount: Int
    get() = listOf(autoSync, autoDownload, autoEnrichMetadataAndLyrics, silentAutoHeal).count { it }

val ArtistPlayStat.durationSec: Long
    get() = totalDurationSec

val ArtistPlayStat.isNewDiscovery: Boolean
    get() = false

val TrackPlayStat.isNewDiscovery: Boolean
    get() = false

val AlbumPlayStat.isNewDiscovery: Boolean
    get() = false

val DecadeStat.decade: String
    get() = decadeLabel

val ListeningClock.hourCounts: List<Int>
    get() = hourlyCounts.map { it.toInt() }

val PeriodDeltaMetrics.playsPerArtistDeltaPercent: Int?
    get() = null

val PeriodDeltaMetrics.playsPerTrackDeltaPercent: Int?
    get() = null

val PeriodDeltaMetrics.albumConcentrationDeltaPercent: Int?
    get() = null

val PeriodDeltaMetrics.uniqueAlbumsDeltaPercent: Int?
    get() = albumsDeltaPercent?.roundToInt()

val ListeningFingerprint.archetypeLabel: String
    get() =
        listOf(
            "Ritualist" to consistency,
            "Explorer" to discovery,
            "Eclectic" to variety,
            "Deep Diver" to concentration,
            "Loyalist" to replay,
        ).maxByOrNull { it.second }?.first ?: "Balanced"

val PlayerUiState.isPlaying: Boolean
    get() = status == PlaybackStatus.PLAYING

val PlayerUiState.progress: Float
    get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

val PlayerUiState.progressFraction: Float
    get() = progress

val VaultHealthSummary.offlineRatio: Float
    get() = if (totalTracks == 0) 0f else (downloadedTracks.toFloat() / totalTracks.toFloat()).coerceIn(0f, 1f)

val VaultHealthSummary.activeJobCount: Int
    get() = pendingJobs + failedJobs + pausedJobs

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

fun formatDurationSec(seconds: Int): String = formatDuration(seconds)

fun formatDurationMs(ms: Long): String = formatDuration((ms.coerceAtLeast(0L) / 1000L).toInt())
