package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure JSON parser translating InnerTube payloads into domain models.
 */
internal object InnerTubeParser {
    fun parseSearchTracks(
        root: JsonObject,
        limit: Int,
    ): ImmutableList<RemoteTrack> {
        val items = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
        return items
            .mapNotNull(::parseResponsiveListItem)
            .distinctBy { it.videoId }
            .take(limit)
            .toImmutableList()
    }

    fun parsePlaylistSnapshot(
        root: JsonObject,
        requestedBrowseId: String,
    ): RemotePlaylistSnapshot {
        val headerObj =
            root["header"]?.objOrNull()?.let { header ->
                header["musicDetailHeaderRenderer"]?.objOrNull()
                    ?: header["musicResponsiveHeaderRenderer"]?.objOrNull()
            } ?: findFirstObject(root, "musicResponsiveHeaderRenderer")

        val title =
            extractRunsText(headerObj?.get("title"))
                ?.takeIf { it.isNotBlank() }
                ?: "YouTube Music Playlist"
        val description = extractRunsText(headerObj?.get("description"))

        val tracks =
            collectObjectsByKey(root, "musicResponsiveListItemRenderer")
                .mapNotNull(::parseResponsiveListItem)
                .distinctBy { it.videoId }
                .toImmutableList()

        return RemotePlaylistSnapshot(
            browseId = requestedBrowseId,
            title = title,
            description = description,
            tracks = tracks,
        )
    }

    fun parseAudioStream(
        root: JsonObject,
        videoId: String,
        requiresAuthSession: Boolean,
    ): AudioStream? {
        val playabilityStatus =
            root["playabilityStatus"]
                ?.objOrNull()
                ?.get("status")
                ?.primitiveContentOrNull()
        val adaptiveFormats =
            if (playabilityStatus == null || playabilityStatus == "OK") {
                root["streamingData"]
                    ?.objOrNull()
                    ?.get("adaptiveFormats")
                    ?.arrayOrNull()
            } else {
                null
            }

        val candidates =
            adaptiveFormats
                ?.mapNotNull { element ->
                    val obj = element.objOrNull()
                    val url = obj?.get("url")?.primitiveContentOrNull()?.takeIf { it.isNotBlank() }
                    val mimeType = obj?.get("mimeType")?.primitiveContentOrNull().orEmpty()
                    if (obj == null || url == null || !mimeType.startsWith("audio/")) {
                        null
                    } else {
                        val bitrateBps = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
                        val codec = extractCodec(mimeType)
                        val isOpus = codec.equals("opus", ignoreCase = true)
                        Triple(
                            AudioStream(
                                videoId = videoId,
                                streamUrl = url,
                                codec = codec,
                                bitrateKbps = (bitrateBps / 1000).coerceAtLeast(1),
                                requiresAuthSession = requiresAuthSession,
                            ),
                            isOpus,
                            bitrateBps,
                        )
                    }
                }.orEmpty()

        val comparator =
            compareByDescending<Triple<AudioStream, Boolean, Int>> { it.second }
                .thenByDescending { it.third }
        return candidates
            .sortedWith(comparator)
            .firstOrNull()
            ?.first
    }

    private fun parseResponsiveListItem(item: JsonObject): RemoteTrack? {
        val videoId = extractVideoId(item)
        val flexColumns = item["flexColumns"]?.arrayOrNull().orEmpty()
        val title =
            flexColumns
                .getOrNull(0)
                ?.let(::extractFlexColumnText)
                ?.takeIf { it.isNotBlank() }

        return if (videoId == null || title == null) {
            null
        } else {
            val secondaryRuns =
                flexColumns
                    .getOrNull(1)
                    ?.let(::extractFlexColumnRuns)
                    .orEmpty()
            RemoteTrack(
                videoId = videoId,
                title = title,
                artists = extractArtists(secondaryRuns).toImmutableList(),
                album = extractAlbum(secondaryRuns),
                durationSec =
                    extractDurationFromFixedColumns(item)
                        ?: extractDurationFromFlexColumns(flexColumns)
                        ?: extractDurationFromItemMetadata(item)
                        ?: 0,
                thumbnailUrl = extractMusicThumbnailUrl(item["thumbnail"]),
            )
        }
    }

    private fun extractVideoId(item: JsonObject): String? =
        item["playlistItemData"]?.objOrNull()?.get("videoId")?.primitiveContentOrNull()
            ?: item["overlay"]
                ?.objOrNull()
                ?.get("musicItemThumbnailOverlayRenderer")
                ?.objOrNull()
                ?.get("content")
                ?.objOrNull()
                ?.get("musicPlayButtonRenderer")
                ?.objOrNull()
                ?.get("playNavigationEndpoint")
                ?.objOrNull()
                ?.get("watchEndpoint")
                ?.objOrNull()
                ?.get("videoId")
                ?.primitiveContentOrNull()

    private fun extractArtists(runs: List<JsonObject>): List<String> {
        val linkedArtists =
            runs.mapNotNull { run ->
                val text = run["text"]?.primitiveContentOrNull()?.trim() ?: return@mapNotNull null
                val pageType =
                    run["navigationEndpoint"]
                        ?.objOrNull()
                        ?.get("browseEndpoint")
                        ?.objOrNull()
                        ?.get("browseEndpointContextSupportedConfigs")
                        ?.objOrNull()
                        ?.get("browseEndpointContextMusicConfig")
                        ?.objOrNull()
                        ?.get("pageType")
                        ?.primitiveContentOrNull()
                if (pageType == "MUSIC_PAGE_TYPE_ARTIST") text else null
            }
        if (linkedArtists.isNotEmpty()) return linkedArtists

        val fallback =
            runs
                .firstOrNull { run ->
                    val text = run["text"]?.primitiveContentOrNull()?.trim().orEmpty()
                    text.isNotEmpty() && text != "•" && parseDurationText(text) == null
                }?.get("text")
                ?.primitiveContentOrNull()
                ?.trim()
        return listOfNotNull(fallback)
    }

    private fun extractAlbum(runs: List<JsonObject>): String? =
        runs.firstNotNullOfOrNull { run ->
            val pageType =
                run["navigationEndpoint"]
                    ?.objOrNull()
                    ?.get("browseEndpoint")
                    ?.objOrNull()
                    ?.get("browseEndpointContextSupportedConfigs")
                    ?.objOrNull()
                    ?.get("browseEndpointContextMusicConfig")
                    ?.objOrNull()
                    ?.get("pageType")
                    ?.primitiveContentOrNull()
            if (pageType == "MUSIC_PAGE_TYPE_ALBUM") {
                run["text"]?.primitiveContentOrNull()?.trim()
            } else {
                null
            }
        }

    private fun extractDurationFromFlexColumns(flexColumns: List<JsonElement>): Int? =
        // Skip column 0 (track title) so titles like "4:33" are not treated as durations.
        flexColumns.drop(1).asReversed().firstNotNullOfOrNull { column ->
            val fromRuns =
                extractFlexColumnRuns(column).asReversed().firstNotNullOfOrNull { run ->
                    run["text"]?.primitiveContentOrNull()?.let(::parseDurationText)
                }
            val fromColumnText =
                column
                    .objOrNull()
                    ?.get("musicResponsiveListItemFlexColumnRenderer")
                    ?.objOrNull()
                    ?.get("text")
                    ?.let(::extractRunsText)
                    ?.let(::parseDurationText)
            fromRuns ?: fromColumnText
        }

    private fun extractDurationFromFixedColumns(item: JsonObject): Int? {
        val fixedColumns = item["fixedColumns"]?.arrayOrNull() ?: return null
        return fixedColumns.firstNotNullOfOrNull { column ->
            val text =
                extractRunsText(
                    column
                        .objOrNull()
                        ?.get("musicResponsiveListItemFixedColumnRenderer")
                        ?.objOrNull()
                        ?.get("text"),
                )
            text?.let(::parseDurationText)
        }
    }

    private fun extractDurationFromItemMetadata(item: JsonObject): Int? =
        item["lengthSeconds"]?.primitiveContentOrNull()?.toIntOrNull()?.takeIf { it > 0 }
            ?: item["playlistItemData"]
                ?.objOrNull()
                ?.get("lengthSeconds")
                ?.primitiveContentOrNull()
                ?.toIntOrNull()
                ?.takeIf { it > 0 }
}

private fun parseDurationText(raw: String): Int? {
    val trimmed = raw.trim()
    val parts =
        if (trimmed.contains(':')) {
            trimmed.split(':').mapNotNull { it.trim().toIntOrNull() }
        } else {
            emptyList()
        }
    return when {
        parts.any { it < 0 } -> null
        parts.size == 2 && parts[1] < 60 -> parts[0] * 60 + parts[1]
        parts.size == 3 && parts[1] < 60 && parts[2] < 60 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> null
    }
}

private fun extractCodec(mimeType: String): String {
    val codecsParam =
        mimeType
            .substringAfter("codecs=\"", missingDelimiterValue = "")
            .substringBefore("\"")
            .trim()
    return when {
        codecsParam.contains("opus", ignoreCase = true) -> "opus"
        codecsParam.contains("mp4a", ignoreCase = true) -> "aac"
        mimeType.contains("webm", ignoreCase = true) -> "opus"
        mimeType.contains("mp4", ignoreCase = true) -> "aac"
        else -> codecsParam.ifBlank { "audio" }
    }
}

private fun findFirstObject(
    root: JsonElement,
    key: String,
): JsonObject? =
    when (root) {
        is JsonObject ->
            root[key]?.objOrNull()
                ?: root.values.firstNotNullOfOrNull { child -> findFirstObject(child, key) }
        is JsonArray -> root.firstNotNullOfOrNull { child -> findFirstObject(child, key) }
        else -> null
    }
