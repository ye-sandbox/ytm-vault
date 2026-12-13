package dev.yesandbox.ytmvault.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.Serializable

/**
 * Synchronization policy configured for a local playlist.
 */
@Serializable
enum class SyncMode {
    MANUAL,
    AUTO_OFFLINE,
}

/**
 * Upstream availability state of a YouTube Music video.
 */
@Serializable
enum class RemoteStatus {
    AVAILABLE,
    UNAVAILABLE_ON_YT,
    REPLACED,
}

/**
 * Origin of a track entry within a playlist.
 */
@Serializable
enum class TrackOrigin {
    REMOTE_SYNC,
    LOCAL_USER,
    IMPORTED,
}

/**
 * Execution state of a lazy background audio download job.
 */
@Serializable
enum class DownloadStatus {
    PENDING,
    RUNNING,
    DONE,
    FAILED,
    PAUSED,
}

/**
 * Persistent background audio download job queued for a track.
 */
data class DownloadJob(
    val id: String,
    val videoId: String,
    val status: DownloadStatus,
    val priority: Int,
    val attempts: Int,
    val lastError: String?,
    val nextRetryAt: String?,
    val createdAt: String,
    val updatedAt: String,
)

/**
 * Local representation of a music playlist in the immutable vault.
 */
data class Playlist(
    val id: String,
    val ytBrowseId: String?,
    val title: String,
    val description: String?,
    val coverLocalPath: String?,
    val syncMode: SyncMode,
    val autoHealEnabled: Boolean,
    val lastSyncedAt: String?,
    val createdAt: String,
    val updatedAt: String,
)

/**
 * Local representation of an audio track and its permanent vault file metadata.
 */
data class Track(
    val videoId: String,
    val replacementVideoId: String?,
    val title: String,
    val artists: ImmutableList<String>,
    val album: String?,
    val durationSec: Int,
    val thumbnailUrl: String?,
    val remoteStatus: RemoteStatus,
    val localAudioPath: String?,
    val localCoverPath: String?,
    val audioCodec: String?,
    val bitrateKbps: Int?,
    val fileSha256: String?,
    val downloadedAt: String?,
    val createdAt: String,
    val updatedAt: String,
    val releaseYear: Int? = null,
    val genre: String? = null,
    val isrc: String? = null,
    val mbid: String? = null,
    val hdCoverUrl: String? = null,
    val metadataEnrichedAt: String? = null,
    val metadataSource: String? = null,
)

/**
 * Membership record linking a track to a playlist while preserving tombstones.
 */
data class PlaylistItem(
    val id: String,
    val playlistId: String,
    val videoId: String,
    val position: Int,
    val origin: TrackOrigin,
    val addedAt: String,
    val removedFromRemoteAt: String?,
    val deletedByUserLocally: Boolean,
)

/**
 * Origin of a recorded playback event in the local listening ledger.
 */
@Serializable
enum class ListeningEventSource {
    LOCAL_VAULT,
    STREAM,
    LASTFM_IMPORT,
    LISTENBRAINZ_IMPORT,
}

/**
 * Recorded playback event stored in SQLite WAL for offline analytics and Last.fm outbox.
 */
data class ListeningEvent(
    val id: String,
    val videoId: String?,
    val trackTitle: String,
    val artistName: String,
    val albumTitle: String?,
    val durationSec: Int?,
    val durationListenedSec: Int,
    val mbid: String?,
    val source: ListeningEventSource,
    val playedAt: String,
)

/**
 * Aggregate listening totals for a selected time window.
 */
data class ListeningSummary(
    val totalPlays: Long,
    val uniqueArtists: Long,
    val uniqueTracks: Long,
    val totalDurationSec: Long,
)

/**
 * Ranked artist play statistics for local insights.
 */
data class ArtistPlayStat(
    val artistName: String,
    val playCount: Long,
    val totalDurationSec: Long,
    val coverUrl: String? = null,
)

/**
 * Ranked track play statistics for local insights.
 */
data class TrackPlayStat(
    val artistName: String,
    val trackTitle: String,
    val videoId: String?,
    val playCount: Long,
    val totalDurationSec: Long,
    val coverUrl: String? = null,
)

/**
 * Ranked album play statistics for local insights.
 */
data class AlbumPlayStat(
    val artistName: String,
    val albumTitle: String,
    val playCount: Long,
    val totalDurationSec: Long,
    val coverUrl: String? = null,
)

/**
 * Snapshot of overall vault health across playlists, tracks, and download queue.
 */
data class VaultHealthSummary(
    val totalPlaylists: Int,
    val totalTracks: Int,
    val downloadedTracks: Int,
    val unavailableTracks: Int,
    val pendingJobs: Int,
    val failedJobs: Int,
    val pausedJobs: Int,
)

/**
 * Delivery state of a queued Last.fm scrobble in `scrobble_outbox`.
 */
enum class ScrobbleOutboxStatus {
    PENDING,
    SENT,
    EXPIRED,
    FAILED,
}

/**
 * Pending or retryable scrobble item joined with its underlying [ListeningEvent] metadata.
 */
data class PendingScrobble(
    val outboxId: String,
    val listeningEventId: String,
    val videoId: String?,
    val trackTitle: String,
    val artistName: String,
    val albumTitle: String?,
    val durationSec: Int?,
    val mbid: String?,
    val playedAtIso: String,
    val status: ScrobbleOutboxStatus,
    val attempts: Int,
)

/**
 * Lightweight timestamp + duration projection used for streak and listening clock calculations.
 */
data class ListeningTimestamp(
    val playedAtIso: String,
    val durationListenedSec: Int,
)

/**
 * Supported offline analytics period filters.
 */
enum class AnalyticsPeriod(
    val label: String,
    val daysBack: Int?,
) {
    DAYS_7("7d", 7),
    MONTH_1("1m", 30),
    MONTH_3("3m", 90),
    MONTH_6("6m", 180),
    YEAR_1("1y", 365),
    OVERALL("overall", null),
}

/**
 * Daily listening streak metrics computed offline from `listening_events`.
 */
data class ListeningStreaks(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val activeDaysCount: Int,
)

/**
 * 24-hour and 7-weekday listening distribution computed offline from `listening_events`.
 */
data class ListeningClock(
    val hourlyCounts: ImmutableList<Long>,
    val weekdayCounts: ImmutableList<Long>,
    val peakHour: Int?,
    val peakWeekday: Int?,
)

/**
 * Source filter for Insights & Periodic Reports.
 */
@Serializable
enum class InsightsSourceFilter {
    LOCAL_ONLY,
    ALL_SOURCES,
    ;

    fun includedSources(): List<ListeningEventSource> =
        when (this) {
            LOCAL_ONLY -> listOf(ListeningEventSource.LOCAL_VAULT, ListeningEventSource.STREAM)
            ALL_SOURCES -> ListeningEventSource.entries
        }
}

/**
 * Comparative deltas and quick facts against the immediately preceding equivalent period.
 */
@Serializable
data class PeriodDeltaMetrics(
    val previousTotalPlays: Long,
    val previousDurationSec: Long,
    val previousUniqueArtists: Long,
    val previousUniqueTracks: Long,
    val currentUniqueAlbums: Long,
    val previousUniqueAlbums: Long,
    val playsDeltaPercent: Double?,
    val durationDeltaPercent: Double?,
    val artistsDeltaPercent: Double?,
    val tracksDeltaPercent: Double?,
    val albumsDeltaPercent: Double?,
    val avgDailyPlaysCurrent: Double,
    val avgDailyPlaysPrevious: Double,
    val avgDailyPlaysDeltaPercent: Double?,
    val mostActiveDayDate: String?,
    val mostActiveDayPlays: Long,
    val previousMostActiveDayPlays: Long,
    val mostActiveDayDeltaPercent: Double?,
)

/**
 * Daily play bucket comparing current period vs. immediately preceding equivalent period.
 */
@Serializable
data class DailyPlayBucket(
    val dateIso: String,
    val label: String,
    val currentPlays: Long,
    val previousPlays: Long,
)

/**
 * Novelty / discovery metrics for artists, albums, and tracks not seen prior to `fromIso`.
 */
data class DiscoveryMetrics(
    val newArtistsCount: Long,
    val totalArtistsCount: Long,
    val newArtistsPercent: Double,
    val topNewArtist: ArtistPlayStat?,
    val newAlbumsCount: Long,
    val totalAlbumsCount: Long,
    val newAlbumsPercent: Double,
    val topNewAlbum: AlbumPlayStat?,
    val newTracksCount: Long,
    val totalTracksCount: Long,
    val newTracksPercent: Double,
    val topNewTrack: TrackPlayStat?,
)

/**
 * Aggregated play count and duration by track genre.
 */
@Serializable
data class GenreStat(
    val genre: String,
    val playCount: Long,
    val totalDurationSec: Long,
)

/**
 * Aggregated play count by release decade (e.g. `2020s`).
 */
@Serializable
data class DecadeStat(
    val decadeLabel: String,
    val decadeStartYear: Int,
    val playCount: Long,
)

/**
 * 5-axis normalized listening fingerprint (`0f..1f` per axis).
 */
@Serializable
data class ListeningFingerprint(
    val consistency: Float,
    val discovery: Float,
    val variety: Float,
    val concentration: Float,
    val replay: Float,
)

/**
 * Cadence of an automated or on-demand periodic listening report.
 */
@Serializable
enum class PeriodicReportType {
    WEEKLY,
    MONTHLY,
}

/**
 * Serialized summary payload persisted in `periodic_reports.payload_json`.
 */
@Serializable
data class PeriodicReportSummaryPayload(
    val totalPlays: Long,
    val uniqueArtists: Long,
    val uniqueTracks: Long,
    val totalDurationSec: Long,
    val topArtistName: String? = null,
    val topTrackTitle: String? = null,
    val playsDeltaPercent: Double? = null,
    val newArtistsCount: Long = 0L,
)

/**
 * Persisted weekly or monthly listening report.
 */
data class PeriodicReport(
    val id: String,
    val reportType: PeriodicReportType,
    val sourceFilter: InsightsSourceFilter,
    val periodStart: String,
    val periodEnd: String,
    val summary: PeriodicReportSummaryPayload,
    val generatedAt: String,
    val notifiedAt: String? = null,
)

/**
 * Cached synchronized (LRC) and/or plain-text lyrics for a track.
 */
@Serializable
data class TrackLyrics(
    val videoId: String,
    val syncedLrc: String?,
    val plainLyrics: String?,
    val source: String,
    val language: String?,
    val isSynced: Boolean,
    val fetchedAt: String,
)
