package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VaultRepositoryLyricsTest {
    @Test
    fun upsertsReadsUpdatesAndDeletesTrackLyrics() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-lyrics-repo-test").toFile()
            try {
                val session =
                    openVaultDatabaseSession(
                        VaultDatabaseDriverFactory(databaseDir = tempDir),
                        dbName = "lyrics-test.db",
                    )
                val repo = SqlDelightVaultRepository(session, vaultJson)

                assertNull(repo.getTrackLyrics("vid-1"))

                val initial =
                    TrackLyrics(
                        videoId = "vid-1",
                        syncedLrc = "[00:10.00]Hello",
                        plainLyrics = "Hello",
                        source = "LRCLIB",
                        language = "en",
                        isSynced = true,
                        fetchedAt = "2026-12-13T12:00:00Z",
                    )
                repo.upsertTrackLyrics(initial)

                val loaded = repo.getTrackLyrics("vid-1")
                assertNotNull(loaded)
                assertEquals("[00:10.00]Hello", loaded.syncedLrc)
                assertTrue(loaded.isSynced)
                assertEquals("LRCLIB", loaded.source)

                val updated =
                    initial.copy(
                        syncedLrc = "[00:10.00]Updated line",
                        fetchedAt = "2026-12-13T12:05:00Z",
                    )
                repo.upsertTrackLyrics(updated)
                assertEquals("[00:10.00]Updated line", repo.getTrackLyrics("vid-1")?.syncedLrc)

                repo.deleteTrackLyrics("vid-1")
                assertNull(repo.getTrackLyrics("vid-1"))
            } finally {
                tempDir.deleteRecursively()
            }
        }
}
