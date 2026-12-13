package dev.yesandbox.ytmvault.automation

import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * User-configurable background automation rules with Wi-Fi-only and
 * battery-friendly defaults.
 */
@Serializable
data class AutomationRules(
    val autoSync: Boolean = true,
    val autoDownload: Boolean = true,
    val autoEnrichMetadataAndLyrics: Boolean = true,
    val silentAutoHeal: Boolean = true,
    val wifiOnly: Boolean = true,
    val batteryFriendly: Boolean = true,
    val weeklyReportEnabled: Boolean = false,
    val monthlyReportEnabled: Boolean = false,
    val reportSourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
) {
    /**
     * Returns `true` when at least one background automation task is enabled.
     */
    fun hasAnyActiveTask(): Boolean = autoSync || autoDownload || autoEnrichMetadataAndLyrics || silentAutoHeal
}

/**
 * Synchronizes platform background scheduling (e.g., Android WorkManager) when [AutomationRules] change.
 */
fun interface AutomationScheduleUpdater {
    fun syncSchedule(rules: AutomationRules)
}

/**
 * Persistence contract for [AutomationRules].
 */
interface AutomationRuleStore {
    fun load(): AutomationRules

    fun save(rules: AutomationRules)
}

/**
 * Default in-memory [AutomationRuleStore] for tests and non-persisted runtimes.
 */
class InMemoryAutomationRuleStore(
    initial: AutomationRules = AutomationRules(),
) : AutomationRuleStore {
    private val _rules = MutableStateFlow(initial)
    val rules: StateFlow<AutomationRules> = _rules.asStateFlow()

    override fun load(): AutomationRules = _rules.value

    override fun save(rules: AutomationRules) {
        _rules.value = rules
    }
}

/**
 * Runtime network and battery state evaluated before executing background automation.
 */
data class AutomationEnvironmentSnapshot(
    val isUnmeteredWifi: Boolean = true,
    val isNetworkConnected: Boolean = true,
    val isBatteryHealthy: Boolean = true,
)

/**
 * Supplies the current [AutomationEnvironmentSnapshot] to [BackgroundAutomationRunner].
 */
fun interface AutomationEnvironmentProvider {
    suspend fun currentEnvironment(): AutomationEnvironmentSnapshot
}
