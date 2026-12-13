package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.auth.InMemoryAuthSessionStore
import dev.yesandbox.ytmvault.auth.YouTubeAuthSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.media.InnerTubeClient
import dev.yesandbox.ytmvault.media.InnerTubeYouTubeMediaProvider
import dev.yesandbox.ytmvault.media.StreamCache
import dev.yesandbox.ytmvault.media.StreamFallbackResolver
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InnerTubeYouTubeMediaProviderTest {
    @Test
    fun `searchTracks parses InnerTube results without auth headers`() =
        runTest {
            val capturedRequests = mutableListOf<HttpRequestData>()
            val engine =
                MockEngine { request ->
                    capturedRequests.add(request)
                    respond(
                        content = SEARCH_RESPONSE_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val provider = createProvider(engine = engine, session = null)
            val tracks = provider.searchTracks(query = "night drive", limit = 10)

            assertEquals(1, tracks.size)
            val track = tracks.first()
            assertEquals("vid_001", track.videoId)
            assertEquals("Night Drive", track.title)
            assertEquals(listOf("Synth Artist"), track.artists)
            assertEquals("Neon EP", track.album)
            assertEquals(225, track.durationSec)
            assertEquals("https://lh3.googleusercontent.com/thumb.jpg", track.thumbnailUrl)

            val request = capturedRequests.single()
            assertTrue(request.url.encodedPath.endsWith("/search"))
            assertNull(request.headers["Authorization"])
        }

    @Test
    fun `fetchPlaylist normalizes browseId attaches SAPISIDHASH and parses tracks`() =
        runTest {
            val capturedRequests = mutableListOf<HttpRequestData>()
            val engine =
                MockEngine { request ->
                    capturedRequests.add(request)
                    respond(
                        content = PLAYLIST_RESPONSE_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val session =
                YouTubeAuthSession(
                    sapisid = "sap_secret",
                    secure3pApisid = "sap3p_secret",
                    authUser = "1",
                    pageId = "brand_42",
                    updatedAtIso = "2026-12-10T12:00:00Z",
                )
            val provider = createProvider(engine = engine, session = session)
            val snapshot = provider.fetchPlaylist("PLabc123")

            assertEquals("PLabc123", snapshot.browseId)
            assertEquals("Saved Synthwave", snapshot.title)
            assertEquals("Late night favorites", snapshot.description)
            assertEquals(1, snapshot.tracks.size)
            assertEquals("vid_002", snapshot.tracks.first().videoId)

            val request = capturedRequests.single()
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("VLPLabc123"))
            assertTrue(request.headers["Authorization"].orEmpty().startsWith("SAPISIDHASH 1700000000_"))
            assertEquals("1", request.headers["X-Goog-AuthUser"])
            assertEquals("brand_42", request.headers["X-Goog-PageId"])
        }

    @Test
    fun `resolveAudioStream tries public first then authenticated then fallback`() =
        runTest {
            val authAttempts = mutableListOf<Boolean>()
            val engine =
                MockEngine { request ->
                    val hasAuth = request.headers["Authorization"] != null
                    authAttempts.add(hasAuth)
                    val payload =
                        if (!hasAuth) {
                            PLAYER_LOGIN_REQUIRED_JSON
                        } else {
                            PLAYER_OK_JSON
                        }
                    respond(
                        content = payload,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val session =
                YouTubeAuthSession(
                    sapisid = "sap_secret",
                    updatedAtIso = "2026-12-10T12:00:00Z",
                )
            val provider = createProvider(engine = engine, session = session)

            val stream = provider.resolveAudioStream(videoId = "vid_private", allowAuthenticatedSession = true)
            assertNotNull(stream)
            assertEquals(listOf(false, true), authAttempts)
            assertTrue(stream.requiresAuthSession)
            assertEquals("opus", stream.codec)
            assertEquals(160, stream.bitrateKbps)
            assertEquals("https://rr1.googlevideo.com/videoplayback?itag=251", stream.streamUrl)
        }

    @Test
    fun `resolveAudioStream uses fallback resolver when InnerTube returns no stream`() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = PLAYER_LOGIN_REQUIRED_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val fallback =
                StreamFallbackResolver { videoId, _ ->
                    AudioStream(
                        videoId = videoId,
                        streamUrl = "https://fallback.example/audio.opus",
                        codec = "opus",
                        bitrateKbps = 128,
                        requiresAuthSession = false,
                    )
                }

            val provider = createProvider(engine = engine, session = null, fallbackResolver = fallback)
            val stream = provider.resolveAudioStream(videoId = "vid_fallback", allowAuthenticatedSession = false)

            assertNotNull(stream)
            assertFalse(stream.requiresAuthSession)
            assertEquals("https://fallback.example/audio.opus", stream.streamUrl)
        }

    @Test
    fun fetchAccountPlaylistsCallsBrowseWithAuthAndParsesPlaylists() =
        runTest {
            var capturedBody = ""
            var capturedAuth = ""
            val engine =
                MockEngine { request ->
                    capturedBody = (request.body as TextContent).text
                    capturedAuth = request.headers[HttpHeaders.Authorization].orEmpty()
                    respond(
                        content = ACCOUNT_PLAYLISTS_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val provider =
                createProvider(
                    engine = engine,
                    session =
                        YouTubeAuthSession(
                            sapisid = "sapi-secret",
                            authUser = "0",
                            updatedAtIso = "2026-12-13T00:00:00Z",
                        ),
                )

            val playlists = provider.fetchAccountPlaylists()
            assertTrue(capturedBody.contains("\"browseId\":\"FEmusic_liked_playlists\""))
            assertTrue(capturedAuth.startsWith("SAPISIDHASH "))
            assertEquals(2, playlists.size)
            assertEquals("VLLM", playlists[0].browseId)
            assertEquals("Liked Music", playlists[0].title)
            assertEquals("Auto playlist", playlists[0].subtitle)
            assertEquals("VLPL_MY_LIST", playlists[1].browseId)
            assertEquals("Roadtrip", playlists[1].title)
        }

    @Test
    fun `parsePlaylistSnapshot extracts durations from flexColumns and lengthSeconds`() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = MULTI_LAYOUT_PLAYLIST_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val provider = createProvider(engine = engine, session = null)
            val snapshot = provider.fetchPlaylist("PLmulti")

            assertEquals(3, snapshot.tracks.size)
            assertEquals(202, snapshot.tracks[0].durationSec) // from third flexColumn "3:22"
            assertEquals(375, snapshot.tracks[1].durationSec) // from lengthSeconds "375", ignoring title "4:33"
            assertEquals(3661, snapshot.tracks[2].durationSec) // from fixedColumns "1:01:01"
        }

    @Test
    fun `resolveAudioStream reuses StreamCache within TTL and refreshes after expiry`() =
        runTest {
            var playerCalls = 0
            val engine =
                MockEngine {
                    playerCalls++
                    respond(
                        content = PLAYER_OK_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            var nowMs = 1_000L
            val cache = StreamCache(ttlMs = 60_000L, nowProvider = { nowMs })
            val vault = AuthSessionVault(store = InMemoryAuthSessionStore(null))
            val provider =
                InnerTubeYouTubeMediaProvider(
                    innerTubeClient = InnerTubeClient(createSharedHttpClient(engine), vault, vaultJson),
                    streamCache = cache,
                )

            val first = provider.resolveAudioStream("vid_cached", allowAuthenticatedSession = true)
            val second = provider.resolveAudioStream("vid_cached", allowAuthenticatedSession = true)
            assertNotNull(first)
            assertEquals(first, second)
            assertEquals(1, playerCalls)

            nowMs += 60_001L
            provider.resolveAudioStream("vid_cached", allowAuthenticatedSession = true)
            assertEquals(2, playerCalls)
        }

    private fun createProvider(
        engine: MockEngine,
        session: YouTubeAuthSession?,
        fallbackResolver: StreamFallbackResolver? = null,
    ): InnerTubeYouTubeMediaProvider {
        val vault =
            AuthSessionVault(
                store = InMemoryAuthSessionStore(session),
                epochSecondsProvider = { 1_700_000_000L },
            )
        val client =
            InnerTubeClient(
                httpClient = createSharedHttpClient(engine),
                authSessionVault = vault,
                json = vaultJson,
            )
        return InnerTubeYouTubeMediaProvider(
            innerTubeClient = client,
            fallbackResolver = fallbackResolver,
        )
    }

    private companion object {
        val SEARCH_RESPONSE_JSON =
            """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_001" },
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [
                                                { "url": "https://lh3.googleusercontent.com/thumb.jpg" }
                                              ]
                                            }
                                          }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "Night Drive" } ] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  {
                                                    "text": "Synth Artist",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {
                                                        "browseEndpointContextSupportedConfigs": {
                                                          "browseEndpointContextMusicConfig": {
                                                            "pageType": "MUSIC_PAGE_TYPE_ARTIST"
                                                          }
                                                        }
                                                      }
                                                    }
                                                  },
                                                  { "text": " • " },
                                                  {
                                                    "text": "Neon EP",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {
                                                        "browseEndpointContextSupportedConfigs": {
                                                          "browseEndpointContextMusicConfig": {
                                                            "pageType": "MUSIC_PAGE_TYPE_ALBUM"
                                                          }
                                                        }
                                                      }
                                                    }
                                                  },
                                                  { "text": " • " },
                                                  { "text": "3:45" }
                                                ]
                                              }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val PLAYLIST_RESPONSE_JSON =
            """
            {
              "header": {
                "musicDetailHeaderRenderer": {
                  "title": { "runs": [ { "text": "Saved Synthwave" } ] },
                  "description": { "runs": [ { "text": "Late night favorites" } ] }
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicPlaylistShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_002" },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "Midnight Pulse" } ] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "Retrowave" }, { "text": " • " }, { "text": "4:02" } ] }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val PLAYER_LOGIN_REQUIRED_JSON =
            """
            {
              "playabilityStatus": {
                "status": "LOGIN_REQUIRED",
                "reason": "Sign in to confirm you're not a bot"
              }
            }
            """.trimIndent()

        val PLAYER_OK_JSON =
            """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  {
                    "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
                    "bitrate": 128000,
                    "url": "https://rr1.googlevideo.com/videoplayback?itag=140"
                  },
                  {
                    "mimeType": "audio/webm; codecs=\"opus\"",
                    "bitrate": 160000,
                    "url": "https://rr1.googlevideo.com/videoplayback?itag=251"
                  }
                ]
              }
            }
            """.trimIndent()

        val ACCOUNT_PLAYLISTS_JSON =
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "gridRenderer": {
                                  "items": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": { "runs": [{ "text": "New playlist" }] },
                                        "navigationEndpoint": {
                                          "createPlaylistEndpoint": {}
                                        }
                                      }
                                    },
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": { "runs": [{ "text": "Liked Music" }] },
                                        "subtitle": { "runs": [{ "text": "Auto playlist" }] },
                                        "navigationEndpoint": {
                                          "browseEndpoint": { "browseId": "VLLM" }
                                        },
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [
                                                { "url": "https://lh3.googleusercontent.com/liked.jpg" }
                                              ]
                                            }
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": { "runs": [{ "text": "Roadtrip" }] },
                                        "subtitle": { "runs": [{ "text": "Playlist • 18 songs" }] },
                                        "navigationEndpoint": {
                                          "browseEndpoint": { "browseId": "VLPL_MY_LIST" }
                                        }
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        private val MULTI_LAYOUT_PLAYLIST_JSON =
            """
            {
              "header": {
                "musicResponsiveHeaderRenderer": {
                  "title": { "runs": [{ "text": "Mixed Layouts" }] }
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicPlaylistShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_flex3" },
                                        "flexColumns": [
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Do not go, my love" }] } } },
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Elizabeth Bailey" }] } } },
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "3:22" }] } } }
                                        ]
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_len_sec", "lengthSeconds": "375" },
                                        "flexColumns": [
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "4:33" }] } } },
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "John Cage" }] } } }
                                        ]
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_fixed_hms" },
                                        "flexColumns": [
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Long Set" }] } } },
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "DJ" }] } } }
                                        ],
                                        "fixedColumns": [
                                          { "musicResponsiveListItemFixedColumnRenderer": { "text": { "simpleText": "1:01:01" } } }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()
    }
}
