package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.analytics.LocalAnalyticsEngine
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LocalAnalyticsEngineTest {
    @Test
    fun offlineAnalyticsUnifiesSourcesComputesStreaksClockAndNormalizesNoise() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-analytics").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                // Reference "now": 2025-12-10T18:00:00Z (Wednesday) -> epoch ms 1_765_389_600_000L
                val nowMs = 1_765_389_600_000L
                val engine = LocalAnalyticsEngine(repository = repo, nowProvider = { nowMs })

                repo.importListeningEventsBatch(sampleEvents(), createdAtIso = "2025-12-10T18:00:00Z")

                val sevenDay = engine.loadSnapshot(AnalyticsPeriod.DAYS_7, normalizeYouTubeNoise = false)
                assertEquals(3L, sevenDay.summary.totalPlays)
                assertEquals(3, sevenDay.streaks.currentStreakDays)
                assertEquals(3, sevenDay.streaks.longestStreakDays)
                assertEquals(3, sevenDay.streaks.activeDaysCount)
                assertEquals(14, sevenDay.listeningClock.peakHour)
                assertEquals(3L, sevenDay.listeningClock.hourlyCounts[14])

                val normalizedOverall = engine.loadSnapshot(AnalyticsPeriod.OVERALL, normalizeYouTubeNoise = true)
                assertEquals(4L, normalizedOverall.summary.totalPlays)
                assertEquals(2L, normalizedOverall.summary.uniqueArtists)
                assertEquals("HOME", normalizedOverall.topArtists.first().artistName)
                assertEquals(3L, normalizedOverall.topArtists.first().playCount)
                assertEquals("Resonance", normalizedOverall.topTracks.first().trackTitle)
                assertEquals(2L, normalizedOverall.topTracks.first().playCount)
                assertEquals("Odyssey", normalizedOverall.topAlbums.first().albumTitle)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private fun sampleEvents(): List<ListeningEvent> =
        listOf(
            ListeningEvent(
                id = "e1",
                videoId = null,
                trackTitle = "Resonance (Official Video)",
                artistName = "HOME - Topic",
                albumTitle = "Odyssey",
                durationSec = 212,
                durationListenedSec = 212,
                mbid = null,
                source = ListeningEventSource.LOCAL_VAULT,
                playedAt = "2025-12-10T14:00:00Z",
            ),
            ListeningEvent(
                id = "e2",
                videoId = null,
                trackTitle = "Resonance",
                artistName = "HOME",
                albumTitle = "Odyssey",
                durationSec = 212,
                durationListenedSec = 200,
                mbid = null,
                source = ListeningEventSource.LASTFM_IMPORT,
                playedAt = "2025-12-09T14:30:00Z",
            ),
            ListeningEvent(
                id = "e3",
                videoId = null,
                trackTitle = "Pyxis",
                artistName = "HOME",
                albumTitle = "Odyssey",
                durationSec = 190,
                durationListenedSec = 190,
                mbid = null,
                source = ListeningEventSource.STREAM,
                playedAt = "2025-12-08T14:45:00Z",
            ),
            ListeningEvent(
                id = "e4",
                videoId = null,
                trackTitle = "Voyager",
                artistName = "Daft Punk",
                albumTitle = "Discovery",
                durationSec = 227,
                durationListenedSec = 227,
                mbid = null,
                source = ListeningEventSource.LASTFM_IMPORT,
                playedAt = "2025-11-01T10:00:00Z",
            ),
        )

    @Test
    fun sourceFilterAndEnrichedMetricsComputeDeltasDiscoveryGenresDecadesAndFingerprint() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-analytics-enriched").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                // Reference "now": 2025-12-10T18:00:00Z
                val nowMs = 1_765_389_600_000L
                val engine = LocalAnalyticsEngine(repository = repo, nowProvider = { nowMs })
                seedEnrichedFixtures(dbSession, repo)

                val localOnly =
                    engine.loadSnapshot(
                        period = AnalyticsPeriod.DAYS_7,
                        sourceFilter = InsightsSourceFilter.LOCAL_ONLY,
                    )
                assertEquals(2L, localOnly.summary.totalPlays)
                assertEquals(1L, localOnly.deltaMetrics.previousTotalPlays)
                assertEquals(100.0, localOnly.deltaMetrics.playsDeltaPercent)
                assertEquals("2025-12-10", localOnly.deltaMetrics.mostActiveDayDate)
                assertEquals(2L, localOnly.deltaMetrics.mostActiveDayPlays)
                assertEquals(7, localOnly.dailyPlaySeries.size)
                assertEquals(100.0, localOnly.discoveryMetrics.newArtistsPercent)
                assertEquals("HOME", localOnly.discoveryMetrics.topNewArtist?.artistName)
                assertEquals("https://img.example/hd1.jpg", localOnly.topArtists.first().coverUrl)
                assertEquals("Synthwave", localOnly.topGenres.first().genre)
                assertEquals("2010s", localOnly.decades.first().decadeLabel)

                val allSources =
                    engine.loadSnapshot(
                        period = AnalyticsPeriod.DAYS_7,
                        sourceFilter = InsightsSourceFilter.ALL_SOURCES,
                    )
                assertEquals(3L, allSources.summary.totalPlays)
                assertEquals(1L, allSources.discoveryMetrics.newArtistsCount)
                assertEquals(2L, allSources.discoveryMetrics.totalArtistsCount)
                assertEquals(50.0, allSources.discoveryMetrics.newArtistsPercent)
                assertNotNull(allSources.discoveryMetrics.topNewTrack)
                assertTrue(allSources.fingerprint.consistency in 0f..1f)
                assertTrue(allSources.fingerprint.discovery in 0f..1f)
                assertTrue(allSources.fingerprint.variety in 0f..1f)
                assertTrue(allSources.fingerprint.concentration in 0f..1f)
                assertTrue(allSources.fingerprint.replay in 0f..1f)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private suspend fun seedEnrichedFixtures(
        dbSession: VaultDatabaseSession,
        repo: SqlDelightVaultRepository,
    ) {
        seedEnrichedTracks(dbSession, repo)
        seedEnrichedEvents(repo)
    }

    private suspend fun seedEnrichedTracks(
        dbSession: VaultDatabaseSession,
        repo: SqlDelightVaultRepository,
    ) {
        val q = dbSession.database.vaultDatabaseQueries
        q.upsertTrack(
            video_id = "vid-1",
            replacement_video_id = null,
            title = "Resonance",
            artists_json = """["HOME"]""",
            album = "Odyssey",
            duration_sec = 212L,
            thumbnail_url = "https://img.example/thumb1.jpg",
            remote_status = "AVAILABLE",
            local_audio_path = null,
            local_cover_path = null,
            audio_codec = null,
            bitrate_kbps = null,
            file_sha256 = null,
            downloaded_at = null,
            created_at = "2025-12-01T00:00:00Z",
            updated_at = "2025-12-01T00:00:00Z",
        )
        repo.updateTrackEnrichedMetadata(
            videoId = "vid-1",
            releaseYear = 2014,
            genre = "Synthwave",
            hdCoverUrl = "https://img.example/hd1.jpg",
            metadataSource = "TEST",
            enrichedAtIso = "2025-12-01T00:00:00Z",
        )
        q.upsertTrack(
            video_id = "vid-2",
            replacement_video_id = null,
            title = "Veridis Quo",
            artists_json = """["Daft Punk"]""",
            album = "Discovery",
            duration_sec = 345L,
            thumbnail_url = "https://img.example/thumb2.jpg",
            remote_status = "AVAILABLE",
            local_audio_path = null,
            local_cover_path = null,
            audio_codec = null,
            bitrate_kbps = null,
            file_sha256 = null,
            downloaded_at = null,
            created_at = "2025-11-01T00:00:00Z",
            updated_at = "2025-11-01T00:00:00Z",
        )
        repo.updateTrackEnrichedMetadata(
            videoId = "vid-2",
            releaseYear = 2001,
            genre = "Electronic",
            metadataSource = "TEST",
            enrichedAtIso = "2025-11-01T00:00:00Z",
        )
    }

    private suspend fun seedEnrichedEvents(repo: SqlDelightVaultRepository) {
        val events =
            listOf(
                ListeningEvent(
                    id = "p1",
                    videoId = "vid-2",
                    trackTitle = "Veridis Quo",
                    artistName = "Daft Punk",
                    albumTitle = "Discovery",
                    durationSec = 345,
                    durationListenedSec = 300,
                    mbid = null,
                    source = ListeningEventSource.LOCAL_VAULT,
                    playedAt = "2025-12-01T12:00:00Z",
                ),
                ListeningEvent(
                    id = "c1",
                    videoId = "vid-1",
                    trackTitle = "Resonance",
                    artistName = "HOME",
                    albumTitle = "Odyssey",
                    durationSec = 212,
                    durationListenedSec = 212,
                    mbid = null,
                    source = ListeningEventSource.LOCAL_VAULT,
                    playedAt = "2025-12-10T10:00:00Z",
                ),
                ListeningEvent(
                    id = "c2",
                    videoId = "vid-1",
                    trackTitle = "Resonance",
                    artistName = "HOME",
                    albumTitle = "Odyssey",
                    durationSec = 212,
                    durationListenedSec = 212,
                    mbid = null,
                    source = ListeningEventSource.STREAM,
                    playedAt = "2025-12-10T11:00:00Z",
                ),
                ListeningEvent(
                    id = "c3",
                    videoId = "vid-2",
                    trackTitle = "Veridis Quo",
                    artistName = "Daft Punk",
                    albumTitle = "Discovery",
                    durationSec = 345,
                    durationListenedSec = 345,
                    mbid = null,
                    source = ListeningEventSource.LISTENBRAINZ_IMPORT,
                    playedAt = "2025-12-08T15:00:00Z",
                ),
            )
        repo.importListeningEventsBatch(events, createdAtIso = "2025-12-10T18:00:00Z")
    }
}
