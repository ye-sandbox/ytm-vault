package dev.yesandbox.ytmvault.diagnostics

/**
 * Pure-Kotlin retention and ring-buffer policy shared across all file-backed diagnostic loggers.
 */
object DiagnosticRingBuffer {
    const val DEFAULT_MAX_ENTRIES = 100
    const val DEFAULT_MAX_BYTES = 256 * 1024
    const val DEFAULT_TTL_MILLIS = 7L * 24L * 60L * 60L * 1000L

    fun filterRetainedLines(
        rawLines: List<String>,
        nowMs: Long,
        ttlMillis: Long = DEFAULT_TTL_MILLIS,
    ): List<String> {
        val cutoffMs = nowMs - ttlMillis
        return rawLines
            .asSequence()
            .map { it.trim() }
            .filter { it.startsWith('{') && it.endsWith('}') }
            .filter { line ->
                val ts = DiagnosticSanitizer.parseTimestampMillis(line)
                ts == null || ts >= cutoffMs
            }.toList()
    }

    fun enforceBounds(
        lines: List<String>,
        maxEntries: Int = DEFAULT_MAX_ENTRIES,
        maxBytes: Int = DEFAULT_MAX_BYTES,
    ): List<String> {
        val trimmedByCount =
            if (lines.size > maxEntries) {
                lines.takeLast(maxEntries)
            } else {
                lines
            }
        if (trimmedByCount.isEmpty()) return emptyList()

        val result = ArrayDeque<String>()
        var totalBytes = 0
        for (line in trimmedByCount.asReversed()) {
            val lineBytes = line.encodeToByteArray().size + 1
            val fits = result.isEmpty() || totalBytes + lineBytes <= maxBytes
            if (!fits) break
            result.addFirst(line)
            totalBytes += lineBytes
        }
        return result.toList()
    }
}
