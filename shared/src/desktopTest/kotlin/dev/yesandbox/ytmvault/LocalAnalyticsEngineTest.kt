package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.analytics.LocalAnalyticsEngine
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
