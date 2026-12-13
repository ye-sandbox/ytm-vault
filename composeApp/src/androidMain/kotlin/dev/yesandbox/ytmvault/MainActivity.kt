package dev.yesandbox.ytmvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.yesandbox.ytmvault.analytics.PeriodicReportWorkScheduler
import dev.yesandbox.ytmvault.analytics.PeriodicReportWorker
import dev.yesandbox.ytmvault.di.androidPlatformModule
import dev.yesandbox.ytmvault.di.appModule
import dev.yesandbox.ytmvault.di.sharedModule
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.ui.VaultDestination
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Primary Android host activity configured with edge-to-edge system bars.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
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
        }
        val initialDestination =
            intent
                ?.getStringExtra(PeriodicReportWorker.EXTRA_DESTINATION)
                ?.let { name -> VaultDestination.entries.firstOrNull { it.name == name } }
        val initialSourceFilter =
            intent
                ?.getStringExtra(PeriodicReportWorker.EXTRA_SOURCE_FILTER)
                ?.let { name -> InsightsSourceFilter.entries.firstOrNull { it.name == name } }
        setContent {
            YtmVaultApp(
                initialDestination = initialDestination,
                initialSourceFilter = initialSourceFilter,
            )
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
