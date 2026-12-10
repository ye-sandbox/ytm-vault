package dev.yesandbox.ytmvault.downloader

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Android [CoroutineWorker] that drains [LazyDownloadQueue] under WorkManager
 * network and battery constraints.
 */
class LazyDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params),
    KoinComponent {
    private val queue: LazyDownloadQueue by inject()

    override suspend fun doWork(): Result =
        runCatching {
            val summary = queue.drainQueue()
            if (summary.retryScheduledCount > 0) Result.retry() else Result.success()
        }.getOrElse {
            Result.retry()
        }
}

/**
 * Schedules [LazyDownloadWorker] on Android [WorkManager] with configurable
 * Wi-Fi-only and battery-not-low constraints.
 */
class LazyDownloadWorkScheduler(
    private val context: Context,
) {
    fun enqueueDownloadWork(
        wifiOnly: Boolean = true,
        requiresBatteryNotLow: Boolean = true,
    ) {
        val constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(
                    if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
                ).setRequiresBatteryNotLow(requiresBatteryNotLow)
                .build()

        val request =
            OneTimeWorkRequestBuilder<LazyDownloadWorker>()
                .setConstraints(constraints)
                .build()

        WorkManager
            .getInstance(context)
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    fun cancelDownloadWork() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "ytm_vault_lazy_download"
    }
}
