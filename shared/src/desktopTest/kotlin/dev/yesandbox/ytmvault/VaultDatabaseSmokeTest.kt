package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabase
import dev.yesandbox.ytmvault.util.VaultIds
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class VaultDatabaseSmokeTest {
    @Test
    fun sqliteWalAndFts5SmokeTestPasses() {
        val tempDir = Files.createTempDirectory("ytmvault-db-test").toFile()
        try {
            val driverFactory = VaultDatabaseDriverFactory(databaseDir = tempDir)
            val db = openVaultDatabase(driverFactory, dbName = "smoke.db")

            val playlistId = VaultIds.newUuidV7(1_765_200_000_000L)
            val now = "2026-12-08T14:30:00Z"

            db.vaultDatabaseQueries.transaction {
                db.vaultDatabaseQueries.insertPlaylist(
                    id = playlistId,
                    yt_browse_id = "VLPL_SMOKE",
                    title = "Offline Vault Smoke",
                    description = "Immutable test playlist",
                    cover_local_path = null,
                    sync_mode = "AUTO_OFFLINE",
                    auto_heal_enabled = 1L,
                    last_synced_at = now,
                    created_at = now,
                    updated_at = now,
                )

                db.vaultDatabaseQueries.upsertTrack(
                    video_id = "vid001",
                    replacement_video_id = null,
                    title = "Midnight Synthwave",
                    artists_json = """["Analog Ghost"]""",
                    album = "Neon Horizons",
                    duration_sec = 215L,
                    thumbnail_url = null,
                    remote_status = "AVAILABLE",
                    local_audio_path = "/vault/audio/vid001.opus",
                    local_cover_path = null,
                    audio_codec = "opus",
                    bitrate_kbps = 160L,
                    file_sha256 = "deadbeef",
                    downloaded_at = now,
                    created_at = now,
                    updated_at = now,
                )
            }

            val playlists = db.vaultDatabaseQueries.selectAllPlaylists().executeAsList()
            assertEquals(1, playlists.size)
            assertEquals("Offline Vault Smoke", playlists.first().title)

            val ftsHits = db.vaultDatabaseQueries.searchTracksFts("Midnight*").executeAsList()
            assertEquals(1, ftsHits.size)
            assertEquals("vid001", ftsHits.first().video_id)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
