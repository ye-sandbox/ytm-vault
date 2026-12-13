package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSession
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.scrobbler.PlatformListenBrainzSessionStore
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListenBrainzSessionVaultTest {
    @Test
    fun persistsEncryptedListenBrainzTokenAndClearsCleanly() =
        runTest {
            val tempDir = Files.createTempDirectory("ytm-vault-lb-test").toFile()
            try {
                val store = PlatformListenBrainzSessionStore(vaultDir = tempDir, enableOsKeyring = false)
                val vault = ListenBrainzSessionVault(store)

                assertFalse(vault.isConnected())
                assertNull(vault.loadSession())

                val session =
                    ListenBrainzSession(
                        userToken = "lb-token-12345",
                        updatedAtIso = "2026-12-13T12:00:00Z",
                    )
                vault.saveSession(session)

                assertTrue(vault.isConnected())
                assertEquals(session, vault.loadSession())

                // Fresh vault instance reads back from disk
                val reloadedVault =
                    ListenBrainzSessionVault(
                        PlatformListenBrainzSessionStore(vaultDir = tempDir, enableOsKeyring = false),
                    )
                assertEquals(session, reloadedVault.loadSession())

                reloadedVault.clearSession()
                assertFalse(reloadedVault.isConnected())
                assertNull(reloadedVault.loadSession())
            } finally {
                tempDir.deleteRecursively()
            }
        }
}
