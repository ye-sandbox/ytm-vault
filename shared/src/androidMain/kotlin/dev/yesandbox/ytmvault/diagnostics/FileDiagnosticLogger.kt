package dev.yesandbox.ytmvault.diagnostics

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.nio.charset.StandardCharsets
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Persists sanitized diagnostic error records as bounded JSONL in [Context.getNoBackupFilesDir].
 */
@Suppress("LongParameterList")
class FileDiagnosticLogger internal constructor(
    private val logFile: File,
    private val environmentProvider: () -> DiagnosticEnvironment,
    private val exportDirProvider: () -> File = { logFile.parentFile ?: File(".") },
    private val nowProvider: () -> Instant = { Clock.System.now() },
    private val debugLogSink: ((String, String) -> Unit)? = { tag, line -> Log.e(tag, line) },
    private val maxEntries: Int = DiagnosticRingBuffer.DEFAULT_MAX_ENTRIES,
    private val maxBytes: Int = DiagnosticRingBuffer.DEFAULT_MAX_BYTES,
    private val ttlMillis: Long = DiagnosticRingBuffer.DEFAULT_TTL_MILLIS,
) : DiagnosticLogger {
    constructor(context: Context) : this(
        logFile = File(File(context.noBackupFilesDir, LOG_DIR_NAME), LOG_FILE_NAME),
        environmentProvider = { currentEnvironment(context) },
        exportDirProvider = {
            File(context.getExternalFilesDir(null) ?: context.filesDir, LOG_DIR_NAME)
        },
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
        debugLogSink?.let { sink ->
            runCatching { sink(LOGCAT_TAG, encodedLine) }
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
            val dir = exportDirProvider().apply { mkdirs() }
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
        const val LOGCAT_TAG = "YtmVaultDiag"

        fun currentEnvironment(context: Context): DiagnosticEnvironment {
            val versionName =
                runCatching {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull().orEmpty().ifBlank { "0.1.0-pre-mvp" }
            return DiagnosticEnvironment(
                target = "android",
                versionName = versionName,
                osInfo = "Android ${Build.VERSION.RELEASE.orEmpty()} (SDK ${Build.VERSION.SDK_INT})",
                arch = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            )
        }
    }
}
