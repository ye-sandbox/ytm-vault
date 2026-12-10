package dev.yesandbox.ytmvault.analytics

import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningStreaks
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.ListeningTimestamp
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.repository.VaultRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Complete offline analytics snapshot for a selected [AnalyticsPeriod].
 */
data class LocalAnalyticsSnapshot(
    val period: AnalyticsPeriod,
    val summary: ListeningSummary,
    val topArtists: ImmutableList<ArtistPlayStat>,
    val topTracks: ImmutableList<TrackPlayStat>,
    val topAlbums: ImmutableList<AlbumPlayStat>,
    val recentTracks: ImmutableList<ListeningEvent>,
    val streaks: ListeningStreaks,
    val listeningClock: ListeningClock,
)

/**
 * 100% offline analytics engine computing Top Artists/Tracks/Albums, Recent Tracks,
 * daily streaks, and 24h/7d listening clock from SQLite `listening_events`.
 */
class LocalAnalyticsEngine(
    private val repository: VaultRepository,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /**
     * Loads a complete [LocalAnalyticsSnapshot] for [period] in UTC.
     */
    suspend fun loadSnapshot(
        period: AnalyticsPeriod,
        limit: Int = DEFAULT_LIMIT,
        recentLimit: Int = DEFAULT_RECENT_LIMIT,
        normalizeYouTubeNoise: Boolean = false,
    ): LocalAnalyticsSnapshot =
        loadSnapshot(
            period = period,
            limit = limit,
            recentLimit = recentLimit,
            normalizeYouTubeNoise = normalizeYouTubeNoise,
            timeZone = TimeZone.UTC,
        )

    /**
     * Loads a complete [LocalAnalyticsSnapshot] for [period] using [timeZone] for streak
     * and listening-clock day/hour bucketing.
     */
    suspend fun loadSnapshot(
        period: AnalyticsPeriod,
        limit: Int = DEFAULT_LIMIT,
        recentLimit: Int = DEFAULT_RECENT_LIMIT,
        normalizeYouTubeNoise: Boolean = false,
        timeZone: TimeZone,
    ): LocalAnalyticsSnapshot {
        val nowInstant = Instant.fromEpochMilliseconds(nowProvider())
        val toIso = nowInstant.toString()
        val fromIso =
            period.daysBack?.let { days ->
                (nowInstant - days.days).toString()
            } ?: EPOCH_START_ISO

        val recent = repository.getRecentListeningEvents(limit = recentLimit)
        val timestamps = repository.getListeningTimestamps(fromIso = fromIso, toIso = toIso)
        val referenceDate = nowInstant.toLocalDateTime(timeZone).date
        val streaks = computeStreaks(timestamps = timestamps, referenceDate = referenceDate, timeZone = timeZone)
        val clock = computeListeningClock(timestamps = timestamps, timeZone = timeZone)

        if (!normalizeYouTubeNoise) {
            return LocalAnalyticsSnapshot(
                period = period,
                summary = repository.getListeningSummary(fromIso = fromIso, toIso = toIso),
                topArtists = repository.getTopArtists(fromIso = fromIso, toIso = toIso, limit = limit),
                topTracks = repository.getTopTracks(fromIso = fromIso, toIso = toIso, limit = limit),
                topAlbums = repository.getTopAlbums(fromIso = fromIso, toIso = toIso, limit = limit),
                recentTracks = recent,
                streaks = streaks,
                listeningClock = clock,
            )
        }

        val events = repository.getListeningEventsBetween(fromIso = fromIso, toIso = toIso)
        val aggregated = aggregateNormalizedEvents(events)
        return LocalAnalyticsSnapshot(
            period = period,
            summary = aggregated.summary,
            topArtists = aggregated.artists.take(limit).toImmutableList(),
            topTracks = aggregated.tracks.take(limit).toImmutableList(),
            topAlbums = aggregated.albums.take(limit).toImmutableList(),
            recentTracks = recent,
            streaks = streaks,
            listeningClock = clock,
        )
    }

    /**
     * Computes current and longest daily listening streaks from [timestamps].
     */
    fun computeStreaks(
        timestamps: List<ListeningTimestamp>,
        referenceDate: LocalDate,
        timeZone: TimeZone = TimeZone.UTC,
    ): ListeningStreaks {
        val distinctDates =
            timestamps
                .mapNotNull { ts ->
                    runCatching {
                        Instant.parse(ts.playedAtIso).toLocalDateTime(timeZone).date
                    }.getOrNull()
                }.distinct()
                .sorted()

        if (distinctDates.isEmpty()) {
            return ListeningStreaks(currentStreakDays = 0, longestStreakDays = 0, activeDaysCount = 0)
        }

        var longest = 1
        var run = 1
        for (i in 1 until distinctDates.size) {
            if (distinctDates[i - 1].daysUntil(distinctDates[i]) == 1) {
                run++
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        val yesterday = referenceDate.minus(1, DateTimeUnit.DAY)
        val lastDate = distinctDates.last()
        val current =
            if (lastDate == referenceDate || lastDate == yesterday) {
                var streak = 1
                var index = distinctDates.lastIndex
                while (index > 0 && distinctDates[index - 1].daysUntil(distinctDates[index]) == 1) {
                    streak++
                    index--
                }
                streak
            } else {
                0
            }

        return ListeningStreaks(
            currentStreakDays = current,
            longestStreakDays = longest,
            activeDaysCount = distinctDates.size,
        )
    }

    /**
     * Computes 24-hour (`0..23`) and 7-weekday (`0..6`, Monday..Sunday) play distributions.
     */
    fun computeListeningClock(
        timestamps: List<ListeningTimestamp>,
        timeZone: TimeZone = TimeZone.UTC,
    ): ListeningClock {
        val hours = LongArray(HOURS_IN_DAY)
        val weekdays = LongArray(DAYS_IN_WEEK)

        for (ts in timestamps) {
            val local =
                runCatching {
                    Instant.parse(ts.playedAtIso).toLocalDateTime(timeZone)
                }.getOrNull() ?: continue
            hours[local.hour]++
            weekdays[local.dayOfWeek.ordinal]++
        }

        val peakHour = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0L }
        val peakWeekday = weekdays.indices.maxByOrNull { weekdays[it] }?.takeIf { weekdays[it] > 0L }

        return ListeningClock(
            hourlyCounts = hours.toList().toImmutableList(),
            weekdayCounts = weekdays.toList().toImmutableList(),
            peakHour = peakHour,
            peakWeekday = peakWeekday,
        )
    }

    private fun aggregateNormalizedEvents(events: List<ListeningEvent>): NormalizedAggregates {
        val artistAgg = linkedMapOf<String, Pair<Long, Long>>()
        val trackAgg = linkedMapOf<Pair<String, String>, Triple<String?, Long, Long>>()
        val albumAgg = linkedMapOf<Pair<String, String>, Pair<Long, Long>>()
        var totalDurationSec = 0L

        for (event in events) {
            val artist = TrackMetadataNormalizer.normalizeArtist(event.artistName)
            val title = TrackMetadataNormalizer.normalizeTitle(event.trackTitle)
            val duration = event.durationListenedSec.toLong()
            totalDurationSec += duration

            val prevArtist = artistAgg[artist] ?: (0L to 0L)
            artistAgg[artist] = (prevArtist.first + 1L) to (prevArtist.second + duration)

            val trackKey = artist to title
            val prevTrack = trackAgg[trackKey]
            trackAgg[trackKey] =
                Triple(
                    prevTrack?.first ?: event.videoId,
                    (prevTrack?.second ?: 0L) + 1L,
                    (prevTrack?.third ?: 0L) + duration,
                )

            val album = event.albumTitle?.takeIf { it.isNotBlank() }
            if (album != null) {
                val albumKey = artist to album
                val prevAlbum = albumAgg[albumKey] ?: (0L to 0L)
                albumAgg[albumKey] = (prevAlbum.first + 1L) to (prevAlbum.second + duration)
            }
        }

        return buildNormalizedAggregates(events.size, totalDurationSec, artistAgg, trackAgg, albumAgg)
    }

    private fun buildNormalizedAggregates(
        totalPlays: Int,
        totalDurationSec: Long,
        artistAgg: Map<String, Pair<Long, Long>>,
        trackAgg: Map<Pair<String, String>, Triple<String?, Long, Long>>,
        albumAgg: Map<Pair<String, String>, Pair<Long, Long>>,
    ): NormalizedAggregates =
        NormalizedAggregates(
            summary =
                ListeningSummary(
                    totalPlays = totalPlays.toLong(),
                    uniqueArtists = artistAgg.size.toLong(),
                    uniqueTracks =
                        trackAgg.keys
                            .map { it.second }
                            .distinct()
                            .size
                            .toLong(),
                    totalDurationSec = totalDurationSec,
                ),
            artists =
                artistAgg.entries
                    .map { (artist, stats) ->
                        ArtistPlayStat(artistName = artist, playCount = stats.first, totalDurationSec = stats.second)
                    }.sortedWith(
                        compareByDescending<ArtistPlayStat> { it.playCount }.thenByDescending { it.totalDurationSec },
                    ),
            tracks =
                trackAgg.entries
                    .map { (key, stats) ->
                        TrackPlayStat(
                            artistName = key.first,
                            trackTitle = key.second,
                            videoId = stats.first,
                            playCount = stats.second,
                            totalDurationSec = stats.third,
                        )
                    }.sortedWith(
                        compareByDescending<TrackPlayStat> { it.playCount }.thenByDescending { it.totalDurationSec },
                    ),
            albums =
                albumAgg.entries
                    .map { (key, stats) ->
                        AlbumPlayStat(
                            artistName = key.first,
                            albumTitle = key.second,
                            playCount = stats.first,
                            totalDurationSec = stats.second,
                        )
                    }.sortedWith(
                        compareByDescending<AlbumPlayStat> { it.playCount }.thenByDescending { it.totalDurationSec },
                    ),
        )

    private data class NormalizedAggregates(
        val summary: ListeningSummary,
        val artists: List<ArtistPlayStat>,
        val tracks: List<TrackPlayStat>,
        val albums: List<AlbumPlayStat>,
    )

    companion object {
        const val DEFAULT_LIMIT = 10
        const val DEFAULT_RECENT_LIMIT = 20
        private const val EPOCH_START_ISO = "1970-01-01T00:00:00Z"
        private const val HOURS_IN_DAY = 24
        private const val DAYS_IN_WEEK = 7
    }
}
