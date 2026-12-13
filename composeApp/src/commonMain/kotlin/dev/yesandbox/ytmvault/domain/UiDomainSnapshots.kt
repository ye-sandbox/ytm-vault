package dev.yesandbox.ytmvault.domain

import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class MusicRatioMetrics(
    val playsPerArtist: Float = 0f,
    val playsPerTrack: Float = 0f,
    val albumConcentrationPercent: Int = 0,
)

@Immutable
data class InsightsSnapshot(
    val period: InsightsPeriod = InsightsPeriod.LAST_7D,
    val sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    val summary: ListeningSummary = ListeningSummary(0L, 0L, 0L, 0L),
    val deltaMetrics: PeriodDeltaMetrics? = null,
    val dailySeries: List<DailyPlayBucket> = emptyList(),
    val avgDailyPlays: Float = 0f,
    val mostActiveDayLabel: String = "—",
    val mostActiveDayPlays: Int = 0,
    val streaks: ListeningStreaks = ListeningStreaks(0, 0, 0),
    val clock: ListeningClock = ListeningClock(persistentListOf(), persistentListOf(), null, null),
    val ratios: MusicRatioMetrics = MusicRatioMetrics(),
    val discovery: DiscoveryMetrics? = null,
    val genres: List<GenreStat> = emptyList(),
    val decades: List<DecadeStat> = emptyList(),
    val fingerprint: ListeningFingerprint? = null,
    val topArtists: List<ArtistPlayStat> = emptyList(),
    val topTracks: List<TrackPlayStat> = emptyList(),
    val topAlbums: List<AlbumPlayStat> = emptyList(),
    val recentPlays: List<ListeningEvent> = emptyList(),
)
