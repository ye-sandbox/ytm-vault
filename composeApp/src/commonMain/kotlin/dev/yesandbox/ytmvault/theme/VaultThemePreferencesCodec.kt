package dev.yesandbox.ytmvault.theme

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

internal object VaultThemePreferencesCodec {
    private val json = Json { prettyPrint = true }

    fun encode(preferences: VaultThemePreferences): String =
        json.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("scheme", preferences.scheme.name)
                put("palette", preferences.palette.name)
                put("accent", preferences.accent.name)
                put("solidSurfaces", preferences.solidSurfaces)
                put("highContrast", preferences.highContrast)
                put("reduceMotion", preferences.reduceMotion)
                put("compactDensity", preferences.compactDensity)
                put("artworkCornerStyle", preferences.artworkCornerStyle.name)
            },
        )

    fun decode(raw: String): VaultThemePreferences {
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return VaultThemePreferences()
        val defaults = VaultThemePreferences()
        return VaultThemePreferences(
            scheme = enumOrDefault(obj["scheme"]?.jsonPrimitive?.contentOrNull, defaults.scheme),
            palette = enumOrDefault(obj["palette"]?.jsonPrimitive?.contentOrNull, defaults.palette),
            accent = enumOrDefault(obj["accent"]?.jsonPrimitive?.contentOrNull, defaults.accent),
            solidSurfaces = obj["solidSurfaces"]?.jsonPrimitive?.booleanOrNull ?: defaults.solidSurfaces,
            highContrast = obj["highContrast"]?.jsonPrimitive?.booleanOrNull ?: defaults.highContrast,
            reduceMotion = obj["reduceMotion"]?.jsonPrimitive?.booleanOrNull ?: defaults.reduceMotion,
            compactDensity = obj["compactDensity"]?.jsonPrimitive?.booleanOrNull ?: defaults.compactDensity,
            artworkCornerStyle =
                enumOrDefault(
                    obj["artworkCornerStyle"]?.jsonPrimitive?.contentOrNull,
                    defaults.artworkCornerStyle,
                ),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        name: String?,
        default: T,
    ): T =
        if (name == null) {
            default
        } else {
            enumValues<T>().firstOrNull { it.name == name } ?: default
        }
}
