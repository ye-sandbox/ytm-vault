package dev.yesandbox.ytmvault.diagnostics

import java.io.File
import java.nio.charset.StandardCharsets
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Persists sanitized diagnostic error records as bounded JSONL in `~/.ytm-vault/diagnostics/errors.jsonl`.
 */
@Suppress("LongParameterList")
class FileDiagnosticLogger internal constructor(
    private val logFile: File,
    private val environmentProvider: () -> DiagnosticEnvironment,
    private val nowProvider: () -> Instant = { Clock.System.now() },
    private val maxEntries: Int = DiagnosticRingBuffer.DEFAULT_MAX_ENTRIES,
    private val maxBytes: Int = DiagnosticRingBuffer.DEFAULT_MAX_BYTES,
    private val ttlMillis: Long = DiagnosticRingBuffer.DEFAULT_TTL_MILLIS,
) : DiagnosticLogger {
    constructor(
        rootDir: File = File(System.getProperty("user.home"), ".ytm-vault"),
    ) : this(
        logFile = File(File(rootDir, LOG_DIR_NAME), LOG_FILE_NAME),
        environmentProvider = ::currentEnvironment,
    )

    private val lock = Any()

    override fun recordError(event: DiagnosticEventInput) {
        val now = nowProvider()
        val entry = DiagnosticSanitizer.toEntry(event, environmentProvider(), now)
        val encodedLine = DiagnosticSanitizer.encodeJsonLine(entry)
        synchronized(lock) {
            runCatching {
                val retained = readRetainedLinesLocked(now.toEpochMilliseconds()).toMutableList()
                retained += encodedLine
                val bounded = DiagnosticRingBuffer.enforceBounds(retained, maxEntries, maxBytes)
                writeLinesAtomicallyLocked(bounded)
            }
        }
    }

    override fun readRecentLines(limit: Int): List<String> {
        if (limit <= 0) return emptyList()
        val nowMs = nowProvider().toEpochMilliseconds()
        synchronized(lock) {
            val retained = readRetainedLinesLocked(nowMs)
            return if (retained.size <= limit) retained else retained.takeLast(limit)
        }
    }

    override fun readAllRawJsonl(): String {
        val nowMs = nowProvider().toEpochMilliseconds()
        synchronized(lock) {
            val retained = readRetainedLinesLocked(nowMs)
            return if (retained.isEmpty()) "" else retained.joinToString("\n", postfix = "\n")
        }
    }

    override fun entryCount(): Int {
        val nowMs = nowProvider().toEpochMilliseconds()
        synchronized(lock) {
            return readRetainedLinesLocked(nowMs).size
        }
    }

    override fun exportJsonl(fileName: String): Result<String> =
        runCatching {
            val content = readAllRawJsonl()
            val dir = (logFile.parentFile ?: File(".")).apply { mkdirs() }
            val safeName = fileName.replace('/', '_').replace('\\', '_').ifBlank { LOG_FILE_NAME }
            val target = File(dir, safeName)
            target.writeText(content, StandardCharsets.UTF_8)
            target.absolutePath
        }

    override fun clear() {
        synchronized(lock) {
            runCatching {
                if (logFile.exists()) {
                    logFile.delete()
                }
            }
        }
    }

    private fun readRetainedLinesLocked(nowMs: Long): List<String> {
        if (!logFile.exists()) return emptyList()
        val rawLines =
            runCatching { logFile.readLines(StandardCharsets.UTF_8) }
                .getOrDefault(emptyList())
        return DiagnosticRingBuffer.filterRetainedLines(rawLines, nowMs, ttlMillis)
    }

    private fun writeLinesAtomicallyLocked(lines: List<String>) {
        val parent = logFile.parentFile ?: return
        if (!parent.exists()) {
            parent.mkdirs()
        }
        val tmpFile = File(parent, "$LOG_FILE_NAME.tmp")
        val content = if (lines.isEmpty()) "" else lines.joinToString("\n", postfix = "\n")
        tmpFile.writeText(content, StandardCharsets.UTF_8)
        if (!tmpFile.renameTo(logFile)) {
            logFile.writeText(content, StandardCharsets.UTF_8)
            tmpFile.delete()
        }
    }

    companion object {
        const val LOG_DIR_NAME = "diagnostics"
        const val LOG_FILE_NAME = "errors.jsonl"

        fun currentEnvironment(): DiagnosticEnvironment {
            val osName = System.getProperty("os.name").orEmpty()
            val osVersion = System.getProperty("os.version").orEmpty()
            val javaVersion = System.getProperty("java.version").orEmpty()
            val arch = System.getProperty("os.arch").orEmpty()
            return DiagnosticEnvironment(
                target = "desktop",
                versionName = "0.1.0",
                osInfo = "$osName $osVersion (JVM $javaVersion)".trim(),
                arch = arch,
            )
        }
    }
}
