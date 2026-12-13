package dev.yesandbox.ytmvault.lyrics

import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LrclibClientTest {
    @Test
    fun fetchLyricsReturnsExactMatchFromApiGet() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals("/api/get", request.url.encodedPath)
                    assertEquals("Nightcall", request.url.parameters["track_name"])
                    assertEquals("Kavinsky", request.url.parameters["artist_name"])
                    respond(
                        content =
                            """
                            {
                              "id": 42,
                              "trackName": "Nightcall",
                              "artistName": "Kavinsky",
                              "duration": 258.0,
                              "instrumental": false,
                              "plainLyrics": "There's something inside you",
                              "syncedLyrics": "[00:10.00]There's something inside you"
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

            val client = LrclibClient(createSharedHttpClient(engine), vaultJson)
            val result =
                client.fetchLyrics(
                    LyricsLookupQuery(
                        trackTitle = "Nightcall",
                        artistName = "Kavinsky",
                        albumName = "OutRun",
                        durationSec = 258,
                    ),
                )

            assertNotNull(result)
            assertEquals("[00:10.00]There's something inside you", result.syncedLrc)
            assertEquals("There's something inside you", result.plainLyrics)
            assertEquals("LRCLIB", result.source)
        }

    @Test
    fun fetchLyricsFallsBackToSearchAndPicksClosestSyncedMatch() =
        runTest {
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/api/get" ->
                            respond(
                                content = """{"statusCode":404,"error":"Not Found"}""",
                                status = HttpStatusCode.NotFound,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        "/api/search" ->
                            respond(
                                content =
                                    """
                                    [
                                      {
                                        "id": 1,
                                        "trackName": "Resonance",
                                        "artistName": "HOME",
                                        "duration": 120.0,
                                        "syncedLyrics": "[00:05.00]Wrong duration"
                                      },
                                      {
                                        "id": 2,
                                        "trackName": "Resonance",
                                        "artistName": "HOME",
                                        "duration": 212.0,
                                        "syncedLyrics": "[00:12.00]Best match"
                                      }
                                    ]
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        else -> error("Unexpected path ${request.url.encodedPath}")
                    }
                }

            val client = LrclibClient(createSharedHttpClient(engine), vaultJson)
            val result =
                client.fetchLyrics(
                    LyricsLookupQuery(
                        trackTitle = "Resonance",
                        artistName = "HOME",
                        durationSec = 213,
                    ),
                )

            assertNotNull(result)
            assertEquals("[00:12.00]Best match", result.syncedLrc)
        }

    @Test
    fun fetchLyricsReturnsNullWhenSearchIsEmptyAndThrowsOnServerError() =
        runTest {
            val notFoundEngine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/api/get" -> respond("", HttpStatusCode.NotFound)
                        "/api/search" ->
                            respond(
                                "[]",
                                HttpStatusCode.OK,
                                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        else -> respond("", HttpStatusCode.NotFound)
                    }
                }
            val notFoundClient = LrclibClient(createSharedHttpClient(notFoundEngine), vaultJson)
            assertNull(notFoundClient.fetchLyrics(LyricsLookupQuery("Unknown", "Artist")))

            val errorEngine = MockEngine { respond("upstream error", HttpStatusCode.InternalServerError) }
            val errorClient = LrclibClient(createSharedHttpClient(errorEngine), vaultJson)
            assertFailsWith<IllegalStateException> {
                errorClient.fetchLyrics(LyricsLookupQuery("Nightcall", "Kavinsky"))
            }
        }
}
