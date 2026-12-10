package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.peersync.PeerHttpRequest
import dev.yesandbox.ytmvault.peersync.PeerPairResponse
import dev.yesandbox.ytmvault.peersync.PeerPairingInfo
import dev.yesandbox.ytmvault.peersync.PeerPairingUri
import dev.yesandbox.ytmvault.peersync.PeerSyncProtocol
import dev.yesandbox.ytmvault.peersync.PeerSyncServerHandler
import dev.yesandbox.ytmvault.peersync.PeerTrackManifestChunk
import dev.yesandbox.ytmvault.peersync.PlatformPeerSyncServer
import dev.yesandbox.ytmvault.peersync.WifiPeerSyncClient
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Suppress("TooManyFunctions")
class WifiPeerSyncIntegrationTest {
    private data class PeerNode(
        val root: File,
        val session: VaultDatabaseSession,
        val blobStore: PlatformVaultBlobStore,
        val repository: SqlDelightVaultRepository,
    )

    private data class SeededMediaFixture(
        val opusBytes: ByteArray,
        val opusSha: String,
        val m4aBytes: ByteArray,
        val m4aSha: String,
        val coverBytes: ByteArray,
    )

    private fun createPeerNode(name: String): PeerNode {
        val root = Files.createTempDirectory("ytmvault-p2p-$name").toFile()
        val dbDir = File(root, "db").apply { mkdirs() }
        val vaultDir = File(root, "vault").apply { mkdirs() }
        val session =
            openVaultDatabaseSession(
                VaultDatabaseDriverFactory(databaseDir = dbDir),
                dbName = "$name.db",
            )
        return PeerNode(
            root = root,
            session = session,
            blobStore = PlatformVaultBlobStore(vaultDir.absolutePath),
            repository = SqlDelightVaultRepository(session, vaultJson),
        )
    }

    @Test
    fun pairingUriRoundTripPreservesHostPortPinAndDeviceName() {
        val info =
            PeerPairingInfo(
                host = "192.168.1.42",
                port = 45_678,
                pin = "042918",
                deviceName = "Luis Pixel 9 & Linux",
                expiresAtEpochMs = 1_765_400_300_000L,
            )
        assertEquals(info, PeerPairingUri.decode(PeerPairingUri.encode(info)))
    }

    @Test
    fun endToEndLanPairingRangeTransferAndSha256Verification() =
        runTest {
            val serverNode = createPeerNode("server")
            val clientNode = createPeerNode("client")
            val httpClient = createSharedHttpClient()
            val idCounter = AtomicInteger(0)
            val nowMs = 1_765_400_000_000L
            val fixture = seedMediaFixture(serverNode, idCounter)

            val handler =
                PeerSyncServerHandler(
                    repository = serverNode.repository,
                    blobStore = serverNode.blobStore,
                    json = vaultJson,
                    deviceName = "Linux Desktop",
                    nowProvider = { nowMs },
                    random = Random(42),
                )
            val server = PlatformPeerSyncServer(handler)
            try {
                val endpoint = server.start(bindHost = "127.0.0.1", port = 0)
                val pairingUri = PeerPairingUri.encode(handler.createPairingSession(endpoint.host, endpoint.port))
                val client =
                    WifiPeerSyncClient(
                        httpClient = httpClient,
                        repository = clientNode.repository,
                        blobStore = clientNode.blobStore,
                        json = vaultJson,
                        nowProvider = { nowMs },
                        idGenerator = { "cli-${idCounter.incrementAndGet()}" },
                    )
                val report = client.pairAndSync(pairingUri, clientDeviceName = "Android Phone", rangeChunkBytes = 1_024)
                assertEquals("Linux Desktop", report.serverDeviceName)
                assertEquals(1, report.playlistsSynced)
                assertEquals(2, report.tracksUpserted)
                assertEquals(2, report.audioFilesTransferred)
                assertEquals(1, report.coverFilesTransferred)
                assertTrue(report.sha256Failures.isEmpty())
                val expectedBytes =
                    (fixture.opusBytes.size + fixture.m4aBytes.size + fixture.coverBytes.size).toLong()
                assertEquals(expectedBytes, report.bytesTransferred)

                verifySyncedTracks(clientNode, fixture)

                val secondReport =
                    client.pairAndSync(pairingUri, clientDeviceName = "Android Phone", rangeChunkBytes = 1_024)
                assertEquals(0, secondReport.audioFilesTransferred)
                assertEquals(0, secondReport.coverFilesTransferred)
                assertEquals(0L, secondReport.bytesTransferred)
            } finally {
                cleanupNodes(server, httpClient, serverNode, clientNode)
            }
        }

    @Test
    fun manifestEndpointClampsChunksToMax1000AndPaginates() =
        runTest {
            val serverNode = createPeerNode("chunk-srv")
            val clientNode = createPeerNode("chunk-cli")
            val httpClient = createSharedHttpClient()
            val idCounter = AtomicInteger(0)
            seedLargePlaylist(serverNode, idCounter, totalTracks = 1_050)

            val handler =
                PeerSyncServerHandler(
                    repository = serverNode.repository,
                    blobStore = serverNode.blobStore,
                    json = vaultJson,
                    nowProvider = { 1_765_400_000_000L },
                )
            val server = PlatformPeerSyncServer(handler)
            try {
                val endpoint = server.start(bindHost = "127.0.0.1", port = 0)
                val pairing = handler.createPairingSession(endpoint.host, endpoint.port)
                val token = pairViaHandler(handler, pairing.pin)
                val chunkResp =
                    handler.handle(
                        PeerHttpRequest(
                            method = "GET",
                            path = "/v1/manifest/tracks",
                            queryParams = mapOf("offset" to "0", "limit" to "5000"),
                            headers = mapOf("Authorization" to "Bearer $token"),
                        ),
                    )
                assertEquals(200, chunkResp.statusCode)
                val chunk = vaultJson.decodeFromString<PeerTrackManifestChunk>(chunkResp.body.decodeToString())
                assertEquals(PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE, chunk.tracks.size)
                assertEquals(1_050, chunk.totalCount)
                assertTrue(chunk.hasMore)

                val client =
                    WifiPeerSyncClient(
                        httpClient = httpClient,
                        repository = clientNode.repository,
                        blobStore = clientNode.blobStore,
                        json = vaultJson,
                        nowProvider = { 1_765_400_000_000L },
                        idGenerator = { "cli-${idCounter.incrementAndGet()}" },
                    )
                val report = client.pairAndSync(PeerPairingUri.encode(pairing))
                assertEquals(1_050, report.tracksUpserted)
                assertEquals(1_050, clientNode.repository.listAllTracks().size)
            } finally {
                cleanupNodes(server, httpClient, serverNode, clientNode)
            }
        }

    @Test
    fun sha256MismatchRejectsCorruptTransferAndPinExpiryRejectsStalePairing() =
        runTest {
            val serverNode = createPeerNode("sec-srv")
            val clientNode = createPeerNode("sec-cli")
            val httpClient = createSharedHttpClient()
            val idCounter = AtomicInteger(0)
            val clockMs = AtomicLong(1_765_400_000_000L)
            seedCorruptTrack(serverNode, idCounter)

            val handler =
                PeerSyncServerHandler(
                    repository = serverNode.repository,
                    blobStore = serverNode.blobStore,
                    json = vaultJson,
                    nowProvider = { clockMs.get() },
                )
            val server = PlatformPeerSyncServer(handler)
            try {
                val endpoint = server.start(bindHost = "127.0.0.1", port = 0)
                val pairing = handler.createPairingSession(endpoint.host, endpoint.port, ttlMs = 10_000L)
                val client =
                    WifiPeerSyncClient(
                        httpClient = httpClient,
                        repository = clientNode.repository,
                        blobStore = clientNode.blobStore,
                        json = vaultJson,
                        nowProvider = { clockMs.get() },
                        idGenerator = { "cli-${idCounter.incrementAndGet()}" },
                    )

                assertFailsWith<IllegalStateException> { client.pair(endpoint.host, endpoint.port, pin = "999999") }

                val report = client.pairAndSync(PeerPairingUri.encode(pairing), rangeChunkBytes = 512)
                assertEquals(0, report.audioFilesTransferred)
                assertEquals(listOf("vid-bad"), report.sha256Failures)
                assertNull(clientNode.repository.getTrackByVideoId("vid-bad")?.localAudioPath)

                assertEquals(401, handler.handle(PeerHttpRequest("GET", "/v1/manifest/summary")).statusCode)
                val session = client.pair(endpoint.host, endpoint.port, pairing.pin)
                val badRangeResp =
                    handler.handle(
                        PeerHttpRequest(
                            method = "GET",
                            path = "/v1/files/audio/vid-bad",
                            headers =
                                mapOf(
                                    "Authorization" to "Bearer ${session.sessionToken}",
                                    "Range" to "bytes=999999-",
                                ),
                        ),
                    )
                assertEquals(416, badRangeResp.statusCode)

                clockMs.addAndGet(15_000L)
                assertFalse(runCatching { client.pair(endpoint.host, endpoint.port, pairing.pin) }.isSuccess)
            } finally {
                cleanupNodes(server, httpClient, serverNode, clientNode)
            }
        }

    private suspend fun verifySyncedTracks(
        clientNode: PeerNode,
        fixture: SeededMediaFixture,
    ) {
        val syncedOpus = clientNode.repository.getTrackByVideoId("vid-opus")
        assertNotNull(syncedOpus)
        assertEquals(RemoteStatus.UNAVAILABLE_ON_YT, syncedOpus.remoteStatus)
        assertEquals(fixture.opusSha, syncedOpus.fileSha256)
        val opusAudioPath = assertNotNull(syncedOpus.localAudioPath)
        val opusCoverPath = assertNotNull(syncedOpus.localCoverPath)
        assertContentEquals(fixture.opusBytes, clientNode.blobStore.readBytes(opusAudioPath))
        assertContentEquals(fixture.coverBytes, clientNode.blobStore.readBytes(opusCoverPath))

        val syncedM4a = clientNode.repository.getTrackByVideoId("vid-m4a")
        assertNotNull(syncedM4a)
        assertEquals(fixture.m4aSha, syncedM4a.fileSha256)
        val m4aAudioPath = assertNotNull(syncedM4a.localAudioPath)
        assertContentEquals(fixture.m4aBytes, clientNode.blobStore.readBytes(m4aAudioPath))
    }

    private suspend fun seedMediaFixture(
        serverNode: PeerNode,
        idCounter: AtomicInteger,
    ): SeededMediaFixture {
        val opusBytes = ByteArray(5_120) { index -> ((index * 31) and 0xFF).toByte() }
        val m4aBytes = ByteArray(3_333) { index -> ((index * 17) and 0xFF).toByte() }
        val coverBytes = ByteArray(2_048) { index -> ((index * 7) and 0xFF).toByte() }
        val opusPath = serverNode.blobStore.writeAudio("vid-opus", "opus", opusBytes)
        val opusSha = serverNode.blobStore.sha256Hex(opusBytes)
        val m4aPath = serverNode.blobStore.writeAudio("vid-m4a", "m4a", m4aBytes)
        val m4aSha = serverNode.blobStore.sha256Hex(m4aBytes)
        val coverPath = serverNode.blobStore.writeCover("vid-opus", "jpg", coverBytes)

        serverNode.repository.saveImportedPlaylist(
            playlist = testPlaylist("pl-p2p", "Offline Vault", SyncMode.AUTO_OFFLINE),
            tracks =
                listOf(
                    ImportedTrackEntry(
                        position = 0,
                        videoId = "vid-opus",
                        replacementVideoId = null,
                        title = "Opus Track",
                        artists = persistentListOf("Artist A"),
                        album = "Album A",
                        durationSec = 200,
                        remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                        removedFromRemoteAt = "2026-12-10T11:00:00Z",
                        localAudioPath = opusPath,
                        localCoverPath = coverPath,
                        audioCodec = "opus",
                        bitrateKbps = 160,
                        fileSha256 = opusSha,
                        downloadedAt = "2026-12-10T12:00:00Z",
                    ),
                    ImportedTrackEntry(
                        position = 1,
                        videoId = "vid-m4a",
                        replacementVideoId = null,
                        title = "M4A Track",
                        artists = persistentListOf("Artist B"),
                        album = "Album B",
                        durationSec = 180,
                        remoteStatus = RemoteStatus.AVAILABLE,
                        removedFromRemoteAt = null,
                        localAudioPath = m4aPath,
                        localCoverPath = null,
                        audioCodec = "m4a",
                        bitrateKbps = 128,
                        fileSha256 = m4aSha,
                        downloadedAt = "2026-12-10T12:00:00Z",
                    ),
                ),
            nowIso = "2026-12-10T12:00:00Z",
            idGenerator = { "srv-${idCounter.incrementAndGet()}" },
        )
        return SeededMediaFixture(opusBytes, opusSha, m4aBytes, m4aSha, coverBytes)
    }

    private suspend fun seedLargePlaylist(
        serverNode: PeerNode,
        idCounter: AtomicInteger,
        totalTracks: Int,
    ) {
        val entries =
            (1..totalTracks).map { i ->
                ImportedTrackEntry(
                    position = i - 1,
                    videoId = "vid-$i",
                    replacementVideoId = null,
                    title = "Track $i",
                    artists = persistentListOf("Artist"),
                    album = null,
                    durationSec = 120,
                    remoteStatus = RemoteStatus.AVAILABLE,
                    removedFromRemoteAt = null,
                    localAudioPath = null,
                    localCoverPath = null,
                    audioCodec = null,
                    bitrateKbps = null,
                    fileSha256 = null,
                    downloadedAt = null,
                )
            }
        serverNode.repository.saveImportedPlaylist(
            playlist = testPlaylist("pl-large", "Large Playlist", SyncMode.MANUAL),
            tracks = entries,
            nowIso = "2026-12-10T12:00:00Z",
            idGenerator = { "id-${idCounter.incrementAndGet()}" },
        )
    }

    private suspend fun seedCorruptTrack(
        serverNode: PeerNode,
        idCounter: AtomicInteger,
    ) {
        val audioPath = serverNode.blobStore.writeAudio("vid-bad", "opus", ByteArray(1_500) { 0x5A })
        serverNode.repository.saveImportedPlaylist(
            playlist = testPlaylist("pl-sec", "Security Check", SyncMode.MANUAL),
            tracks =
                listOf(
                    ImportedTrackEntry(
                        position = 0,
                        videoId = "vid-bad",
                        replacementVideoId = null,
                        title = "Corrupt Audio",
                        artists = persistentListOf("Artist"),
                        album = null,
                        durationSec = 100,
                        remoteStatus = RemoteStatus.AVAILABLE,
                        removedFromRemoteAt = null,
                        localAudioPath = audioPath,
                        localCoverPath = null,
                        audioCodec = "opus",
                        bitrateKbps = 128,
                        fileSha256 = "0".repeat(64),
                        downloadedAt = "2026-12-10T12:00:00Z",
                    ),
                ),
            nowIso = "2026-12-10T12:00:00Z",
            idGenerator = { "srv-${idCounter.incrementAndGet()}" },
        )
    }

    private suspend fun pairViaHandler(
        handler: PeerSyncServerHandler,
        pin: String,
    ): String {
        val resp =
            handler.handle(
                PeerHttpRequest(
                    method = "POST",
                    path = "/v1/pair",
                    body = """{"pin":"$pin","clientDeviceName":"test"}""".encodeToByteArray(),
                ),
            )
        assertEquals(200, resp.statusCode)
        return vaultJson.decodeFromString<PeerPairResponse>(resp.body.decodeToString()).sessionToken
    }

    private fun testPlaylist(
        id: String,
        title: String,
        syncMode: SyncMode,
    ): Playlist =
        Playlist(
            id = id,
            ytBrowseId = null,
            title = title,
            description = null,
            coverLocalPath = null,
            syncMode = syncMode,
            autoHealEnabled = true,
            lastSyncedAt = null,
            createdAt = "2026-12-10T12:00:00Z",
            updatedAt = "2026-12-10T12:00:00Z",
        )

    private fun cleanupNodes(
        server: PlatformPeerSyncServer,
        httpClient: io.ktor.client.HttpClient,
        serverNode: PeerNode,
        clientNode: PeerNode,
    ) {
        server.stop()
        httpClient.close()
        serverNode.session.driver.close()
        clientNode.session.driver.close()
        serverNode.root.deleteRecursively()
        clientNode.root.deleteRecursively()
    }
}
