package dev.yesandbox.ytmvault.analytics

/**
 * Optional YouTube metadata noise normalizer for cleaner offline Last.fm-style analytics.
 */
object TrackMetadataNormalizer {
    private val topicSuffixRegex = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val vevoSuffixRegex = Regex("""VEVO$""")
    private val titleNoiseRegex =
        Regex(
            """\s*[\(\[]\s*(?:official\s+(?:music\s+)?""" +
                """(?:video|audio|lyric\s*video|visualizer)|lyrics?|audio|hd|4k|hq)\s*[\)\]]""",
            RegexOption.IGNORE_CASE,
        )
    private val multiSpaceRegex = Regex("""\s{2,}""")

    /**
     * Strips common YouTube channel suffixes such as `" - Topic"` and trailing `"VEVO"`.
     */
    fun normalizeArtist(artistName: String): String {
        val cleaned =
            artistName
                .trim()
                .replace(topicSuffixRegex, "")
                .replace(vevoSuffixRegex, "")
                .replace(multiSpaceRegex, " ")
                .trim()
        return cleaned.ifEmpty { artistName.trim() }
    }

    /**
     * Strips common YouTube video tags such as `"(Official Video)"`, `"[Official Audio]"`, and `"(Lyrics)"`.
     */
    fun normalizeTitle(trackTitle: String): String {
        val cleaned =
            trackTitle
                .trim()
                .replace(titleNoiseRegex, "")
                .replace(multiSpaceRegex, " ")
                .trim()
        return cleaned.ifEmpty { trackTitle.trim() }
    }
}
