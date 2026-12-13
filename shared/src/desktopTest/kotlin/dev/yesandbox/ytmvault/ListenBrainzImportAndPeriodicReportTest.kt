package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.analytics.LocalAnalyticsEngine
import dev.yesandbox.ytmvault.analytics.PeriodicReportGenerator
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.automation.InMemoryAutomationRuleStore
import dev.yesandbox.ytmvault.catalog.ListenBrainzImportResult
import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ListenBrainzImportAndPeriodicReportTest {
    @Test
    fun listenBrainzImportPersistsAndDeduplicatesWithinTimestampWindow() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-lb-import").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                // Existing local play at 2025-12-10T12:00:00Z (epoch 1765368000)
                repo.recordListeningEvent(
                    ListeningEvent(
                        id = "local-1",
                        videoId = null,
                        trackTitle = "Resonance",
                        artistName = "HOME",
                        albumTitle = "Odyssey",
                        durationSec = 212,
                        durationListenedSec = 212,
                        mbid = null,
                        source = ListeningEventSource.LOCAL_VAULT,
                        playedAt = "2025-12-10T12:00:00Z",
                    ),
                    createdAtIso = "2025-12-10T12:00:00Z",
                )

                val client = createMockListenBrainzClient(sampleListenBrainzListensPayload())

                val result =
                    client.importRecentListens(
                        username = "tester",
                        repository = repo,
                        nowProvider = { 1_765_389_600_000L },
                    )
                val imported = assertIs<ListenBrainzImportResult.Imported>(result)
                assertEquals(2, imported.fetchedCount)
                assertEquals(1, imported.importedCount)
                assertEquals(1, imported.skippedCount)

                val recent = repo.getRecentListeningEvents(limit = 10)
                assertEquals(2, recent.size)
                assertTrue(
                    recent.any {
                        it.source == ListeningEventSource.LISTENBRAINZ_IMPORT && it.artistName == "Daft Punk"
                    },
                )
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private fun createMockListenBrainzClient(payload: String): ListenBrainzScrobbleClient =
        ListenBrainzScrobbleClient(
            httpClient =
                HttpClient(MockEngine) {
                    engine {
                        addHandler {
                            respond(
                                content = payload,
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType,
                                        ContentType.Application.Json.toString(),
                                    ),
                            )
                        }
                    }
                },
            json = vaultJson,
            tokenProvider = { "test-token" },
        )

    private fun sampleListenBrainzListensPayload(): String =
        """
        {
          "payload": {
            "listens": [
              {
                "listened_at": 1765368045,
                "track_metadata": {
                  "artist_name": "HOME",
                  "track_name": "Resonance",
                  "release_name": "Odyssey"
                }
              },
              {
                "listened_at": 1765360000,
                "track_metadata": {
                  "artist_name": "Daft Punk",
                  "track_name": "Voyager",
                  "release_name": "Discovery",
                  "additional_info": { "duration_ms": 227000 }
                }
              }
            ]
          }
        }
        """.trimIndent()

    @Test
    fun periodicReportGeneratorCreatesDueReportsOnceAndPersistsToDatabase() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-periodic-reports").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                val nowMs = 1_765_389_600_000L // 2025-12-10T18:00:00Z
                repo.recordListeningEvent(
                    ListeningEvent(
                        id = "e1",
                        videoId = null,
                        trackTitle = "Resonance",
                        artistName = "HOME",
                        albumTitle = "Odyssey",
                        durationSec = 212,
                        durationListenedSec = 212,
                        mbid = null,
                        source = ListeningEventSource.LOCAL_VAULT,
                        playedAt = "2025-12-09T12:00:00Z",
                    ),
                    createdAtIso = "2025-12-09T12:00:00Z",
                )
                val ruleStore =
                    InMemoryAutomationRuleStore(
                        AutomationRules(
                            weeklyReportEnabled = true,
                            monthlyReportEnabled = true,
                            reportSourceFilter = InsightsSourceFilter.LOCAL_ONLY,
                        ),
                    )
                val engine = LocalAnalyticsEngine(repository = repo, nowProvider = { nowMs })
                val generator =
                    PeriodicReportGenerator(
                        repository = repo,
                        analyticsEngine = engine,
                        ruleStore = ruleStore,
                        nowProvider = { nowMs },
                    )

                val firstRun = generator.checkAndGenerateDueReports()
                assertEquals(2, firstRun.size)
                assertEquals(2, repo.listPeriodicReports().size)

                // Second run in the same week/month must be idempotent
                val secondRun = generator.checkAndGenerateDueReports()
                assertTrue(secondRun.isEmpty())

                val manual =
                    generator.generateReportNow(
                        reportType = PeriodicReportType.WEEKLY,
                        sourceFilter = InsightsSourceFilter.LOCAL_ONLY,
                    )
                assertEquals(1L, manual.summary.totalPlays)
                assertEquals("HOME", manual.summary.topArtistName)

                repo.markPeriodicReportNotified(manual.id, "2025-12-10T18:05:00Z")
                val reloaded = repo.getPeriodicReportById(manual.id)
                assertNotNull(reloaded)
                assertEquals("2025-12-10T18:05:00Z", reloaded.notifiedAt)
            } finally {
                tempDir.deleteRecursively()
            }
        }
}
