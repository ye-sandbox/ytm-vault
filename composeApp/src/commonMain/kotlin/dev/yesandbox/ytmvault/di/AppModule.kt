package dev.yesandbox.ytmvault.di

import dev.yesandbox.ytmvault.analytics.PeriodicReportGenerator
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.AutomationScheduleUpdater
import dev.yesandbox.ytmvault.automation.BackgroundAutomationRunner
import dev.yesandbox.ytmvault.automation.InMemoryAutomationRuleStore
import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.player.PlayerController
import dev.yesandbox.ytmvault.preferences.InMemoryVaultUserPreferencesStore
import dev.yesandbox.ytmvault.preferences.VaultUserPreferencesStore
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.ui.VaultViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Shared application-layer Koin module wiring [PlayerController] and [VaultViewModel].
 */
val appModule: Module =
    module {
        single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        single {
            PlayerController(
                audioPlayer = get(),
                mediaProvider = get(),
                repository = get(),
                scope = get(),
                scrobbleClient = get(),
                listenBrainzClient = getOrNull<ListenBrainzScrobbleClient>(),
                diagnosticLogger = getOrNull<DiagnosticLogger>() ?: NoOpDiagnosticLogger,
            )
        }
        single {
            VaultViewModel(
                repository = get(),
                mediaProvider = get(),
                syncEngine = get(),
                downloadQueue = get(),
                playerController = get(),
                scope = get(),
                peerSyncHandler = get(),
                peerSyncServer = get(),
                peerSyncClient = get(),
                analyticsEngine = get(),
                authSessionVault = get(),
                lastFmSessionVault = get(),
                lastFmScrobbleClient = get(),
                listenBrainzSessionVault = getOrNull<ListenBrainzSessionVault>(),
                vaultExportImport = get(),
                autoHealMatcher = get(),
                diagnosticLogger = getOrNull<DiagnosticLogger>() ?: NoOpDiagnosticLogger,
                diagnosticEnvironment = getOrNull(),
                lyricsProvider = getOrNull<LyricsProvider>(),
                automationRuleStore = getOrNull<AutomationRuleStore>() ?: InMemoryAutomationRuleStore(),
                userPreferencesStore = getOrNull<VaultUserPreferencesStore>() ?: InMemoryVaultUserPreferencesStore(),
                automationRunner = getOrNull<BackgroundAutomationRunner>(),
                automationScheduleUpdater = getOrNull<AutomationScheduleUpdater>(),
                periodicReportGenerator = getOrNull<PeriodicReportGenerator>(),
            )
        }
    }
