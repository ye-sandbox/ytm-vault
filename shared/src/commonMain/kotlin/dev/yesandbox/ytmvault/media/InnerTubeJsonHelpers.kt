package dev.yesandbox.ytmvault.media

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

internal fun extractFlexColumnText(column: JsonElement): String? =
    extractRunsText(
        column
            .objOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")
            ?.objOrNull()
            ?.get("text"),
    )

internal fun extractFlexColumnRuns(column: JsonElement): List<JsonObject> =
    column
        .objOrNull()
        ?.get("musicResponsiveListItemFlexColumnRenderer")
        ?.objOrNull()
        ?.get("text")
        ?.objOrNull()
        ?.get("runs")
        ?.arrayOrNull()
        ?.mapNotNull { it.objOrNull() }
        .orEmpty()

internal fun collectObjectsByKey(
    root: JsonElement,
    key: String,
): List<JsonObject> {
    val result = mutableListOf<JsonObject>()

    fun visit(element: JsonElement) {
        when (element) {
            is JsonObject -> {
                element[key]?.objOrNull()?.let(result::add)
                element.values.forEach(::visit)
            }
            is JsonArray -> element.forEach(::visit)
            else -> Unit
        }
    }
    visit(root)
    return result
}

internal fun extractRunsText(element: JsonElement?): String? {
    val obj = element?.objOrNull()
    val simple = obj?.get("simpleText")?.primitiveContentOrNull()
    val runs = obj?.get("runs")?.arrayOrNull()
    return simple ?: runs?.mapNotNull { it.objOrNull()?.get("text")?.primitiveContentOrNull() }?.joinToString("")
}

internal fun extractMusicThumbnailUrl(thumbnailContainer: JsonElement?): String? =
    thumbnailContainer
        ?.objOrNull()
        ?.get("musicThumbnailRenderer")
        ?.objOrNull()
        ?.get("thumbnail")
        ?.objOrNull()
        ?.get("thumbnails")
        ?.arrayOrNull()
        ?.lastOrNull()
        ?.objOrNull()
        ?.get("url")
        ?.primitiveContentOrNull()

internal fun JsonElement.objOrNull(): JsonObject? = this as? JsonObject

internal fun JsonElement.arrayOrNull(): JsonArray? = this as? JsonArray

internal fun JsonElement.primitiveContentOrNull(): String? = runCatching { jsonPrimitive.contentOrNull }.getOrNull()
