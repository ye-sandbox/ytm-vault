package dev.yesandbox.ytmvault.portability

import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track

/**
 * RFC 4180 CSV encoder and decoder for portable playlist track lists.
 */
object CsvCodec {
    private val headerColumns =
        listOf(
            "position",
            "video_id",
            "replacement_video_id",
            "title",
            "artists",
            "album",
            "duration_sec",
            "remote_status",
            "removed_from_remote_at",
            "file_sha256",
        )

    fun encode(
        tracks: List<Track>,
        removedAtByVideoId: Map<String, String?> = emptyMap(),
    ): String {
        val sb = StringBuilder()
        sb.appendLine(headerColumns.joinToString(","))
        tracks.forEachIndexed { index, track ->
            val fields =
                listOf(
                    index.toString(),
                    track.videoId,
                    track.replacementVideoId.orEmpty(),
                    track.title,
                    track.artists.joinToString("; "),
                    track.album.orEmpty(),
                    track.durationSec.toString(),
                    track.remoteStatus.name,
                    removedAtByVideoId[track.videoId].orEmpty(),
                    track.fileSha256.orEmpty(),
                )
            sb.appendLine(fields.joinToString(",") { escapeField(it) })
        }
        return sb.toString()
    }

    fun decode(
        content: String,
        playlistTitle: String = "Imported CSV Playlist",
        idGenerator: () -> String,
    ): ParsedImportPlaylist {
        val rows = parseRows(content)
        if (rows.isEmpty()) {
            return ParsedImportPlaylist(title = playlistTitle, tracks = emptyList())
        }

        val headerIndex =
            rows
                .first()
                .mapIndexed { index, name -> name.trim().lowercase() to index }
                .toMap()

        val tracks =
            rows.drop(1).mapIndexedNotNull { rowIndex, cols ->
                if (cols.all { it.isBlank() }) return@mapIndexedNotNull null
                val rawVideoId = col(cols, headerIndex, "video_id").orEmpty().trim()
                val title = col(cols, headerIndex, "title")?.trim().orEmpty()
                if (rawVideoId.isEmpty() && title.isEmpty()) return@mapIndexedNotNull null

                val artistsRaw = col(cols, headerIndex, "artists").orEmpty()
                val artists =
                    artistsRaw
                        .split(';')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                val status =
                    col(cols, headerIndex, "remote_status")
                        ?.trim()
                        ?.let { raw -> RemoteStatus.entries.firstOrNull { it.name == raw } }
                        ?: RemoteStatus.AVAILABLE

                ParsedImportTrack(
                    position = col(cols, headerIndex, "position")?.trim()?.toIntOrNull() ?: rowIndex,
                    videoId = rawVideoId.ifEmpty { idGenerator() },
                    replacementVideoId = col(cols, headerIndex, "replacement_video_id")?.trim()?.ifEmpty { null },
                    title = title.ifEmpty { rawVideoId },
                    artists = artists,
                    album = col(cols, headerIndex, "album")?.trim()?.ifEmpty { null },
                    durationSec = col(cols, headerIndex, "duration_sec")?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    remoteStatus = status,
                    removedFromRemoteAt = col(cols, headerIndex, "removed_from_remote_at")?.trim()?.ifEmpty { null },
                    fileSha256 = col(cols, headerIndex, "file_sha256")?.trim()?.ifEmpty { null },
                )
            }

        return ParsedImportPlaylist(
            title = playlistTitle,
            tracks = tracks.sortedBy { it.position },
        )
    }

    private fun col(
        row: List<String>,
        headerIndex: Map<String, Int>,
        name: String,
    ): String? = headerIndex[name]?.let { idx -> row.getOrNull(idx) }

    private fun escapeField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun parseRows(content: String): List<List<String>> {
        val parser = Rfc4180Parser(content)
        return parser.parseAll()
    }

    private class Rfc4180Parser(
        private val content: String,
    ) {
        private val rows = mutableListOf<List<String>>()
        private var currentRow = mutableListOf<String>()
        private val field = StringBuilder()
        private var inQuotes = false
        private var index = 0

        fun parseAll(): List<List<String>> {
            while (index < content.length) {
                if (inQuotes) {
                    consumeQuotedChar()
                } else {
                    consumeUnquotedChar()
                }
            }
            if (field.isNotEmpty() || currentRow.isNotEmpty()) {
                commitField()
                rows.add(currentRow)
            }
            return rows
        }

        private fun consumeQuotedChar() {
            val ch = content[index]
            if (ch == '"' && index + 1 < content.length && content[index + 1] == '"') {
                field.append('"')
                index += 2
                return
            }
            if (ch == '"') {
                inQuotes = false
            } else {
                field.append(ch)
            }
            index++
        }

        private fun consumeUnquotedChar() {
            val ch = content[index]
            when (ch) {
                '"' -> inQuotes = true
                ',' -> commitField()
                '\r' -> {
                    if (index + 1 < content.length && content[index + 1] == '\n') index++
                    commitRow()
                }
                '\n' -> commitRow()
                else -> field.append(ch)
            }
            index++
        }

        private fun commitField() {
            currentRow.add(field.toString())
            field.clear()
        }

        private fun commitRow() {
            commitField()
            rows.add(currentRow)
            currentRow = mutableListOf()
        }
    }
}
