package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.JsonObject

/**
 * Pure JSON parser for authenticated YouTube Music account playlists (`FEmusic_liked_playlists`).
 */
internal object InnerTubeAccountPlaylistParser {
    fun parseAccountPlaylists(root: JsonObject): ImmutableList<RemoteAccountPlaylist> {
        val twoRowItems = collectObjectsByKey(root, "musicTwoRowItemRenderer").mapNotNull(::parseTwoRowAccountPlaylist)
        val listItems =
            collectObjectsByKey(root, "musicResponsiveListItemRenderer")
                .mapNotNull(::parseListAccountPlaylist)
        return (twoRowItems + listItems)
            .distinctBy { it.browseId }
            .toImmutableList()
    }

    private fun parseTwoRowAccountPlaylist(item: JsonObject): RemoteAccountPlaylist? {
        val browseId =
            item["navigationEndpoint"]
                ?.objOrNull()
                ?.get("browseEndpoint")
                ?.objOrNull()
                ?.get("browseId")
                ?.primitiveContentOrNull()
                ?.trim()
                ?.takeIf(::isSupportedPlaylistBrowseId)
        val title =
            extractRunsText(item["title"])
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        return if (browseId == null || title == null) {
            null
        } else {
            val subtitle = extractRunsText(item["subtitle"])?.trim()?.takeIf { it.isNotBlank() }
            RemoteAccountPlaylist(
                browseId = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = extractMusicThumbnailUrl(item["thumbnailRenderer"]),
            )
        }
    }

    private fun parseListAccountPlaylist(item: JsonObject): RemoteAccountPlaylist? {
        val browseId =
            item["navigationEndpoint"]
                ?.objOrNull()
                ?.get("browseEndpoint")
                ?.objOrNull()
                ?.get("browseId")
                ?.primitiveContentOrNull()
                ?.trim()
                ?.takeIf(::isSupportedPlaylistBrowseId)
        val flexColumns = item["flexColumns"]?.arrayOrNull().orEmpty()
        val title =
            flexColumns
                .getOrNull(0)
                ?.let(::extractFlexColumnText)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        return if (browseId == null || title == null) {
            null
        } else {
            val subtitle =
                flexColumns
                    .getOrNull(1)
                    ?.let(::extractFlexColumnText)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            RemoteAccountPlaylist(
                browseId = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = extractMusicThumbnailUrl(item["thumbnail"]),
            )
        }
    }

    private fun isSupportedPlaylistBrowseId(browseId: String): Boolean =
        browseId.startsWith("VL") ||
            browseId.startsWith("PL") ||
            browseId.startsWith("OLAK") ||
            browseId.startsWith("LM")
}
