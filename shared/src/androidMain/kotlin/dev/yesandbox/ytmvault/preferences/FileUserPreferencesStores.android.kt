package dev.yesandbox.ytmvault.preferences

import android.content.Context
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.AutomationRules
import kotlinx.serialization.json.Json
import java.io.File

private val preferencesJson =
    Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

class FileVaultUserPreferencesStore(
    context: Context,
) : VaultUserPreferencesStore {
    private val file = File(context.filesDir, "user_preferences.json")

    override fun load(): VaultUserPreferences =
        if (!file.exists()) {
            VaultUserPreferences()
        } else {
            runCatching { preferencesJson.decodeFromString<VaultUserPreferences>(file.readText()) }
                .getOrDefault(VaultUserPreferences())
        }

    override fun save(preferences: VaultUserPreferences) {
        writeAtomic(file, preferencesJson.encodeToString(preferences))
    }
}

class FileAutomationRuleStore(
    context: Context,
) : AutomationRuleStore {
    private val file = File(context.filesDir, "automation_rules.json")

    override fun load(): AutomationRules =
        if (!file.exists()) {
            AutomationRules()
        } else {
            runCatching { preferencesJson.decodeFromString<AutomationRules>(file.readText()) }
                .getOrDefault(AutomationRules())
        }

    override fun save(rules: AutomationRules) {
        writeAtomic(file, preferencesJson.encodeToString(rules))
    }
}

private fun writeAtomic(
    file: File,
    content: String,
) {
    file.parentFile?.mkdirs()
    val temp = File(file.parentFile, "${file.name}.tmp")
    temp.writeText(content)
    if (!temp.renameTo(file)) {
        file.writeText(content)
        temp.delete()
    }
}
