package dev.yesandbox.ytmvault.automation

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Android [CoroutineWorker] that periodically runs [BackgroundAutomationRunner.runCycle]
 * under WorkManager network and battery constraints.
 */
class BackgroundAutomationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params),
    KoinComponent {
    private val runner: BackgroundAutomationRunner by inject()
    private val ruleStore: AutomationRuleStore by inject()

    @Suppress("TooGenericExceptionCaught")
    override suspend fun doWork(): Result {
        val rules = ruleStore.load()
        if (!rules.hasAnyActiveTask()) {
            return Result.success()
        }
        return try {
            runner.runCycle(rules)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

/**
 * Schedules [BackgroundAutomationWorker] on Android [WorkManager] every 6 hours,
 * mirroring the active [AutomationRules] (`wifiOnly`, `batteryFriendly`).
 */
class BackgroundAutomationWorkScheduler(
    private val context: Context,
) : AutomationScheduleUpdater {
    override fun syncSchedule(rules: AutomationRules) {
        if (!rules.hasAnyActiveTask()) {
            cancelSchedule()
            return
        }
        val constraints = buildConstraints(rules)
        val request =
            PeriodicWorkRequestBuilder<BackgroundAutomationWorker>(
                DEFAULT_INTERVAL_HOURS,
                TimeUnit.HOURS,
            ).setConstraints(constraints)
                .build()
        WorkManager
            .getInstance(context)
            .enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
    }

    fun cancelSchedule() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "ytm_vault_background_automation"
        const val DEFAULT_INTERVAL_HOURS = 6L

        internal fun buildConstraints(rules: AutomationRules): Constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(
                    if (rules.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
                ).setRequiresBatteryNotLow(rules.batteryFriendly)
                .build()
    }
}
