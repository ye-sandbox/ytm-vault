package dev.yesandbox.ytmvault.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiagnosticsReportTest {
    @Test
    fun `buildDiagnosticsClipboardPayload formats environment header and recent jsonl lines`() {
        val env =
            DiagnosticEnvironment(
                target = "android",
                versionName = "0.1.0-pre-mvp",
                osInfo = "Android 15 (SDK 35)",
                arch = "arm64-v8a",
            )
        val payload =
            buildDiagnosticsClipboardPayload(
                environment = env,
                recentJsonlLines = listOf("""{"ts":"2026-12-12T10:00:00Z","message":"boom"}"""),
            )

        assertTrue(payload.contains("ytm-vault diagnostics"))
        assertTrue(payload.contains("target: android"))
        assertTrue(payload.contains("version: 0.1.0-pre-mvp"))
        assertTrue(payload.contains("errors (jsonl, local):"))
        assertTrue(payload.contains("\"message\":\"boom\""))
    }

    @Test
    fun `diagnosticsExportFilename uses date suffix`() {
        assertEquals(
            "ytm-vault-diagnostics-2026-12-12.jsonl",
            diagnosticsExportFilename("2026-12-12"),
        )
    }
}
