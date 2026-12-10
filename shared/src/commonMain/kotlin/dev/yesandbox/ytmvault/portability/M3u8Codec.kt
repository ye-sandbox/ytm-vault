package dev.yesandbox.ytmvault.portability

import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track

/**
 * Intermediate parsed track metadata produced by text-based importers (`.m3u8`, `.csv`).
 */
data class ParsedImportTrack(
    val position: Int,
    val videoId: String,
    val replacementVideoId: String? = null,
    val title: String,
    val artists: List<String>,
    val album: String? = null,
    val durationSec: Int = 0,
    val remoteStatus: RemoteStatus = RemoteStatus.AVAILABLE,
    val removedFromRemoteAt: String? = null,
    val fileSha256: String? = null,
    val sourceUriOrPath: String? = null,
)

/**
 * Intermediate parsed playlist metadata produced by `.m3u8` and `.csv` decoders.
 */
data class ParsedImportPlaylist(
    val title: String,
    val tracks: List<ParsedImportTrack>,
)

/**
 * Encodes and decodes extended `.m3u8` playlists compatible with VLC, Poweramp, and Foobar2000.
 */
object M3u8Codec {
    private val youtubeWatchRegex = Regex("""[?&]v=([A-Za-z0-9_-]{6,})""")
    private val youtubeShortRegex = Regex("""youtu\.be/([A-Za-z0-9_-]{6,})""")

    fun encode(
        playlist: Playlist,
        tracks: List<Track>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#PLAYLIST:${playlist.title}")
        tracks.forEach { track ->
            val artistLabel = track.artists.joinToString(", ")
            val display =
                if (artistLabel.isNotBlank()) {
                    "$artistLabel - ${track.title}"
                } else {
                    track.title
                }
            sb.appendLine("#EXTINF:${track.durationSec},$display")
            val target = track.localAudioPath ?: "https://music.youtube.com/watch?v=${track.videoId}"
            sb.appendLine(target)
        }
        return sb.toString()
    }

    fun decode(
        content: String,
        fallbackTitle: String = "Imported M3U8 Playlist",
        idGenerator: () -> String,
    ): ParsedImportPlaylist {
        var playlistTitle = fallbackTitle
        var pendingDuration = 0
        var pendingDisplayTitle: String? = null
        val tracks = mutableListOf<ParsedImportTrack>()

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line == "#EXTM3U") return@forEach

            when {
                line.startsWith("#PLAYLIST:") -> {
                    val parsed = line.removePrefix("#PLAYLIST:").trim()
                    if (parsed.isNotEmpty()) playlistTitle = parsed
                }
                line.startsWith("#EXTINF:") -> {
                    val body = line.removePrefix("#EXTINF:")
                    val commaIdx = body.indexOf(',')
                    if (commaIdx >= 0) {
                        pendingDuration = body
                            .substring(0, commaIdx)
                            .trim()
                            .toIntOrNull()
                            ?.coerceAtLeast(0) ?: 0
                        pendingDisplayTitle = body.substring(commaIdx + 1).trim()
                    } else {
                        pendingDuration = body.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val (artists, title) = splitDisplayTitle(pendingDisplayTitle, line)
                    val videoId = extractVideoId(line) ?: idGenerator()
                    tracks +=
                        ParsedImportTrack(
                            position = tracks.size,
                            videoId = videoId,
                            title = title,
                            artists = artists,
                            durationSec = pendingDuration,
                            sourceUriOrPath = line,
                        )
                    pendingDuration = 0
                    pendingDisplayTitle = null
                }
            }
        }

        return ParsedImportPlaylist(title = playlistTitle, tracks = tracks)
    }

    internal fun extractVideoId(uriOrPath: String): String? =
        youtubeWatchRegex.find(uriOrPath)?.groupValues?.getOrNull(1)
            ?: youtubeShortRegex.find(uriOrPath)?.groupValues?.getOrNull(1)

    private fun splitDisplayTitle(
        displayTitle: String?,
        fallbackPath: String,
    ): Pair<List<String>, String> {
        val raw = displayTitle?.takeIf { it.isNotBlank() } ?: fileNameStem(fallbackPath)
        val sepIndex = raw.indexOf(" - ")
        return if (sepIndex > 0) {
            val artistPart = raw.substring(0, sepIndex).trim()
            val titlePart = raw.substring(sepIndex + 3).trim()
            val artists = artistPart.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            artists to titlePart.ifEmpty { raw }
        } else {
            emptyList<String>() to raw
        }
    }

    private fun fileNameStem(path: String): String {
        val fileName = path.substringAfterLast('/').substringAfterLast('\\')
        return fileName.substringBeforeLast('.').ifBlank { path }
    }
}
