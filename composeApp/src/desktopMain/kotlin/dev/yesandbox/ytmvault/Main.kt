package dev.yesandbox.ytmvault

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.yesandbox.ytmvault.analytics.DesktopPeriodicReportScheduler
import dev.yesandbox.ytmvault.analytics.PeriodicReportGenerator
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.BackgroundAutomationRunner
import dev.yesandbox.ytmvault.automation.DesktopAutomationScheduler
import dev.yesandbox.ytmvault.di.appModule
import dev.yesandbox.ytmvault.di.desktopPlatformModule
import dev.yesandbox.ytmvault.di.sharedModule
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import kotlinx.coroutines.CoroutineScope
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Desktop JVM entry point for Windows and Linux distributions.
 */
fun main() {
    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(
                desktopPlatformModule(),
                sharedModule,
                appModule,
            )
        }
        installUncaughtCrashLogger()
        val koin = GlobalContext.get()
        val appScope = koin.get<CoroutineScope>()
        koin.getOrNull<PeriodicReportGenerator>()?.let { generator ->
            DesktopPeriodicReportScheduler(generator).start(appScope)
        }
        val automationRunner = koin.getOrNull<BackgroundAutomationRunner>()
        val automationRuleStore = koin.getOrNull<AutomationRuleStore>()
        if (automationRunner != null && automationRuleStore != null) {
            DesktopAutomationScheduler(
                runner = automationRunner,
                ruleStore = automationRuleStore,
            ).start(appScope)
        }
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "ytm-vault",
            state = rememberWindowState(width = 1080.dp, height = 740.dp),
        ) {
            YtmVaultApp()
        }
    }
}

private fun installUncaughtCrashLogger() {
    val logger = GlobalContext.getOrNull()?.getOrNull<DiagnosticLogger>() ?: return
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching {
            logger.recordError(
                DiagnosticEventInput(
                    stage = DiagnosticStage.CRASH,
                    errorType = throwable::class.simpleName,
                    message = throwable.message,
                    cause = throwable,
                    meta = mapOf("thread" to thread.name),
                ),
            )
        }
        previous?.uncaughtException(thread, throwable)
    }
}
