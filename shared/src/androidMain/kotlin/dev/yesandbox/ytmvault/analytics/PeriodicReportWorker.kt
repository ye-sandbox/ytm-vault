package dev.yesandbox.ytmvault.analytics

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.repository.VaultRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

/**
 * Android [CoroutineWorker] that checks weekly/monthly report rollovers, generates
 * missing [PeriodicReport] rows, and posts a deep-linking local notification.
 */
class PeriodicReportWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params),
    KoinComponent {
    private val generator: PeriodicReportGenerator by inject()
    private val repository: VaultRepository by inject()

    override suspend fun doWork(): Result =
        runCatching {
            val generated = generator.checkAndGenerateDueReports()
            if (generated.isNotEmpty()) {
                ensureNotificationChannel()
                val nowIso = Clock.System.now().toString()
                generated.forEach { report ->
                    if (postNotification(report)) {
                        repository.markPeriodicReportNotified(report.id, nowIso)
                    }
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }

    private fun ensureNotificationChannel() {
        val manager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                "Listening Reports",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Weekly and monthly offline listening summaries"
            }
        manager.createNotificationChannel(channel)
    }

    private fun postNotification(report: PeriodicReport): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted =
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val launchIntent =
            applicationContext.packageManager
                .getLaunchIntentForPackage(applicationContext.packageName)
                ?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_DESTINATION, "INSIGHTS")
                    putExtra(EXTRA_REPORT_ID, report.id)
                    putExtra(EXTRA_SOURCE_FILTER, report.sourceFilter.name)
                }
        val pendingIntent =
            launchIntent?.let { intent ->
                PendingIntent.getActivity(
                    applicationContext,
                    report.id.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        val title =
            when (report.reportType) {
                PeriodicReportType.WEEKLY -> "Your Weekly Listening Report is ready"
                PeriodicReportType.MONTHLY -> "Your Monthly Listening Report is ready"
            }
        val topArtist =
            report.summary.topArtistName
                ?.let { " · Top: $it" }
                .orEmpty()
        val body = "${report.summary.totalPlays} plays across ${report.summary.uniqueArtists} artists$topArtist"
        val notification =
            NotificationCompat
                .Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .apply {
                    if (pendingIntent != null) setContentIntent(pendingIntent)
                }.build()
        NotificationManagerCompat.from(applicationContext).notify(report.id.hashCode(), notification)
        return true
    }

    companion object {
        const val CHANNEL_ID = "ytm_vault_periodic_reports"
        const val EXTRA_DESTINATION = "extra_destination"
        const val EXTRA_REPORT_ID = "extra_report_id"
        const val EXTRA_SOURCE_FILTER = "extra_source_filter"
    }
}

/**
 * Schedules [PeriodicReportWorker] daily on Android [WorkManager].
 */
class PeriodicReportWorkScheduler(
    private val context: Context,
) {
    fun schedulePeriodicCheck() {
        val constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(true)
                .build()
        val request =
            PeriodicWorkRequestBuilder<PeriodicReportWorker>(1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
        WorkManager
            .getInstance(context)
            .enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancelPeriodicCheck() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "ytm_vault_periodic_reports"
    }
}
