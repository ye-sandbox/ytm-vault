package dev.yesandbox.ytmvault.ui

import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.automation.AutomationScheduleUpdater
import dev.yesandbox.ytmvault.automation.BackgroundAutomationRunner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Coordinates background automation rule persistence and on-demand execution for [VaultViewModel].
 */
internal class VaultAutomationCoordinator(
    private val uiState: MutableStateFlow<VaultUiState>,
    private val ruleStore: AutomationRuleStore,
    private val runner: BackgroundAutomationRunner?,
    private val scheduleUpdater: AutomationScheduleUpdater? = null,
    private val onRefreshAfterRun: () -> Unit,
) {
    fun updateRules(rules: AutomationRules) {
        ruleStore.save(rules)
        scheduleUpdater?.syncSchedule(rules)
        uiState.update { it.copy(automationRules = rules, automationStatusMessage = null) }
    }

    suspend fun runNow() {
        val activeRunner = runner ?: return
        if (uiState.value.isRunningAutomation) return
        uiState.update { it.copy(isRunningAutomation = true, automationStatusMessage = null) }
        val summary = activeRunner.runCycle(uiState.value.automationRules)
        val status =
            summary.skippedReason ?: buildString {
                append("Automation complete: ")
                append("${summary.syncedPlaylists} synced, ")
                append("${summary.downloadedTracks} downloaded, ")
                append("${summary.enrichedTracks} enriched, ")
                append("${summary.fetchedLyrics} lyrics.")
            }
        uiState.update {
            it.copy(
                isRunningAutomation = false,
                automationStatusMessage = status,
            )
        }
        onRefreshAfterRun()
    }
}
