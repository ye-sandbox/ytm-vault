package dev.yesandbox.ytmvault.lyrics

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_SECOND = 1_000L
private const val CENTIS_TO_MILLIS = 10L
private const val TWO_DIGIT_FRACTION = 2
private const val THREE_DIGIT_FRACTION = 3

/**
 * Pure-Kotlin parser for `.lrc` synchronized lyrics with graceful plain-text fallback.
 */
object LrcParser {
    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]+:.*]$""")

    /**
     * Parses [syncedLrc] if present and valid; otherwise falls back to [plainLyrics].
     */
    fun parse(
        syncedLrc: String?,
        plainLyrics: String? = null,
    ): ParsedLyrics {
        val syncedLines = if (!syncedLrc.isNullOrBlank()) parseSyncedLines(syncedLrc) else emptyList()
        return if (syncedLines.isNotEmpty()) {
            ParsedLyrics(lines = syncedLines.toImmutableList(), isSynced = true)
        } else {
            parsePlainFallback(plainLyrics?.takeIf { it.isNotBlank() } ?: syncedLrc)
        }
    }

    private fun parsePlainFallback(source: String?): ParsedLyrics {
        val lines =
            if (source.isNullOrBlank()) {
                persistentListOf()
            } else {
                source
                    .lineSequence()
                    .map { raw -> raw.replace(timestampRegex, "").trim() }
                    .filter { it.isNotEmpty() && !metadataTagRegex.matches(it) }
                    .map { text -> LyricLine(timestampMs = null, text = text) }
                    .toImmutableList()
            }
        return ParsedLyrics(lines = lines, isSynced = false)
    }

    /**
     * Returns the index of the active lyric line for [positionMs], or `-1` if none is active.
     */
    fun findActiveLineIndex(
        lines: List<LyricLine>,
        positionMs: Long,
    ): Int {
        var active = -1
        if (lines.isNotEmpty() && positionMs >= 0L) {
            var low = 0
            var high = lines.lastIndex
            while (low <= high) {
                val mid = (low + high) ushr 1
                val ts = lines[mid].timestampMs
                if (ts == null) {
                    active = -1
                    break
                }
                if (ts <= positionMs) {
                    active = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
        }
        return active
    }

    private fun parseSyncedLines(rawLrc: String): List<LyricLine> {
        val parsed = mutableListOf<LyricLine>()
        rawLrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || metadataTagRegex.matches(trimmed)) {
                return@forEach
            }
            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) {
                return@forEach
            }
            val text = trimmed.replace(timestampRegex, "").trim()
            if (text.isEmpty()) {
                return@forEach
            }
            matches.forEach { match ->
                val timestampMs = parseTimestampMs(match) ?: return@forEach
                parsed += LyricLine(timestampMs = timestampMs, text = text)
            }
        }
        return parsed.sortedBy { it.timestampMs }
    }

    private fun parseTimestampMs(match: MatchResult): Long? {
        val minutes = match.groupValues[1].toLongOrNull()
        val seconds = match.groupValues[2].toLongOrNull()
        val fractionMs = parseFractionMs(match.groupValues[3])
        val isValid = minutes != null && seconds != null && seconds < SECONDS_PER_MINUTE && fractionMs != null
        return if (isValid) {
            (minutes!! * SECONDS_PER_MINUTE + seconds!!) * MILLIS_PER_SECOND + fractionMs!!
        } else {
            null
        }
    }

    private fun parseFractionMs(fractionRaw: String): Long? =
        when (fractionRaw.length) {
            0 -> 0L
            1 -> fractionRaw.toLongOrNull()?.let { it * MILLIS_PER_SECOND / 10L }
            TWO_DIGIT_FRACTION -> fractionRaw.toLongOrNull()?.let { it * CENTIS_TO_MILLIS }
            THREE_DIGIT_FRACTION -> fractionRaw.toLongOrNull()
            else -> null
        }
}
