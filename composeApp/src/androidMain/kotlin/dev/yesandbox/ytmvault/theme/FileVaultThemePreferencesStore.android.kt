@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.theme

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal class FileVaultThemePreferencesStore(
    context: Context,
) : VaultThemePreferencesStore {
    private val file = File(context.filesDir, "theme_preferences.json")

    override suspend fun load(): VaultThemePreferences =
        withContext(Dispatchers.IO) {
            if (!file.exists()) {
                VaultThemePreferences()
            } else {
                runCatching { VaultThemePreferencesCodec.decode(file.readText()) }
                    .getOrDefault(VaultThemePreferences())
            }
        }

    override suspend fun save(preferences: VaultThemePreferences) {
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(VaultThemePreferencesCodec.encode(preferences))
            if (!temp.renameTo(file)) {
                file.writeText(VaultThemePreferencesCodec.encode(preferences))
                temp.delete()
            }
        }
    }
}
