package dev.yesandbox.ytmvault.analytics

import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DailyPlayBucket
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.DiscoveryMetrics
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningFingerprint
import dev.yesandbox.ytmvault.domain.ListeningStreaks
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.ListeningTimestamp
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.repository.VaultRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Complete offline analytics snapshot for a selected [AnalyticsPeriod] and [InsightsSourceFilter].
 */
data class LocalAnalyticsSnapshot(
    val period: AnalyticsPeriod,
    val sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    val summary: ListeningSummary,
    val topArtists: ImmutableList<ArtistPlayStat>,
    val topTracks: ImmutableList<TrackPlayStat>,
    val topAlbums: ImmutableList<AlbumPlayStat>,
    val recentTracks: ImmutableList<ListeningEvent>,
    val streaks: ListeningStreaks,
    val listeningClock: ListeningClock,
    val deltaMetrics: PeriodDeltaMetrics,
    val dailyPlaySeries: ImmutableList<DailyPlayBucket>,
    val discoveryMetrics: DiscoveryMetrics,
    val topGenres: ImmutableList<GenreStat>,
    val decades: ImmutableList<DecadeStat>,
    val fingerprint: ListeningFingerprint,
)

/**
 * 100% offline analytics engine computing Top Artists/Tracks/Albums, Recent Tracks,
 * daily streaks, and 24h/7d listening clock from SQLite `listening_events`.
 */
@Suppress("TooManyFunctions")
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
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): LocalAnalyticsSnapshot =
        loadSnapshot(
            period = period,
            limit = limit,
            recentLimit = recentLimit,
            normalizeYouTubeNoise = normalizeYouTubeNoise,
            timeZone = TimeZone.UTC,
            sourceFilter = sourceFilter,
        )

    /**
     * Loads a complete [LocalAnalyticsSnapshot] for [period] using [timeZone] for streak
     * and listening-clock day/hour bucketing.
     */
    @Suppress("LongMethod", "LongParameterList")
    suspend fun loadSnapshot(
        period: AnalyticsPeriod,
        limit: Int = DEFAULT_LIMIT,
        recentLimit: Int = DEFAULT_RECENT_LIMIT,
        normalizeYouTubeNoise: Boolean = false,
        timeZone: TimeZone,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): LocalAnalyticsSnapshot {
        val nowInstant = Instant.fromEpochMilliseconds(nowProvider())
        val toIso = nowInstant.toString()
        val fromInstant = period.daysBack?.let { days -> nowInstant - days.days }
        val fromIso = fromInstant?.toString() ?: EPOCH_START_ISO

        val recent = repository.getRecentListeningEvents(limit = recentLimit, sourceFilter = sourceFilter)
        val timestamps =
            repository.getListeningTimestamps(fromIso = fromIso, toIso = toIso, sourceFilter = sourceFilter)
        val referenceDate = nowInstant.toLocalDateTime(timeZone).date
        val streaks = computeStreaks(timestamps = timestamps, referenceDate = referenceDate, timeZone = timeZone)
        val clock = computeListeningClock(timestamps = timestamps, timeZone = timeZone)

        val scanLimit = maxOf(limit, DISCOVERY_SCAN_LIMIT)
        val summary: ListeningSummary
        val allArtists: List<ArtistPlayStat>
        val allTracks: List<TrackPlayStat>
        val allAlbums: List<AlbumPlayStat>
        val currentUniqueAlbums: Long

        if (!normalizeYouTubeNoise) {
            summary = repository.getListeningSummary(fromIso = fromIso, toIso = toIso, sourceFilter = sourceFilter)
            allArtists =
                repository.getTopArtists(
                    fromIso = fromIso,
                    toIso = toIso,
                    limit = scanLimit,
                    sourceFilter = sourceFilter,
                )
            allTracks =
                repository.getTopTracks(
                    fromIso = fromIso,
                    toIso = toIso,
                    limit = scanLimit,
                    sourceFilter = sourceFilter,
                )
            allAlbums =
                repository.getTopAlbums(
                    fromIso = fromIso,
                    toIso = toIso,
                    limit = scanLimit,
                    sourceFilter = sourceFilter,
                )
            currentUniqueAlbums =
                repository.getUniqueAlbumsCount(fromIso = fromIso, toIso = toIso, sourceFilter = sourceFilter)
        } else {
            val events =
                repository.getListeningEventsBetween(fromIso = fromIso, toIso = toIso, sourceFilter = sourceFilter)
            val coverMap =
                repository.getTrackCoversByVideoIds(events.mapNotNull { it.videoId })
            val aggregated = aggregateNormalizedEvents(events, coverMap)
            summary = aggregated.summary
            allArtists = aggregated.artists
            allTracks = aggregated.tracks
            allAlbums = aggregated.albums
            currentUniqueAlbums =
                aggregated.albums
                    .map { it.albumTitle }
                    .distinct()
                    .size
                    .toLong()
        }

        val prevTimestamps: List<ListeningTimestamp>
        val prevSummary: ListeningSummary
        val prevUniqueAlbums: Long
        val daysBack = period.daysBack
        if (daysBack != null) {
            val prevFromIso = (fromInstant!! - daysBack.days).toString()
            val prevToIso = (fromInstant - 1.milliseconds).toString()
            prevTimestamps =
                repository.getListeningTimestamps(fromIso = prevFromIso, toIso = prevToIso, sourceFilter = sourceFilter)
            prevSummary =
                repository.getListeningSummary(fromIso = prevFromIso, toIso = prevToIso, sourceFilter = sourceFilter)
            prevUniqueAlbums =
                repository.getUniqueAlbumsCount(fromIso = prevFromIso, toIso = prevToIso, sourceFilter = sourceFilter)
        } else {
            prevTimestamps = emptyList()
            prevSummary = ListeningSummary(0L, 0L, 0L, 0L)
            prevUniqueAlbums = 0L
        }

        val dailySeries =
            computeDailyPlaySeries(
                currentTimestamps = timestamps,
                previousTimestamps = prevTimestamps,
                periodDays = period.daysBack,
                referenceDate = referenceDate,
                timeZone = timeZone,
            )
        val deltaMetrics =
            computePeriodDeltaMetrics(
                currentSummary = summary,
                previousSummary = prevSummary,
                currentUniqueAlbums = currentUniqueAlbums,
                previousUniqueAlbums = prevUniqueAlbums,
                currentTimestamps = timestamps,
                previousTimestamps = prevTimestamps,
                periodDays = period.daysBack,
                activeDaysCount = streaks.activeDaysCount,
                timeZone = timeZone,
            )
        val discoveryMetrics =
            computeDiscoveryMetrics(
                fromIso = fromIso,
                isOverall = period == AnalyticsPeriod.OVERALL,
                normalizeYouTubeNoise = normalizeYouTubeNoise,
                sourceFilter = sourceFilter,
                artists = allArtists,
                albums = allAlbums,
                tracks = allTracks,
            )
        val topGenres =
            repository.getGenreStats(
                fromIso = fromIso,
                toIso = toIso,
                limit = DEFAULT_GENRE_LIMIT,
                sourceFilter = sourceFilter,
            )
        val decades =
            repository.getDecadeStats(
                fromIso = fromIso,
                toIso = toIso,
                sourceFilter = sourceFilter,
            )
        val windowDays = period.daysBack ?: streaks.activeDaysCount.coerceAtLeast(1)
        val fingerprint =
            computeFingerprint(
                summary = summary,
                streaks = streaks,
                discovery = discoveryMetrics,
                topArtists = allArtists,
                windowDays = windowDays,
            )

        return LocalAnalyticsSnapshot(
            period = period,
            sourceFilter = sourceFilter,
            summary = summary,
            topArtists = allArtists.take(limit).toImmutableList(),
            topTracks = allTracks.take(limit).toImmutableList(),
            topAlbums = allAlbums.take(limit).toImmutableList(),
            recentTracks = recent,
            streaks = streaks,
            listeningClock = clock,
            deltaMetrics = deltaMetrics,
            dailyPlaySeries = dailySeries,
            discoveryMetrics = discoveryMetrics,
            topGenres = topGenres,
            decades = decades,
            fingerprint = fingerprint,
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

    private fun computeDailyPlaySeries(
        currentTimestamps: List<ListeningTimestamp>,
        previousTimestamps: List<ListeningTimestamp>,
        periodDays: Int?,
        referenceDate: LocalDate,
        timeZone: TimeZone,
    ): ImmutableList<DailyPlayBucket> {
        val bucketDays = (periodDays ?: OVERALL_SERIES_DAYS).coerceAtLeast(1)
        val currentByDate = countPlaysByLocalDate(currentTimestamps, timeZone)
        val previousByDate =
            if (periodDays != null) {
                countPlaysByLocalDate(previousTimestamps, timeZone)
            } else {
                emptyMap()
            }
        val startDate = referenceDate.minus(bucketDays - 1, DateTimeUnit.DAY)
        return (0 until bucketDays)
            .map { offset ->
                val date = startDate.plus(offset, DateTimeUnit.DAY)
                val prevDate = periodDays?.let { date.minus(it, DateTimeUnit.DAY) }
                DailyPlayBucket(
                    dateIso = date.toString(),
                    label = "${date.month.ordinal + 1}/${date.day}",
                    currentPlays = currentByDate[date] ?: 0L,
                    previousPlays = prevDate?.let { previousByDate[it] } ?: 0L,
                )
            }.toImmutableList()
    }

    @Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod")
    private fun computePeriodDeltaMetrics(
        currentSummary: ListeningSummary,
        previousSummary: ListeningSummary,
        currentUniqueAlbums: Long,
        previousUniqueAlbums: Long,
        currentTimestamps: List<ListeningTimestamp>,
        previousTimestamps: List<ListeningTimestamp>,
        periodDays: Int?,
        activeDaysCount: Int,
        timeZone: TimeZone,
    ): PeriodDeltaMetrics {
        val days = (periodDays ?: activeDaysCount).coerceAtLeast(1)
        val avgCurrent = currentSummary.totalPlays.toDouble() / days.toDouble()
        val avgPrevious =
            if (periodDays != null) {
                previousSummary.totalPlays.toDouble() / days.toDouble()
            } else {
                0.0
            }
        val currentByDate = countPlaysByLocalDate(currentTimestamps, timeZone)
        val previousByDate =
            if (periodDays != null) countPlaysByLocalDate(previousTimestamps, timeZone) else emptyMap()
        val peakCurrent = currentByDate.maxByOrNull { it.value }
        val peakPreviousPlays = previousByDate.values.maxOrNull() ?: 0L

        return PeriodDeltaMetrics(
            previousTotalPlays = previousSummary.totalPlays,
            previousDurationSec = previousSummary.totalDurationSec,
            previousUniqueArtists = previousSummary.uniqueArtists,
            previousUniqueTracks = previousSummary.uniqueTracks,
            currentUniqueAlbums = currentUniqueAlbums,
            previousUniqueAlbums = previousUniqueAlbums,
            playsDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(currentSummary.totalPlays, previousSummary.totalPlays)
                } else {
                    null
                },
            durationDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(currentSummary.totalDurationSec, previousSummary.totalDurationSec)
                } else {
                    null
                },
            artistsDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(currentSummary.uniqueArtists, previousSummary.uniqueArtists)
                } else {
                    null
                },
            tracksDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(currentSummary.uniqueTracks, previousSummary.uniqueTracks)
                } else {
                    null
                },
            albumsDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(currentUniqueAlbums, previousUniqueAlbums)
                } else {
                    null
                },
            avgDailyPlaysCurrent = avgCurrent,
            avgDailyPlaysPrevious = avgPrevious,
            avgDailyPlaysDeltaPercent =
                if (periodDays != null && avgPrevious > 0.0) {
                    ((avgCurrent - avgPrevious) / avgPrevious) * 100.0
                } else {
                    null
                },
            mostActiveDayDate = peakCurrent?.key?.toString(),
            mostActiveDayPlays = peakCurrent?.value ?: 0L,
            previousMostActiveDayPlays = peakPreviousPlays,
            mostActiveDayDeltaPercent =
                if (periodDays != null) {
                    computeDeltaPercent(peakCurrent?.value ?: 0L, peakPreviousPlays)
                } else {
                    null
                },
        )
    }

    @Suppress("LongParameterList", "LongMethod")
    private suspend fun computeDiscoveryMetrics(
        fromIso: String,
        isOverall: Boolean,
        normalizeYouTubeNoise: Boolean,
        sourceFilter: InsightsSourceFilter,
        artists: List<ArtistPlayStat>,
        albums: List<AlbumPlayStat>,
        tracks: List<TrackPlayStat>,
    ): DiscoveryMetrics {
        if (isOverall) {
            val artistTotal = artists.size.toLong()
            val albumTotal = albums.size.toLong()
            val trackTotal = tracks.size.toLong()
            return DiscoveryMetrics(
                newArtistsCount = artistTotal,
                totalArtistsCount = artistTotal,
                newArtistsPercent = if (artistTotal > 0L) 100.0 else 0.0,
                topNewArtist = artists.firstOrNull(),
                newAlbumsCount = albumTotal,
                totalAlbumsCount = albumTotal,
                newAlbumsPercent = if (albumTotal > 0L) 100.0 else 0.0,
                topNewAlbum = albums.firstOrNull(),
                newTracksCount = trackTotal,
                totalTracksCount = trackTotal,
                newTracksPercent = if (trackTotal > 0L) 100.0 else 0.0,
                topNewTrack = tracks.firstOrNull(),
            )
        }

        val knownArtistsRaw = repository.getKnownArtistsBefore(fromIso, sourceFilter)
        val knownArtists =
            if (normalizeYouTubeNoise) {
                knownArtistsRaw.map { TrackMetadataNormalizer.normalizeArtist(it) }.toSet()
            } else {
                knownArtistsRaw
            }
        val knownAlbumsRaw = repository.getKnownAlbumsBefore(fromIso, sourceFilter)
        val knownAlbums =
            if (normalizeYouTubeNoise) {
                knownAlbumsRaw.map { TrackMetadataNormalizer.normalizeArtist(it.first) to it.second }.toSet()
            } else {
                knownAlbumsRaw
            }
        val knownTracksRaw = repository.getKnownTracksBefore(fromIso, sourceFilter)
        val knownTracks =
            if (normalizeYouTubeNoise) {
                knownTracksRaw
                    .map {
                        TrackMetadataNormalizer.normalizeArtist(it.first) to
                            TrackMetadataNormalizer.normalizeTitle(it.second)
                    }.toSet()
            } else {
                knownTracksRaw
            }

        val newArtists = artists.filter { it.artistName !in knownArtists }
        val newAlbums = albums.filter { (it.artistName to it.albumTitle) !in knownAlbums }
        val newTracks = tracks.filter { (it.artistName to it.trackTitle) !in knownTracks }

        return DiscoveryMetrics(
            newArtistsCount = newArtists.size.toLong(),
            totalArtistsCount = artists.size.toLong(),
            newArtistsPercent = percentOf(newArtists.size, artists.size),
            topNewArtist = newArtists.firstOrNull(),
            newAlbumsCount = newAlbums.size.toLong(),
            totalAlbumsCount = albums.size.toLong(),
            newAlbumsPercent = percentOf(newAlbums.size, albums.size),
            topNewAlbum = newAlbums.firstOrNull(),
            newTracksCount = newTracks.size.toLong(),
            totalTracksCount = tracks.size.toLong(),
            newTracksPercent = percentOf(newTracks.size, tracks.size),
            topNewTrack = newTracks.firstOrNull(),
        )
    }

    private fun computeFingerprint(
        summary: ListeningSummary,
        streaks: ListeningStreaks,
        discovery: DiscoveryMetrics,
        topArtists: List<ArtistPlayStat>,
        windowDays: Int,
    ): ListeningFingerprint {
        if (summary.totalPlays <= 0L) {
            return ListeningFingerprint(0f, 0f, 0f, 0f, 0f)
        }
        val totalPlaysF = summary.totalPlays.toFloat()
        val consistency = (streaks.activeDaysCount.toFloat() / windowDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val discoveryScore = (discovery.newArtistsPercent / 100.0).toFloat().coerceIn(0f, 1f)
        val variety = (summary.uniqueArtists.toFloat() / totalPlaysF).coerceIn(0f, 1f)
        val top3Plays = topArtists.take(3).sumOf { it.playCount }.toFloat()
        val concentration = (top3Plays / totalPlaysF).coerceIn(0f, 1f)
        val replay = (1f - (summary.uniqueTracks.toFloat() / totalPlaysF)).coerceIn(0f, 1f)
        return ListeningFingerprint(
            consistency = consistency,
            discovery = discoveryScore,
            variety = variety,
            concentration = concentration,
            replay = replay,
        )
    }

    private fun countPlaysByLocalDate(
        timestamps: List<ListeningTimestamp>,
        timeZone: TimeZone,
    ): Map<LocalDate, Long> {
        val counts = linkedMapOf<LocalDate, Long>()
        for (ts in timestamps) {
            val date =
                runCatching {
                    Instant.parse(ts.playedAtIso).toLocalDateTime(timeZone).date
                }.getOrNull() ?: continue
            counts[date] = (counts[date] ?: 0L) + 1L
        }
        return counts
    }

    private fun computeDeltaPercent(
        current: Long,
        previous: Long,
    ): Double? =
        if (previous <= 0L) {
            null
        } else {
            ((current - previous).toDouble() / previous.toDouble()) * 100.0
        }

    private fun percentOf(
        part: Int,
        total: Int,
    ): Double = if (total <= 0) 0.0 else (part.toDouble() / total.toDouble()) * 100.0

    private fun aggregateNormalizedEvents(
        events: List<ListeningEvent>,
        coverMap: Map<String, String> = emptyMap(),
    ): NormalizedAggregates {
        val artistAgg = linkedMapOf<String, Triple<Long, Long, String?>>()
        val trackAgg = linkedMapOf<Pair<String, String>, Triple<String?, Long, Long>>()
        val albumAgg = linkedMapOf<Pair<String, String>, Triple<Long, Long, String?>>()
        var totalDurationSec = 0L

        for (event in events) {
            val artist = TrackMetadataNormalizer.normalizeArtist(event.artistName)
            val title = TrackMetadataNormalizer.normalizeTitle(event.trackTitle)
            val duration = event.durationListenedSec.toLong()
            val cover = event.videoId?.let { coverMap[it] }
            totalDurationSec += duration

            val prevArtist = artistAgg[artist]
            artistAgg[artist] =
                Triple(
                    (prevArtist?.first ?: 0L) + 1L,
                    (prevArtist?.second ?: 0L) + duration,
                    prevArtist?.third ?: cover,
                )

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
                val prevAlbum = albumAgg[albumKey]
                albumAgg[albumKey] =
                    Triple(
                        (prevAlbum?.first ?: 0L) + 1L,
                        (prevAlbum?.second ?: 0L) + duration,
                        prevAlbum?.third ?: cover,
                    )
            }
        }

        return buildNormalizedAggregates(events.size, totalDurationSec, artistAgg, trackAgg, albumAgg, coverMap)
    }

    @Suppress("LongParameterList")
    private fun buildNormalizedAggregates(
        totalPlays: Int,
        totalDurationSec: Long,
        artistAgg: Map<String, Triple<Long, Long, String?>>,
        trackAgg: Map<Pair<String, String>, Triple<String?, Long, Long>>,
        albumAgg: Map<Pair<String, String>, Triple<Long, Long, String?>>,
        coverMap: Map<String, String>,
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
                        ArtistPlayStat(
                            artistName = artist,
                            playCount = stats.first,
                            totalDurationSec = stats.second,
                            coverUrl = stats.third,
                        )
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
                            coverUrl = stats.first?.let { coverMap[it] },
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
                            coverUrl = stats.third,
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
        private const val DISCOVERY_SCAN_LIMIT = 500
        private const val DEFAULT_GENRE_LIMIT = 8
        private const val OVERALL_SERIES_DAYS = 14
        private const val EPOCH_START_ISO = "1970-01-01T00:00:00Z"
        private const val HOURS_IN_DAY = 24
        private const val DAYS_IN_WEEK = 7
    }
}
