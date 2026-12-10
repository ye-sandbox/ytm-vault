package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.portability.AutoHealQueue
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.portability.PortabilityFormat
import dev.yesandbox.ytmvault.portability.VaultExportImport
import dev.yesandbox.ytmvault.portability.VaultManifest
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VaultExportImportTest {
    private fun withVaultEnv(block: suspend (VaultEnv) -> Unit) =
        runTest {
            val root = Files.createTempDirectory("ytmvault-portability-test").toFile()
            try {
                val dbDir = File(root, "db").apply { mkdirs() }
                val vaultDir = File(root, "vault").apply { mkdirs() }
                val exportDir = File(root, "exports").apply { mkdirs() }
                val session =
                    openVaultDatabaseSession(
                        VaultDatabaseDriverFactory(databaseDir = dbDir),
                        dbName = "portability_test.db",
                    )
                val blobStore = PlatformVaultBlobStore(vaultDir.absolutePath)
                val repository = SqlDelightVaultRepository(session, vaultJson)
                val autoHealCalls = mutableListOf<Pair<String, String>>()
                val idCounter = AtomicInteger(0)
                val service =
                    VaultExportImport(
                        repository = repository,
                        blobStore = blobStore,
                        json = vaultJson,
                        autoHealQueue = AutoHealQueue { videoId, playlistId -> autoHealCalls += videoId to playlistId },
                        nowProvider = { 1_765_400_000_000L },
                        idGenerator = { "id-${idCounter.incrementAndGet()}" },
                    )
                block(VaultEnv(exportDir, session, blobStore, repository, service, autoHealCalls))
            } finally {
                root.deleteRecursively()
            }
        }

    private fun samplePlaylist(
        id: String,
        title: String,
        browseId: String? = null,
        syncMode: SyncMode = SyncMode.AUTO_OFFLINE,
    ): Playlist =
        Playlist(
            id = id,
            ytBrowseId = browseId,
            title = title,
            description = "Export test",
            coverLocalPath = null,
            syncMode = syncMode,
            autoHealEnabled = true,
            lastSyncedAt = null,
            createdAt = "2026-12-08T10:00:00Z",
            updatedAt = "2026-12-08T10:00:00Z",
        )

    @Suppress("LongParameterList")
    private fun sampleEntry(
        position: Int,
        videoId: String,
        title: String = "Track $videoId",
        artists: List<String> = listOf("Artist $videoId"),
        album: String? = "Album $videoId",
        durationSec: Int = 200,
        remoteStatus: RemoteStatus = RemoteStatus.AVAILABLE,
        removedFromRemoteAt: String? = null,
        localAudioPath: String? = null,
        localCoverPath: String? = null,
        fileSha256: String? = null,
    ): ImportedTrackEntry =
        ImportedTrackEntry(
            position = position,
            videoId = videoId,
            replacementVideoId = null,
            title = title,
            artists = artists.toImmutableList(),
            album = album,
            durationSec = durationSec,
            remoteStatus = remoteStatus,
            removedFromRemoteAt = removedFromRemoteAt,
            localAudioPath = localAudioPath,
            localCoverPath = localCoverPath,
            audioCodec = if (localAudioPath != null) "opus" else null,
            bitrateKbps = if (localAudioPath != null) 128 else null,
            fileSha256 = fileSha256,
            downloadedAt = if (localAudioPath != null) "2026-12-08T10:00:00Z" else null,
        )

    @Test
    fun jsonRoundTripQueuesMissingDownloadsAndDeadTrackAutoHeal() =
        withVaultEnv { source ->
            val entries =
                listOf(
                    sampleEntry(position = 0, videoId = "vid_live", title = "Live Track"),
                    sampleEntry(
                        position = 1,
                        videoId = "vid_dead",
                        title = "Dead Track",
                        remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                        removedFromRemoteAt = "2026-12-01T10:15:00Z",
                    ),
                )
            var seedSeq = 0
            source.repository.saveImportedPlaylist(
                playlist = samplePlaylist("pl-1", "Roadtrip Mix", browseId = "VLPL_PORT_1"),
                tracks = entries,
                nowIso = "2026-12-08T10:00:00Z",
                idGenerator = { "seed-${++seedSeq}" },
            )

            val jsonText = source.service.exportJson("pl-1")
            val decoded = vaultJson.decodeFromString<VaultManifest>(jsonText)
            assertEquals(1, decoded.schemaVersion)
            assertEquals("2026-12-01T10:15:00Z", decoded.tracks[1].removedFromRemoteAt)

            withVaultEnv { target ->
                val report = target.service.importJson(jsonText)
                assertEquals(PortabilityFormat.YTVAULT_JSON, report.format)
                assertEquals(2, report.importedTrackCount)
                assertEquals(1, report.queuedForDownloadCount)
                assertEquals(1, report.queuedForAutoHealCount)
                assertEquals(listOf("vid_dead"), report.queuedAutoHealVideoIds)
                assertEquals(listOf("vid_dead" to report.playlistId), target.autoHealCalls)

                val queries = target.session.database.vaultDatabaseQueries
                assertNotNull(queries.selectDownloadJobByVideoId("vid_live").executeAsOneOrNull())
                assertNull(queries.selectDownloadJobByVideoId("vid_dead").executeAsOneOrNull())
                val deadItem = target.repository.getPlaylistItems(report.playlistId).first { it.videoId == "vid_dead" }
                assertEquals("2026-12-01T10:15:00Z", deadItem.removedFromRemoteAt)
            }
        }

    @Test
    fun zipRoundTripRestoresOfflineAudioAndCoversWithoutQueueing() =
        withVaultEnv { source ->
            val audio1 = "fake-opus-payload-1".encodeToByteArray()
            val cover1 = "fake-jpeg-cover-1".encodeToByteArray()
            val audio2 = "fake-opus-payload-2-preserved".encodeToByteArray()
            val sha1 = source.blobStore.sha256Hex(audio1)
            val sha2 = source.blobStore.sha256Hex(audio2)

            var zipSeq = 0
            source.repository.saveImportedPlaylist(
                playlist = samplePlaylist("pl-zip", "Offline Archive", browseId = "VLPL_ZIP"),
                tracks =
                    listOf(
                        sampleEntry(
                            position = 0,
                            videoId = "vid_1",
                            localAudioPath = source.blobStore.writeAudio("vid_1", "opus", audio1),
                            localCoverPath = source.blobStore.writeCover("vid_1", "jpg", cover1),
                            fileSha256 = sha1,
                        ),
                        sampleEntry(
                            position = 1,
                            videoId = "vid_2",
                            remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                            removedFromRemoteAt = "2026-12-01T12:00:00Z",
                            localAudioPath = source.blobStore.writeAudio("vid_2", "opus", audio2),
                            fileSha256 = sha2,
                        ),
                    ),
                nowIso = "2026-12-08T10:00:00Z",
                idGenerator = { "zip-seed-${++zipSeq}" },
            )

            val zipPath = File(source.exportDir, "offline_archive.ytvault.zip").absolutePath
            val exported = source.service.exportZip("pl-zip", zipPath)
            assertEquals("audio/vid_1.opus", exported.tracks[0].bundledAudioRelpath)
            assertEquals("covers/vid_1.jpg", exported.tracks[0].bundledCoverRelpath)

            withVaultEnv { target ->
                val report = target.service.importZip(zipPath)
                assertEquals(PortabilityFormat.YTVAULT_ZIP, report.format)
                assertEquals(2, report.restoredFromZipCount)
                assertEquals(0, report.queuedForDownloadCount)
                assertEquals(0, report.queuedForAutoHealCount)
                assertTrue(target.autoHealCalls.isEmpty())

                val restored1 = target.repository.getTrackByVideoId("vid_1")!!
                assertEquals(sha1, restored1.fileSha256)
                assertContentEquals(audio1, target.blobStore.readBytes(restored1.localAudioPath!!))
                assertContentEquals(cover1, target.blobStore.readBytes(restored1.localCoverPath!!))
                val restored2 = target.repository.getTrackByVideoId("vid_2")!!
                assertContentEquals(audio2, target.blobStore.readBytes(restored2.localAudioPath!!))
            }
        }

    @Test
    fun importDeduplicatesByVideoIdAndFileSha256() =
        withVaultEnv { env ->
            val sharedBytes = "shared-audio-content".encodeToByteArray()
            val sharedSha = env.blobStore.sha256Hex(sharedBytes)
            val existingAudio = env.blobStore.writeAudio("vid_existing", "opus", "existing-bytes".encodeToByteArray())
            val sharedAudio = env.blobStore.writeAudio("vid_original", "opus", sharedBytes)
            val existingSha = env.blobStore.sha256Hex("existing-bytes".encodeToByteArray())

            env.repository.saveImportedPlaylist(
                playlist = samplePlaylist("pl-base", "Base Vault", syncMode = SyncMode.MANUAL),
                tracks =
                    listOf(
                        sampleEntry(0, "vid_existing", localAudioPath = existingAudio, fileSha256 = existingSha),
                        sampleEntry(1, "vid_original", localAudioPath = sharedAudio, fileSha256 = sharedSha),
                    ),
                nowIso = "2026-12-08T10:00:00Z",
                idGenerator = { "base-item-${System.nanoTime()}" },
            )

            val incoming =
                """
                {
                  "schema_version": 1,
                  "exported_at": "2026-12-09T10:00:00Z",
                  "playlist": { "id": "pl-in", "title": "Incoming", "sync_mode": "AUTO_OFFLINE" },
                  "tracks": [
                    { "position": 0, "video_id": "vid_existing", "title": "Ex", "artists": ["A"], "duration_sec": 180 },
                    {
                      "position": 1, "video_id": "vid_alias", "title": "Alias",
                      "artists": ["A"], "duration_sec": 200, "file_sha256": "$sharedSha"
                    }
                  ]
                }
                """.trimIndent()

            val report = env.service.importJson(incoming)
            assertEquals(1, report.deduplicatedByVideoIdCount)
            assertEquals(1, report.deduplicatedBySha256Count)
            assertEquals(0, report.queuedForDownloadCount)
            val aliasTrack = env.repository.getTrackByVideoId("vid_alias")!!
            assertEquals(sharedAudio, aliasTrack.localAudioPath)
            assertEquals(sharedSha, aliasTrack.fileSha256)
        }

    @Test
    fun m3u8AndCsvRoundTripAndSchemaVersionValidation() =
        withVaultEnv { env ->
            env.repository.saveImportedPlaylist(
                playlist = samplePlaylist("pl-text", "Quoted, \"Special\" Mix", syncMode = SyncMode.MANUAL),
                tracks =
                    listOf(
                        sampleEntry(
                            position = 0,
                            videoId = "dQw4w9WgXcQ",
                            title = "Track, \"One\"",
                            artists = listOf("Artist A", "Artist B"),
                            album = "Album, X",
                            durationSec = 213,
                        ),
                    ),
                nowIso = "2026-12-08T10:00:00Z",
                idGenerator = { "text-item-1" },
            )

            val m3u8 = env.service.exportM3u8("pl-text")
            assertTrue(m3u8.contains("#EXTM3U"))
            assertTrue(m3u8.contains("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))

            val csv = env.service.exportCsv("pl-text")
            assertTrue(csv.contains("\"Track, \"\"One\"\"\""))

            withVaultEnv { target ->
                val m3u8Report = target.service.importM3u8(m3u8)
                assertEquals(PortabilityFormat.M3U8, m3u8Report.format)
                assertEquals("Track, \"One\"", target.repository.getTrackByVideoId("dQw4w9WgXcQ")?.title)

                val csvReport = target.service.importCsv(csv, playlistTitle = "CSV Restored")
                assertEquals(PortabilityFormat.CSV, csvReport.format)
                val csvTrack = target.repository.getTrackByVideoId("dQw4w9WgXcQ")!!
                assertEquals(listOf("Artist A", "Artist B"), csvTrack.artists)
                assertEquals("Album, X", csvTrack.album)

                val badManifest =
                    """
                    {
                      "schema_version": 99,
                      "exported_at": "2026-12-08T00:00:00Z",
                      "playlist": { "id": "x", "title": "Bad" },
                      "tracks": []
                    }
                    """.trimIndent()
                assertFailsWith<IllegalArgumentException> { target.service.importJson(badManifest) }
            }
        }

    private data class VaultEnv(
        val exportDir: File,
        val session: VaultDatabaseSession,
        val blobStore: PlatformVaultBlobStore,
        val repository: SqlDelightVaultRepository,
        val service: VaultExportImport,
        val autoHealCalls: MutableList<Pair<String, String>>,
    )
}
