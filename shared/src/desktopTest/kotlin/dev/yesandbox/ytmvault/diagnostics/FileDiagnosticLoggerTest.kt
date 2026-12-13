package dev.yesandbox.ytmvault.diagnostics

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FileDiagnosticLoggerTest {
    private val env =
        DiagnosticEnvironment(
            target = "desktop",
            versionName = "0.1.0",
            osInfo = "Linux",
            arch = "amd64",
        )

    @Test
    fun recordsEnforcesMaxEntriesAndTtlExportsJsonlAndClears() {
        val tempDir = createTempDirectory("ytm-vault-diag-test").toFile()
        try {
            var now = Instant.parse("2026-12-12T10:00:00Z")
            val logFile = File(tempDir, "diagnostics/errors.jsonl")
            val logger =
                FileDiagnosticLogger(
                    logFile = logFile,
                    environmentProvider = { env },
                    nowProvider = { now },
                    maxEntries = 3,
                    maxBytes = 32 * 1024,
                    ttlMillis = 7L * 24L * 60L * 60L * 1000L,
                )

            repeat(5) { idx ->
                logger.recordError(
                    DiagnosticEventInput(
                        stage = DiagnosticStage.SYNC,
                        message = "err-$idx",
                    ),
                )
            }
            assertEquals(3, logger.entryCount())
            val recent = logger.readRecentLines()
            assertTrue(recent[0].contains("err-2"))
            assertTrue(recent[2].contains("err-4"))

            val exportResult = logger.exportJsonl("ytm-vault-diagnostics-test.jsonl")
            assertTrue(exportResult.isSuccess)
            val exportedFile = File(exportResult.getOrThrow())
            assertTrue(exportedFile.exists())
            assertTrue(exportedFile.readText().contains("err-4"))

            now += 8.days
            assertEquals(0, logger.entryCount())

            logger.recordError(DiagnosticEventInput(stage = DiagnosticStage.PLAYER, message = "fresh"))
            assertEquals(1, logger.entryCount())
            logger.clear()
            assertEquals(0, logger.entryCount())
            assertFalse(logFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
