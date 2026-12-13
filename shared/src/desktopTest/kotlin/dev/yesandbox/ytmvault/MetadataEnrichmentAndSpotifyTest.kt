package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.catalog.CoverArtArchiveClient
import dev.yesandbox.ytmvault.catalog.DeezerPublicCatalogClient
import dev.yesandbox.ytmvault.catalog.MetadataEnrichmentPipeline
import dev.yesandbox.ytmvault.catalog.MusicBrainzEnricher
import dev.yesandbox.ytmvault.catalog.SpotifyPlaylistImporter
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.downloader.AudioMetadataTagger
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MetadataEnrichmentAndSpotifyTest {
    @Test
    fun enrichmentPipelinePersistsSqliteMetadataAndRetagsLocalOpusFile() =
        runTest {
            val repository = createInMemoryRepository()
            val tempDir = Files.createTempDirectory("ytmvault-enrich-test").toFile()
            val blobStore = PlatformVaultBlobStore(tempDir.absolutePath)
            val initialOpus = createMinimalOpusBytes()
            val audioPath = blobStore.writeAudio("vid-enrich-1", "opus", initialOpus)
            val initialSha = blobStore.sha256Hex(initialOpus)

            seedTrackForEnrichment(repository, audioPath, initialSha)
            val http = createSharedHttpClient(enrichmentMockEngine())
            val pipeline =
                MetadataEnrichmentPipeline(
                    repository = repository,
                    deezerClient = DeezerPublicCatalogClient(http, vaultJson),
                    musicBrainzEnricher = MusicBrainzEnricher(http, vaultJson),
                    coverArtClient = CoverArtArchiveClient(http, vaultJson),
                    blobStore = blobStore,
                    tagger = AudioMetadataTagger(),
                    httpClient = http,
                )

            assertEquals(1, repository.getTracksPendingEnrichment().size)
            val result = pipeline.enrichTrack("vid-enrich-1", retagLocalAudio = true)
            assertNotNull(result)
            assertTrue(result.retaggedLocalAudio)
            assertEquals("The Dark Side of the Moon", result.album)
            assertEquals(1973, result.releaseYear)
            assertEquals("Progressive rock", result.genre)
            assertEquals("GBN9Y1100079", result.isrc)
            assertEquals("mbid-time-1", result.mbid)

            val persisted = repository.getTrackByVideoId("vid-enrich-1")
            assertNotNull(persisted)
            assertEquals(1973, persisted.releaseYear)
            assertEquals("Progressive rock", persisted.genre)
            assertNotEquals(initialSha, persisted.fileSha256)

            val retaggedText = blobStore.readBytes(audioPath).decodeToString()
            assertTrue(retaggedText.contains("DATE=1973"))
            assertTrue(retaggedText.contains("ISRC=GBN9Y1100079"))
            assertTrue(repository.getTracksPendingEnrichment().isEmpty())
            tempDir.deleteRecursively()
        }

    @Test
    fun spotifyPlaylistImporterResolvesTracksViaYouTubeAndPersistsMetadata() =
        runTest {
            val repository = createInMemoryRepository()
            val mediaProvider = FakeYouTubeSearchProvider()
            val http = createSharedHttpClient(spotifyMockEngine())
            val importer =
                SpotifyPlaylistImporter(
                    httpClient = http,
                    json = vaultJson,
                    mediaProvider = mediaProvider,
                    autoHealMatcher = AutoHealMatcher(mediaProvider = mediaProvider, repository = repository),
                    repository = repository,
                )

            val authUrl =
                importer.buildAuthorizeUrl(
                    clientId = "client-1",
                    redirectUri = "ytmvault://callback",
                    codeChallenge = "challenge-abc",
                    state = "state-1",
                )
            assertTrue(authUrl.contains("code_challenge_method=S256"))

            val token = importer.exchangeAuthorizationCode("client-1", "code-1", "ytmvault://callback", "verifier-1")
            assertNotNull(token)
            val importResult =
                importer.importPlaylist(
                    playlistId = "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=xyz",
                    accessToken = token.accessToken,
                )
            assertNotNull(importResult)
            assertEquals("Today's Top Hits", importResult.title)
            assertEquals(1, importResult.resolvedTracks)
            assertTrue(importResult.unresolvedTitles.isEmpty())

            val importedTrack = repository.getTrackByVideoId("yt-blinding-lights")
            assertNotNull(importedTrack)
            assertEquals("USUG11904206", importedTrack.isrc)
            assertEquals(2020, importedTrack.releaseYear)
            assertEquals("https://i.scdn.co/image/afterhours.jpg", importedTrack.hdCoverUrl)
            assertEquals("spotify", importedTrack.metadataSource)
        }

    private fun createInMemoryRepository(): SqlDelightVaultRepository {
        val session =
            openVaultDatabaseSession(
                driverFactory = VaultDatabaseDriverFactory(),
                dbName = VaultDatabaseDriverFactory.IN_MEMORY_DB_NAME,
            )
        return SqlDelightVaultRepository(session, vaultJson)
    }

    private suspend fun seedTrackForEnrichment(
        repository: SqlDelightVaultRepository,
        audioPath: String,
        initialSha: String,
    ) {
        val now = "2026-12-13T12:00:00Z"
        repository.saveImportedPlaylist(
            playlist =
                Playlist(
                    id = "pl-1",
                    ytBrowseId = null,
                    title = "Test Mix",
                    description = null,
                    coverLocalPath = null,
                    syncMode = SyncMode.MANUAL,
                    autoHealEnabled = true,
                    lastSyncedAt = null,
                    createdAt = now,
                    updatedAt = now,
                ),
            tracks =
                listOf(
                    ImportedTrackEntry(
                        position = 0,
                        videoId = "vid-enrich-1",
                        replacementVideoId = null,
                        title = "Time",
                        artists = persistentListOf("Pink Floyd"),
                        album = null,
                        durationSec = 413,
                        remoteStatus = RemoteStatus.AVAILABLE,
                        removedFromRemoteAt = null,
                        localAudioPath = audioPath,
                        localCoverPath = null,
                        audioCodec = "opus",
                        bitrateKbps = 128,
                        fileSha256 = initialSha,
                        downloadedAt = now,
                    ),
                ),
            nowIso = now,
            idGenerator = { "item-1" },
        )
    }

    private fun enrichmentMockEngine(): MockEngine =
        MockEngine { request ->
            val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
            val fakeCover = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
            when (request.url.host) {
                "api.deezer.com" ->
                    respond(
                        content =
                            """
                            {
                              "data": [
                                {
                                  "id": 555,
                                  "title": "Time",
                                  "duration": 413,
                                  "isrc": "GBN9Y1100079",
                                  "release_date": "1973-03-01",
                                  "artist": { "name": "Pink Floyd" },
                                  "album": {
                                    "title": "The Dark Side of the Moon",
                                    "cover_xl": "https://cdn.deezer.test/dsotm.jpg"
                                  }
                                }
                              ]
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                "musicbrainz.org" ->
                    respond(
                        content =
                            """
                            {
                              "recordings": [
                                {
                                  "id": "mbid-time-1",
                                  "title": "Time",
                                  "first-release-date": "1973-03-01",
                                  "releases": [{ "id": "rel-dsotm", "title": "The Dark Side of the Moon" }],
                                  "tags": [{ "name": "progressive rock", "count": 42 }]
                                }
                              ]
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                "cdn.deezer.test" ->
                    respond(
                        content = fakeCover,
                        headers = headersOf(HttpHeaders.ContentType, "image/jpeg"),
                    )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

    private fun spotifyMockEngine(): MockEngine =
        MockEngine { request ->
            val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
            val path = request.url.encodedPath
            when {
                path.endsWith("/api/token") ->
                    respond(
                        content = """{"access_token":"sp-access-123","token_type":"Bearer","expires_in":3600}""",
                        headers = jsonHeaders,
                    )

                path.endsWith("/v1/playlists/37i9dQZF1DXcBWIGoYBM5M") ->
                    respond(
                        content =
                            """
                            {
                              "id": "37i9dQZF1DXcBWIGoYBM5M",
                              "name": "Today's Top Hits",
                              "description": "Imported from Spotify",
                              "images": [{ "url": "https://i.scdn.co/image/pl-cover.jpg" }]
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                path.endsWith("/v1/playlists/37i9dQZF1DXcBWIGoYBM5M/tracks") ->
                    respond(
                        content =
                            """
                            {
                              "items": [
                                {
                                  "track": {
                                    "id": "sp-t1",
                                    "name": "Blinding Lights",
                                    "duration_ms": 200000,
                                    "artists": [{ "name": "The Weeknd" }],
                                    "album": {
                                      "name": "After Hours",
                                      "release_date": "2020-03-20",
                                      "images": [{ "url": "https://i.scdn.co/image/afterhours.jpg" }]
                                    },
                                    "external_ids": { "isrc": "USUG11904206" }
                                  }
                                }
                              ],
                              "next": null
                            }
                            """.trimIndent(),
                        headers = jsonHeaders,
                    )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

    private fun createMinimalOpusBytes(): ByteArray {
        val opusHeadPacket = "OpusHead".encodeToByteArray() + ByteArray(11)
        val opusTagsPacket =
            "OpusTags".encodeToByteArray() +
                byteArrayOf(4, 0, 0, 0) +
                "test".encodeToByteArray() +
                byteArrayOf(0, 0, 0, 0)
        return buildOggPage(opusHeadPacket, seq = 0) +
            buildOggPage(opusTagsPacket, seq = 1) +
            buildOggPage(byteArrayOf(1, 2, 3, 4), seq = 2)
    }

    private fun buildOggPage(
        payload: ByteArray,
        seq: Int,
    ): ByteArray {
        val page = ByteArray(28 + payload.size)
        "OggS".encodeToByteArray().copyInto(page, 0)
        page[4] = 0
        page[5] = 0
        page[14] = 1
        page[18] = (seq and 0xFF).toByte()
        page[26] = 1
        page[27] = payload.size.toByte()
        payload.copyInto(page, 28)
        return page
    }

    private class FakeYouTubeSearchProvider : YouTubeMediaProvider {
        override suspend fun searchTracks(
            query: String,
            limit: Int,
        ): ImmutableList<RemoteTrack> =
            persistentListOf(
                RemoteTrack(
                    videoId = "yt-blinding-lights",
                    title = "Blinding Lights",
                    artists = persistentListOf("The Weeknd"),
                    album = "After Hours",
                    durationSec = 201,
                    thumbnailUrl = "https://yt.img/bl.jpg",
                ),
            )

        override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
            RemotePlaylistSnapshot(browseId, "", null, persistentListOf())

        override suspend fun resolveAudioStream(
            videoId: String,
            allowAuthenticatedSession: Boolean,
        ): AudioStream? = null
    }
}
