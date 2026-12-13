package dev.yesandbox.ytmvault.diagnostics

/**
 * Lifecycle stage where a local diagnostic error originated.
 */
enum class DiagnosticStage(
    val wireName: String,
) {
    SYNC("sync"),
    DOWNLOAD("download"),
    EXTRACTOR("extractor"),
    PLAYER("player"),
    PORTABILITY("portability"),
    PEERSYNC("peersync"),
    SCROBBLER("scrobbler"),
    AUTOHEAL("autoheal"),
    CRASH("crash"),
}

/**
 * Input payload supplied by callers before sanitization and runtime-fact enrichment.
 */
data class DiagnosticEventInput(
    val stage: DiagnosticStage,
    val sourceUrl: String? = null,
    val errorType: String? = null,
    val message: String? = null,
    val cause: Throwable? = null,
    val meta: Map<String, String> = emptyMap(),
)

/**
 * Coarse runtime environment metadata attached to every diagnostic JSONL entry.
 */
data class DiagnosticEnvironment(
    val target: String,
    val versionName: String,
    val osInfo: String,
    val arch: String,
)

/**
 * Single sanitized JSONL error record persisted locally on device.
 */
data class DiagnosticLogEntry(
    val ts: String,
    val level: String = "error",
    val stage: DiagnosticStage,
    val target: String,
    val versionName: String,
    val osInfo: String,
    val arch: String,
    val sourceUrl: String? = null,
    val errorType: String? = null,
    val message: String,
    val meta: Map<String, String> = emptyMap(),
)

/**
 * Local bounded ring-buffer logger for diagnostic error events.
 */
interface DiagnosticLogger {
    fun recordError(event: DiagnosticEventInput)

    fun readRecentLines(limit: Int = DEFAULT_RECENT_LIMIT): List<String>

    fun readAllRawJsonl(): String

    fun entryCount(): Int

    fun exportJsonl(fileName: String): Result<String>

    fun clear()

    companion object {
        const val DEFAULT_RECENT_LIMIT = 20
    }
}

/**
 * No-op fallback used in unit tests that do not exercise diagnostic persistence.
 */
object NoOpDiagnosticLogger : DiagnosticLogger {
    override fun recordError(event: DiagnosticEventInput) = Unit

    override fun readRecentLines(limit: Int): List<String> = emptyList()

    override fun readAllRawJsonl(): String = ""

    override fun entryCount(): Int = 0

    override fun exportJsonl(fileName: String): Result<String> = Result.success(fileName)

    override fun clear() = Unit
}
