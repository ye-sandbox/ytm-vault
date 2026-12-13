package dev.yesandbox.ytmvault.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class DiagnosticSanitizerTest {
    @Test
    fun `sanitizeSourceUrl redacts stream CDN hosts and sensitive query parameters`() {
        assertEquals(
            "<redacted-stream-url>",
            DiagnosticSanitizer.sanitizeSourceUrl("https://rr1---sn-abc.googlevideo.com/videoplayback?sig=secret"),
        )
        assertEquals(
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ&po_token=REDACTED&list=PL123",
            DiagnosticSanitizer.sanitizeSourceUrl(
                "https://music.youtube.com/watch?v=dQw4w9WgXcQ&po_token=abc123&list=PL123",
            ),
        )
        assertNull(DiagnosticSanitizer.sanitizeSourceUrl("file:///tmp/secret.txt"))
    }

    @Test
    fun `sanitizeMessage strips headers, bearer tokens, sapisidhash, and stream urls`() {
        val raw =
            """
            Cookie: SAPISID=secret123
            Authorization: Bearer top-secret-token
            Failed with SAPISIDHASH 12345_abcdef on https://r2---sn.googlevideo.com/videoplayback?pot=xyz
            """.trimIndent()

        val sanitized = DiagnosticSanitizer.sanitizeMessage(raw, IllegalStateException("root cause"))
        assertFalse(sanitized.contains("secret123"))
        assertFalse(sanitized.contains("top-secret-token"))
        assertFalse(sanitized.contains("12345_abcdef"))
        assertFalse(sanitized.contains("googlevideo.com"))
        assertTrue(sanitized.contains("[redacted-header]"))
        assertTrue(sanitized.contains("SAPISIDHASH REDACTED"))
        assertTrue(sanitized.contains("<redacted-stream-url>"))
        assertTrue(sanitized.contains("IllegalStateException: root cause"))
    }

    @Test
    fun `sanitizeMeta redacts sensitive keys and encodeJsonLine produces valid JSONL`() {
        val env =
            DiagnosticEnvironment(
                target = "desktop",
                versionName = "0.1.0",
                osInfo = "Linux 6.12",
                arch = "amd64",
            )
        val entry =
            DiagnosticSanitizer.toEntry(
                input =
                    DiagnosticEventInput(
                        stage = DiagnosticStage.DOWNLOAD,
                        sourceUrl = "https://music.youtube.com/watch?v=abc12345678",
                        errorType = "HttpDownloadException",
                        message = "HTTP 403",
                        meta =
                            mapOf(
                                "videoId" to "abc12345678",
                                "authHeader" to "SAPISIDHASH xyz",
                            ),
                    ),
                environment = env,
                timestamp = Instant.parse("2026-12-12T10:00:00Z"),
            )

        assertEquals("REDACTED", entry.meta["authHeader"])
        assertEquals("abc12345678", entry.meta["videoId"])

        val jsonl = DiagnosticSanitizer.encodeJsonLine(entry)
        assertTrue(jsonl.startsWith("{") && jsonl.endsWith("}"))
        assertTrue(jsonl.contains("\"stage\":\"download\""))
        assertTrue(jsonl.contains("\"target\":\"desktop\""))
        assertTrue(jsonl.contains("\"authHeader\":\"REDACTED\""))
        assertEquals(
            Instant.parse("2026-12-12T10:00:00Z").toEpochMilliseconds(),
            DiagnosticSanitizer.parseTimestampMillis(jsonl),
        )
    }
}
