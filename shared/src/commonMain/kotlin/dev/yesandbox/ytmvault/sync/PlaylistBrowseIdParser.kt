package dev.yesandbox.ytmvault.sync

/**
 * Normalizes user-entered YouTube / YouTube Music playlist URLs and raw IDs into InnerTube `browseId` values,
 * and extracts `videoId` values from track URLs or raw IDs.
 */
object PlaylistBrowseIdParser {
    private val NON_PREFIXED_PLAYLIST_PREFIXES = listOf("VL")
    private val PLAYLIST_ID_PATTERN = Regex("^[A-Za-z0-9_-]{2,}$")

    /**
     * Parses [input] into an InnerTube playlist `browseId` (prefixed with `VL` when needed),
     * or returns `null` if [input] is blank or has no valid playlist identifier.
     */
    fun parsePlaylistBrowseId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val extracted = extractQueryParam(trimmed, "list")
        val looksLikeUrlWithoutList =
            extracted == null &&
                ("://" in trimmed || '?' in trimmed || '/' in trimmed || trimmed.startsWith("www."))
        val cleaned = (extracted ?: trimmed).trim()
        return when {
            looksLikeUrlWithoutList || cleaned.isEmpty() -> null
            !PLAYLIST_ID_PATTERN.matches(cleaned) -> null
            NON_PREFIXED_PLAYLIST_PREFIXES.any { cleaned.startsWith(it) } -> cleaned
            else -> "VL$cleaned"
        }
    }

    /**
     * Parses [input] into a YouTube `videoId` from a watch/short/music URL or raw ID,
     * or returns `null` if [input] is blank.
     */
    fun parseVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return extractQueryParam(trimmed, "v")
            ?: extractPathSegmentAfter(trimmed, "youtu.be/")
            ?: extractPathSegmentAfter(trimmed, "/shorts/")
            ?: trimmed
    }

    private fun extractPathSegmentAfter(
        url: String,
        marker: String,
    ): String? {
        val markerIdx = url.indexOf(marker)
        if (markerIdx < 0) return null
        return url
            .substring(markerIdx + marker.length)
            .substringBefore('?')
            .substringBefore('&')
            .substringBefore('/')
            .takeIf { it.isNotBlank() }
    }

    private fun extractQueryParam(
        url: String,
        paramName: String,
    ): String? {
        val queryStart = url.indexOf('?')
        if (queryStart < 0) return null
        val query = url.substring(queryStart + 1).substringBefore('#')
        return query
            .split('&')
            .firstNotNullOfOrNull { pair ->
                val eqIdx = pair.indexOf('=')
                if (eqIdx > 0 && pair.substring(0, eqIdx) == paramName) {
                    pair.substring(eqIdx + 1).takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
    }
}
