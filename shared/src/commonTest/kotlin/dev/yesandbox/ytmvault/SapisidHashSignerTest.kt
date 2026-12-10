package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.auth.InMemoryAuthSessionStore
import dev.yesandbox.ytmvault.auth.SapisidHashSigner
import dev.yesandbox.ytmvault.auth.YouTubeAuthSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SapisidHashSignerTest {
    @Test
    fun `sha1Hex matches FIPS 180-4 reference vectors`() {
        assertEquals(
            expected = "da39a3ee5e6b4b0d3255bfef95601890afd80709",
            actual = SapisidHashSigner.sha1Hex(ByteArray(0)),
        )
        assertEquals(
            expected = "a9993e364706816aba3e25717850c26c9cd0d89d",
            actual = SapisidHashSigner.sha1Hex("abc".encodeToByteArray()),
        )
    }

    @Test
    fun `sign computes deterministic SAPISIDHASH token`() {
        val header =
            SapisidHashSigner.sign(
                sapisid = "test-sapisid-value",
                origin = "https://music.youtube.com",
                epochSeconds = 1_700_000_000L,
            )

        val expectedDigest =
            SapisidHashSigner.sha1Hex(
                "1700000000 test-sapisid-value https://music.youtube.com".encodeToByteArray(),
            )
        assertEquals("SAPISIDHASH 1700000000_$expectedDigest", header)
    }

    @Test
    fun `vault parses cookies persists session and builds brand account headers`() =
        runTest {
            val store = InMemoryAuthSessionStore()
            val vault =
                AuthSessionVault(
                    store = store,
                    epochSecondsProvider = { 1_700_000_123L },
                    isoNowProvider = { "2026-12-10T12:00:00Z" },
                )

            assertFalse(vault.isAuthenticated())
            assertTrue(vault.buildAuthHeaders().isEmpty())

            val saved =
                vault.saveFromCookieHeader(
                    cookieHeader =
                        "HSID=h1; SSID=s1; APISID=a1; SID=sid1; " +
                            "SAPISID=sap1; __Secure-3PAPISID=sap3p1",
                    authUser = "2",
                    pageId = "10987654321",
                )
            assertNotNull(saved)
            assertTrue(vault.isAuthenticated())

            val headers = vault.buildAuthHeaders()
            assertEquals("2", headers["X-Goog-AuthUser"])
            assertEquals("10987654321", headers["X-Goog-PageId"])
            assertEquals("https://music.youtube.com", headers["X-Origin"])
            assertTrue(headers["Cookie"].orEmpty().contains("SAPISID=sap1"))
            assertTrue(headers["Cookie"].orEmpty().contains("__Secure-3PAPISID=sap3p1"))

            val auth = headers["Authorization"].orEmpty()
            assertTrue(auth.startsWith("SAPISIDHASH 1700000123_"))
            assertTrue(auth.contains(" SAPISID3PHASH 1700000123_"))

            vault.clearSession()
            assertFalse(vault.isAuthenticated())
            assertNull(vault.currentSession())
        }

    @Test
    fun `parseFromCookieHeader rejects cookie strings without SAPISID`() {
        val parsed = YouTubeAuthSession.parseFromCookieHeader("HSID=h1; SID=s1")
        assertNull(parsed)
    }
}
