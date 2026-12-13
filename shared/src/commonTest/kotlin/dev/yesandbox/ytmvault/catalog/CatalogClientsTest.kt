package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioSourceProvider
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.CatalogProvider
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogClientsTest {
    @Test
    fun deezerClientSearchesAndLooksUpByIsrcAndPlaylist() =
        runTest {
            val client = DeezerPublicCatalogClient(createSharedHttpClient(deezerMockEngine()), vaultJson)
            val searchResults = client.searchCatalogTracks("Midnight City")
            assertEquals(1, searchResults.size)
            assertEquals("FR9W11103842", searchResults.first().isrc)
            assertEquals(2011, searchResults.first().releaseYear)
            assertEquals("https://cdn.deezer.test/1000.jpg", searchResults.first().coverUrl)

            val byIsrc = client.lookupByIsrc("fr9w11103842")
            assertNotNull(byIsrc)
            assertEquals("Hurry Up, We're Dreaming", byIsrc.album)

            val playlist = client.fetchCatalogPlaylist("999")
            assertNotNull(playlist)
            assertEquals("Night Drive", playlist.title)
            assertEquals(1, playlist.tracks.size)
        }

    @Test
    fun musicBrainzAndCoverArtArchiveResolveMbidGenreAndHdCover() =
        runTest {
            val http = createSharedHttpClient(musicBrainzMockEngine())
            val mb = MusicBrainzEnricher(http, vaultJson)
            val caa = CoverArtArchiveClient(http, vaultJson)

            val match = mb.searchRecording(title = "Midnight City", artist = "M83")
            assertNotNull(match)
            assertEquals("rec-mbid-1", match.recordingMbid)
            assertEquals("rel-mbid-1", match.releaseMbid)
            assertEquals(2011, match.releaseYear)
            assertEquals("Synthpop", match.genre)
            assertEquals("FR9W11103842", match.isrc)

            val coverUrl = caa.fetchFrontCoverUrl("rel-mbid-1")
            assertEquals("https://caa.test/1200.jpg", coverUrl)
        }

    @Test
    fun listenBrainzSubmitsNowPlayingAndBatchListensWithTokenAuth() =
        runTest {
            var lastAuthHeader: String? = null
            var lastBody: String? = null
            val engine =
                MockEngine { request ->
                    lastAuthHeader = request.headers[HttpHeaders.Authorization]
                    lastBody = (request.body as? TextContent)?.text
                    respond("""{"status":"ok"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
                }

            val http = createSharedHttpClient(engine)
            val noTokenClient = ListenBrainzScrobbleClient(http, vaultJson, tokenProvider = { null })
            assertEquals(ListenBrainzResult.MissingToken, noTokenClient.submitNowPlaying("Track", "Artist"))

            val client = ListenBrainzScrobbleClient(http, vaultJson, tokenProvider = { "lb-secret-token" })
            val npResult =
                client.submitNowPlaying(
                    trackTitle = "Track 1",
                    artistName = "Artist 1",
                    albumTitle = "Album 1",
                    durationSec = 200,
                    mbid = "rec-1",
                    isrc = "US12345",
                )
            assertEquals(ListenBrainzResult.Submitted(1), npResult)
            assertEquals("Token lb-secret-token", lastAuthHeader)
            assertTrue(lastBody.orEmpty().contains("\"listen_type\":\"playing_now\""))

            val batchResult = client.submitListens(sampleListeningEvents())
            assertEquals(ListenBrainzResult.Submitted(2), batchResult)
            assertTrue(lastBody.orEmpty().contains("\"listen_type\":\"import\""))
        }

    @Test
    fun youTubeMediaProviderBridgesCatalogProviderAndAudioSourceProvider() =
        runTest {
            val bridge: YouTubeMediaProvider = FakeBridgeMediaProvider()
            val catalog: CatalogProvider = bridge
            val audio: AudioSourceProvider = bridge

            val catalogTracks = catalog.searchCatalogTracks("Song")
            assertEquals("youtube_music", catalog.sourceName)
            assertEquals(1, catalogTracks.size)
            assertEquals("vid-1", catalogTracks.first().sourceId)

            val audioTracks = audio.searchAudioSources("Song")
            assertEquals(1, audioTracks.size)
            assertNull(audio.resolveAudioStream("vid-1", allowAuthenticatedSession = false))
        }

    private fun deezerMockEngine(): MockEngine =
        MockEngine { request ->
            val path = request.url.encodedPath
            val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
            when {
                path.endsWith("/search") -> respond(content = deezerSearchJson(), headers = jsonHeaders)
                path.endsWith("/track/isrc:FR9W11103842") -> respond(content = deezerIsrcJson(), headers = jsonHeaders)
                path.endsWith("/playlist/999") -> respond(content = deezerPlaylistJson(), headers = jsonHeaders)
                else -> respond("", HttpStatusCode.NotFound)
            }
        }

    private fun deezerSearchJson(): String =
        """
        {
          "data": [
            {
              "id": 101,
              "title": "Midnight City",
              "duration": 244,
              "isrc": "FR9W11103842",
              "release_date": "2011-10-18",
              "artist": { "name": "M83" },
              "album": {
                "title": "Hurry Up, We're Dreaming",
                "cover_xl": "https://cdn.deezer.test/1000.jpg"
              }
            }
          ]
        }
        """.trimIndent()

    private fun deezerIsrcJson(): String =
        """
        {
          "id": 101,
          "title": "Midnight City",
          "duration": 244,
          "isrc": "FR9W11103842",
          "release_date": "2011-10-18",
          "contributors": [{ "name": "M83" }],
          "album": { "title": "Hurry Up, We're Dreaming", "cover_big": "https://cdn.deezer.test/500.jpg" }
        }
        """.trimIndent()

    private fun deezerPlaylistJson(): String =
        """
        {
          "id": 999,
          "title": "Night Drive",
          "description": "Synth classics",
          "picture_xl": "https://cdn.deezer.test/pl.jpg",
          "tracks": {
            "data": [
              {
                "id": 101,
                "title": "Midnight City",
                "duration": 244,
                "artist": { "name": "M83" }
              }
            ]
          }
        }
        """.trimIndent()

    private fun musicBrainzMockEngine(): MockEngine =
        MockEngine { request ->
            val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
            when {
                request.url.host == "musicbrainz.org" ->
                    respond(
                        content =
                            """
                            {
                              "recordings": [
                                {
                                  "id": "rec-mbid-1",
                                  "title": "Midnight City",
                                  "first-release-date": "2011-10-18",
                                  "isrcs": ["FR9W11103842"],
                                  "releases": [
                                    { "id": "rel-mbid-1", "title": "Hurry Up, We're Dreaming", "date": "2011" }
                                  ],
                                  "tags": [
                                    { "name": "synthpop", "count": 12 },
                                    { "name": "electronic", "count": 5 }
                                  ]
                                }
                              ]
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                request.url.host == "coverartarchive.org" ->
                    respond(
                        content =
                            """
                            {
                              "images": [
                                {
                                  "front": true,
                                  "image": "https://caa.test/full.jpg",
                                  "thumbnails": {
                                    "1200": "https://caa.test/1200.jpg",
                                    "500": "https://caa.test/500.jpg"
                                  }
                                }
                              ]
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

    private fun sampleListeningEvents(): List<ListeningEvent> =
        listOf(
            ListeningEvent(
                id = "e1",
                videoId = "v1",
                trackTitle = "Track 1",
                artistName = "Artist 1",
                albumTitle = "Album 1",
                durationSec = 200,
                durationListenedSec = 180,
                mbid = "rec-1",
                source = ListeningEventSource.LOCAL_VAULT,
                playedAt = "2026-12-13T10:00:00Z",
            ),
            ListeningEvent(
                id = "e2",
                videoId = "v2",
                trackTitle = "Track 2",
                artistName = "Artist 2",
                albumTitle = null,
                durationSec = 150,
                durationListenedSec = 150,
                mbid = null,
                source = ListeningEventSource.STREAM,
                playedAt = "2026-12-13T10:05:00Z",
            ),
        )

    private class FakeBridgeMediaProvider : YouTubeMediaProvider {
        override suspend fun searchTracks(
            query: String,
            limit: Int,
        ): ImmutableList<RemoteTrack> =
            persistentListOf(
                RemoteTrack(
                    videoId = "vid-1",
                    title = "Song",
                    artists = persistentListOf("Artist"),
                    album = "Album",
                    durationSec = 180,
                    thumbnailUrl = "https://img.test/1.jpg",
                ),
            )

        override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
            RemotePlaylistSnapshot(
                browseId = browseId,
                title = "Mix",
                description = null,
                tracks = persistentListOf(),
            )

        override suspend fun resolveAudioStream(
            videoId: String,
            allowAuthenticatedSession: Boolean,
        ): AudioStream? = null
    }
}
