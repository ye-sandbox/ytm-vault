package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.scrobbler.LastFmSession
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionVault
import dev.yesandbox.ytmvault.scrobbler.LastFmSignature
import dev.yesandbox.ytmvault.scrobbler.PlatformLastFmSessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class LastFmScrobbleClientTest {
    @Test
    fun authTokenSessionCreationAndKeystorePersistenceWork() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-lfm-auth").toFile()
            try {
                val session = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(session, vaultJson)
                val store = PlatformLastFmSessionStore(vaultDir = tempDir, json = vaultJson, enableOsKeyring = false)
                val vault = LastFmSessionVault(store)

                val engine =
                    MockEngine { request ->
                        val method = request.url.parameters["method"]
                        val body =
                            when (method) {
                                "auth.getToken" -> """{"token":"tok_abc123"}"""
                                "auth.getSession" -> """{"session":{"name":"vaultuser","key":"sk_secret_999"}}"""
                                else -> """{"error":6,"message":"Unknown method"}"""
                            }
                        respond(
                            content = body,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    }
                val client = LastFmScrobbleClient(createSharedHttpClient(engine), vault, repo, vaultJson)

                val token = client.fetchAuthToken("key_1", "sec_1")
                assertEquals("tok_abc123", token)
                assertEquals(
                    "https://www.last.fm/api/auth/?api_key=key_1&token=tok_abc123",
                    client.buildAuthApprovalUrl("key_1", token),
                )

                val created = client.createSession("key_1", "sec_1", token)
                assertEquals("vaultuser", created.username)
                assertEquals("sk_secret_999", created.sessionKey)

                // Reload from a fresh vault instance to verify encrypted persistence
                val reloadedVault =
                    LastFmSessionVault(
                        PlatformLastFmSessionStore(vaultDir = tempDir, json = vaultJson, enableOsKeyring = false),
                    )
                val persisted = reloadedVault.loadSession()
                assertNotNull(persisted)
                assertEquals("sk_secret_999", persisted.sessionKey)

                reloadedVault.clearSession()
                assertNull(reloadedVault.loadSession())
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun updateNowPlayingAndBatchedFlushHandle50BatchCapAnd14DayWindow() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-lfm-scrobble").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                val store = PlatformLastFmSessionStore(vaultDir = tempDir, json = vaultJson, enableOsKeyring = false)
                val vault = LastFmSessionVault(store)
                val nowEpoch = 1_765_368_000L // 2025-12-10T12:00:00Z

                vault.saveSession(
                    LastFmSession(
                        username = "vaultuser",
                        sessionKey = "sk_live",
                        apiKey = "api_k",
                        apiSecret = "api_s",
                        updatedAtIso = Instant.fromEpochSeconds(nowEpoch).toString(),
                    ),
                )

                seedScrobbleEvents(repo, nowEpoch)

                val scrobbleBatchSizes = mutableListOf<Int>()
                var nowPlayingVerified = false
                val engine =
                    createScrobbleMockEngine(
                        onNowPlaying = { nowPlayingVerified = it },
                        onScrobbleBatch = { scrobbleBatchSizes += it },
                    )

                val client =
                    LastFmScrobbleClient(
                        httpClient = createSharedHttpClient(engine),
                        sessionVault = vault,
                        repository = repo,
                        json = vaultJson,
                        nowProvider = { nowEpoch * 1_000L },
                    )

                assertTrue(client.updateNowPlaying("Live Song", "Live Artist", "Live Album", 210).isSuccess)
                assertTrue(nowPlayingVerified)

                val result = client.flushOutbox(nowEpochSeconds = nowEpoch)
                assertEquals(55, result.sentCount)
                assertEquals(2, result.expiredCount)
                assertEquals(0, result.failedCount)
                assertEquals(listOf(48, 7), scrobbleBatchSizes)

                val remaining = repo.getPendingScrobbles(Instant.fromEpochSeconds(nowEpoch).toString(), limit = 50)
                assertTrue(remaining.isEmpty())
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun importRecentTracksPaginatesSkipsNowPlayingAndIsIdempotent() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-lfm-import").toFile()
            try {
                val dbSession = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), "test.db")
                val repo = SqlDelightVaultRepository(dbSession, vaultJson)
                val store = PlatformLastFmSessionStore(vaultDir = tempDir, json = vaultJson, enableOsKeyring = false)
                val vault = LastFmSessionVault(store)
                val engine = createRecentTracksMockEngine()
                val client = LastFmScrobbleClient(createSharedHttpClient(engine), vault, repo, vaultJson)

                val firstRun = client.importRecentTracks(username = "vaultuser", apiKey = "api_k")
                assertEquals(2, firstRun.pagesFetched)
                assertEquals(2, firstRun.totalImported)
                assertEquals(0, firstRun.totalSkipped)

                val secondRun = client.importRecentTracks(username = "vaultuser", apiKey = "api_k")
                assertEquals(2, secondRun.pagesFetched)
                assertEquals(0, secondRun.totalImported)
                assertEquals(2, secondRun.totalSkipped)

                val pending = repo.getPendingScrobbles("2026-12-10T12:00:00Z", limit = 50)
                assertTrue(pending.isEmpty())
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private suspend fun seedScrobbleEvents(
        repo: SqlDelightVaultRepository,
        nowEpoch: Long,
    ) {
        val validBaseEpoch = nowEpoch - 3_600L
        for (i in 0 until 55) {
            val playedIso = Instant.fromEpochSeconds(validBaseEpoch + i * 10L).toString()
            repo.recordListeningEvent(
                ListeningEvent(
                    id = "evt_valid_$i",
                    videoId = null,
                    trackTitle = "Track $i",
                    artistName = "Artist A",
                    albumTitle = "Album X",
                    durationSec = 200,
                    durationListenedSec = 150,
                    mbid = null,
                    source = ListeningEventSource.LOCAL_VAULT,
                    playedAt = playedIso,
                ),
                createdAtIso = playedIso,
            )
        }
        val expiredEpoch = nowEpoch - (15L * 86_400L)
        for (i in 0 until 2) {
            val playedIso = Instant.fromEpochSeconds(expiredEpoch + i * 10L).toString()
            repo.recordListeningEvent(
                ListeningEvent(
                    id = "evt_exp_$i",
                    videoId = null,
                    trackTitle = "Old Track $i",
                    artistName = "Old Artist",
                    albumTitle = null,
                    durationSec = 180,
                    durationListenedSec = 180,
                    mbid = null,
                    source = ListeningEventSource.STREAM,
                    playedAt = playedIso,
                ),
                createdAtIso = playedIso,
            )
        }
    }

    private fun createScrobbleMockEngine(
        onNowPlaying: (Boolean) -> Unit,
        onScrobbleBatch: (Int) -> Unit,
    ): MockEngine =
        MockEngine { request ->
            val form = request.body as FormDataContent
            val params = form.formData
            val method = params["method"]
            val flatMap = params.names().associateWith { name -> params[name].orEmpty() }
            assertEquals(
                LastFmSignature.signParams(flatMap.filterKeys { it != "api_sig" }, "api_s"),
                flatMap["api_sig"],
            )
            val jsonType = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            when (method) {
                "track.updateNowPlaying" -> {
                    onNowPlaying(params["track"] == "Live Song" && params["artist"] == "Live Artist")
                    respond(content = """{"nowplaying":{}}""", status = HttpStatusCode.OK, headers = jsonType)
                }
                "track.scrobble" -> {
                    val count = params.names().count { it.startsWith("track[") }
                    onScrobbleBatch(count)
                    respond(
                        content = """{"scrobbles":{"@attr":{"accepted":$count,"ignored":0}}}""",
                        status = HttpStatusCode.OK,
                        headers = jsonType,
                    )
                }
                else -> error("Unexpected method: $method")
            }
        }

    private fun createRecentTracksMockEngine(): MockEngine =
        MockEngine { request ->
            val page = request.url.parameters["page"]
            assertEquals("200", request.url.parameters["limit"])
            val payload =
                when (page) {
                    "1" ->
                        """
                        {
                          "recenttracks": {
                            "@attr": {"page": "1", "totalPages": "2", "total": "3"},
                            "track": [
                              {
                                "artist": {"#text": "Artist 1"},
                                "name": "Now Playing Track",
                                "album": {"#text": "Album 1"},
                                "@attr": {"nowplaying": "true"}
                              },
                              {
                                "artist": {"#text": "HOME"},
                                "name": "Resonance",
                                "album": {"#text": "Odyssey"},
                                "mbid": "mbid-1",
                                "date": {"uts": "1765300000"}
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    else ->
                        """
                        {
                          "recenttracks": {
                            "@attr": {"page": "2", "totalPages": "2", "total": "3"},
                            "track": [
                              {
                                "artist": {"#text": "Daft Punk"},
                                "name": "Voyager",
                                "album": {"#text": "Discovery"},
                                "date": {"uts": "1765200000"}
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                }
            respond(
                content = payload,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
}
