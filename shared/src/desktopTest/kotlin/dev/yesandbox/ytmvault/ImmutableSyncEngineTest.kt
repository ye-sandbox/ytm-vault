package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImmutableSyncEngineTest {
    private class FakeYouTubeMediaProvider : YouTubeMediaProvider {
        val playlists = mutableMapOf<String, RemotePlaylistSnapshot>()

        override suspend fun searchTracks(
            query: String,
            limit: Int,
        ): ImmutableList<RemoteTrack> = persistentListOf()

        override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
            requireNotNull(playlists[browseId]) { "Missing fake playlist $browseId" }

        override suspend fun resolveAudioStream(
            videoId: String,
            allowAuthenticatedSession: Boolean,
        ): AudioStream? = null
    }

    private fun withTestSession(block: suspend (VaultDatabaseSession) -> Unit) =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-sync-test").toFile()
            try {
                val driverFactory = VaultDatabaseDriverFactory(databaseDir = tempDir)
                val session = openVaultDatabaseSession(driverFactory, dbName = "sync_test.db")
                block(session)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private fun sampleTrack(
        videoId: String,
        title: String = "Track $videoId",
    ): RemoteTrack =
        RemoteTrack(
            videoId = videoId,
            title = title,
            artists = persistentListOf("Artist $videoId"),
            album = "Album $videoId",
            durationSec = 200,
            thumbnailUrl = null,
        )

    private fun snapshot(
        browseId: String,
        title: String,
        vararg videoIds: String,
    ): RemotePlaylistSnapshot =
        RemotePlaylistSnapshot(
            browseId = browseId,
            title = title,
            description = "My playlist",
            tracks = videoIds.map { sampleTrack(it) }.toImmutableList(),
        )

    @Test
    fun upstreamTrackRemovalAndReappearancePreserveLocalTrack() =
        withTestSession { session ->
            val provider = FakeYouTubeMediaProvider()
            val repository = SqlDelightVaultRepository(session, vaultJson)
            val idCounter = AtomicInteger(0)
            var currentTimeMs = 1_765_300_000_000L

            val engine =
                ImmutableSyncEngine(
                    mediaProvider = provider,
                    repository = repository,
                    nowProvider = { currentTimeMs },
                    idGenerator = { "id-${idCounter.incrementAndGet()}" },
                )

            provider.playlists["VLPL_1"] = snapshot("VLPL_1", "Favorites", "vid_a", "vid_b", "vid_c")
            val firstSync = engine.syncPlaylist("VLPL_1")
            assertEquals(3, firstSync.addedCount)
            assertEquals(0, firstSync.tombstonedCount)

            // Upstream removes vid_b
            currentTimeMs += 60_000L
            provider.playlists["VLPL_1"] = snapshot("VLPL_1", "Favorites", "vid_a", "vid_c")
            val secondSync = engine.syncPlaylist("VLPL_1")
            assertEquals(0, secondSync.addedCount)
            assertEquals(1, secondSync.tombstonedCount)
            assertEquals(3, repository.getPlaylistTracks(firstSync.playlistId).size)
            assertEquals(RemoteStatus.UNAVAILABLE_ON_YT, repository.getTrackByVideoId("vid_b")?.remoteStatus)
            val removedItem = repository.getPlaylistItems(firstSync.playlistId).first { it.videoId == "vid_b" }
            assertNotNull(removedItem.removedFromRemoteAt)

            // Upstream restores vid_b
            currentTimeMs += 60_000L
            provider.playlists["VLPL_1"] = snapshot("VLPL_1", "Favorites", "vid_a", "vid_b", "vid_c")
            val thirdSync = engine.syncPlaylist("VLPL_1")
            assertEquals(1, thirdSync.restoredCount)
            assertEquals(0, thirdSync.tombstonedCount)
            assertEquals(RemoteStatus.AVAILABLE, repository.getTrackByVideoId("vid_b")?.remoteStatus)
            val restoredItem = repository.getPlaylistItems(firstSync.playlistId).first { it.videoId == "vid_b" }
            assertNull(restoredItem.removedFromRemoteAt)
        }

    @Test
    fun multiPlaylistSharedTrackRetentionRespectsReferenceCount() =
        withTestSession { session ->
            val provider = FakeYouTubeMediaProvider()
            val repository = SqlDelightVaultRepository(session, vaultJson)
            val idCounter = AtomicInteger(0)

            val engine =
                ImmutableSyncEngine(
                    mediaProvider = provider,
                    repository = repository,
                    nowProvider = { 1_765_300_000_000L },
                    idGenerator = { "id-${idCounter.incrementAndGet()}" },
                )

            provider.playlists["VLPL_A"] =
                RemotePlaylistSnapshot(
                    browseId = "VLPL_A",
                    title = "Playlist A",
                    description = null,
                    tracks = persistentListOf(sampleTrack("shared_vid"), sampleTrack("only_a")),
                )
            provider.playlists["VLPL_B"] =
                RemotePlaylistSnapshot(
                    browseId = "VLPL_B",
                    title = "Playlist B",
                    description = null,
                    tracks = persistentListOf(sampleTrack("shared_vid")),
                )

            val syncA = engine.syncPlaylist("VLPL_A")
            val syncB = engine.syncPlaylist("VLPL_B")

            session.writeImmediate {
                updateTrackLocalMedia(
                    local_audio_path = "/vault/audio/shared_vid.opus",
                    local_cover_path = null,
                    audio_codec = "opus",
                    bitrate_kbps = 160L,
                    file_sha256 = "abc123",
                    downloaded_at = "2026-12-10T10:00:00Z",
                    updated_at = "2026-12-10T10:00:00Z",
                    video_id = "shared_vid",
                )
            }

            // Deleting from Playlist A must retain shared track because Playlist B still references it
            val deleteFromA = repository.deleteTrackFromPlaylistLocally(syncA.playlistId, "shared_vid")
            assertTrue(deleteFromA.markedDeletedLocally)
            assertEquals(1L, deleteFromA.activeReferencesRemaining)
            assertNull(deleteFromA.localAudioPathToPurge)
            assertNotNull(repository.getTrackByVideoId("shared_vid"))

            // Deleting from Playlist B drops ref count to 0 and surfaces localAudioPathToPurge
            val deleteFromB = repository.deleteTrackFromPlaylistLocally(syncB.playlistId, "shared_vid")
            assertTrue(deleteFromB.markedDeletedLocally)
            assertEquals(0L, deleteFromB.activeReferencesRemaining)
            assertEquals("/vault/audio/shared_vid.opus", deleteFromB.localAudioPathToPurge)
            assertTrue(repository.purgeUnreferencedTrack("shared_vid"))
            assertNull(repository.getTrackByVideoId("shared_vid"))
        }

    @Test
    fun chunkedBatchSyncHandlesOverOneThousandTracks() =
        withTestSession { session ->
            val provider = FakeYouTubeMediaProvider()
            val repository = SqlDelightVaultRepository(session, vaultJson)
            val idCounter = AtomicInteger(0)

            val engine =
                ImmutableSyncEngine(
                    mediaProvider = provider,
                    repository = repository,
                    nowProvider = { 1_765_300_000_000L },
                    idGenerator = { "id-${idCounter.incrementAndGet()}" },
                )

            val largeTracks = (1..1_250).map { index -> sampleTrack("vid_$index") }.toImmutableList()
            provider.playlists["VLPL_LARGE"] =
                RemotePlaylistSnapshot(
                    browseId = "VLPL_LARGE",
                    title = "Large Archive",
                    description = null,
                    tracks = largeTracks,
                )

            val result = engine.syncPlaylist("VLPL_LARGE")
            assertEquals(1_250, result.addedCount)
            assertEquals(1_250, result.totalRemoteCount)
            assertEquals(1_250, repository.getPlaylistTracks(result.playlistId).size)
        }

    @Test
    fun listeningEventsDeduplicateAndEnqueueScrobbleOutbox() =
        withTestSession { session ->
            val playedAt = "2026-12-10T11:30:00Z"
            session.writeImmediate {
                insertListeningEvent(
                    id = "evt-1",
                    video_id = null,
                    track_title = "Resonance",
                    artist_name = "HOME",
                    album_title = "Odyssey",
                    duration_sec = 212L,
                    duration_listened_sec = 212L,
                    mbid = null,
                    source = "LASTFM_IMPORT",
                    played_at = playedAt,
                    created_at = playedAt,
                )
                // Duplicate import event should be ignored by unique index
                insertListeningEvent(
                    id = "evt-2",
                    video_id = null,
                    track_title = "Resonance",
                    artist_name = "HOME",
                    album_title = "Odyssey",
                    duration_sec = 212L,
                    duration_listened_sec = 212L,
                    mbid = null,
                    source = "LASTFM_IMPORT",
                    played_at = playedAt,
                    created_at = playedAt,
                )
                enqueueScrobble(
                    id = "out-1",
                    listening_event_id = "evt-1",
                    status = "PENDING",
                    attempts = 0L,
                    last_error = null,
                    next_retry_at = null,
                    sent_at = null,
                    created_at = playedAt,
                    updated_at = playedAt,
                )
            }

            val events =
                session.database.vaultDatabaseQueries
                    .selectRecentListeningEvents(10L, 0L)
                    .executeAsList()
            assertEquals(1, events.size)

            val pending =
                session.database.vaultDatabaseQueries
                    .selectPendingScrobbles("2026-12-10T12:00:00Z", 50L)
                    .executeAsList()
            assertEquals(1, pending.size)
            assertEquals("HOME", pending.first().artist_name)
        }
}
