package dev.yesandbox.ytmvault

import android.app.Application
import dev.yesandbox.ytmvault.analytics.PeriodicReportWorkScheduler
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.BackgroundAutomationWorkScheduler
import dev.yesandbox.ytmvault.di.androidPlatformModule
import dev.yesandbox.ytmvault.di.appModule
import dev.yesandbox.ytmvault.di.sharedModule
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Android [Application] ensuring Koin and WorkManager periodic schedulers are initialized
 * even when background workers wake up without launching [MainActivity].
 */
class YtmVaultApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                modules(
                    androidPlatformModule(applicationContext),
                    sharedModule,
                    appModule,
                )
            }
            installUncaughtCrashLogger()
            PeriodicReportWorkScheduler(applicationContext).schedulePeriodicCheck()
            val rules = GlobalContext.get().get<AutomationRuleStore>().load()
            BackgroundAutomationWorkScheduler(applicationContext).syncSchedule(rules)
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
}
