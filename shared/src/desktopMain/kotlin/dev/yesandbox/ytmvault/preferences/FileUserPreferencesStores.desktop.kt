package dev.yesandbox.ytmvault.preferences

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
    private val file: File =
        File(System.getProperty("user.home"), ".ytm-vault/user_preferences.json"),
) : VaultUserPreferencesStore {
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
    private val file: File =
        File(System.getProperty("user.home"), ".ytm-vault/automation_rules.json"),
) : AutomationRuleStore {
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
