package dev.yesandbox.ytmvault.lyrics

import kotlinx.collections.immutable.ImmutableList

/**
 * Single parsed lyric line. [timestampMs] is `null` for unsynced plain-text lyrics.
 */
data class LyricLine(
    val timestampMs: Long?,
    val text: String,
)

/**
 * Result of parsing `.lrc` or plain-text lyrics into displayable lines.
 */
data class ParsedLyrics(
    val lines: ImmutableList<LyricLine>,
    val isSynced: Boolean,
)

/**
 * Track metadata used to query an external lyrics provider.
 */
data class LyricsLookupQuery(
    val trackTitle: String,
    val artistName: String,
    val albumName: String? = null,
    val durationSec: Int? = null,
)

/**
 * Lyrics payload returned by a [LyricsProvider].
 */
data class LyricsProviderResult(
    val syncedLrc: String?,
    val plainLyrics: String?,
    val source: String = "LRCLIB",
    val language: String? = null,
)

/**
 * External lyrics source abstraction (e.g., LRCLIB).
 */
interface LyricsProvider {
    suspend fun fetchLyrics(query: LyricsLookupQuery): LyricsProviderResult?
}
