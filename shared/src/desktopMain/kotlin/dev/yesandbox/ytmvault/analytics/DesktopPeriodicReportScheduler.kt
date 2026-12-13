package dev.yesandbox.ytmvault.analytics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Desktop JVM coroutine scheduler that periodically checks for due weekly/monthly reports.
 */
class DesktopPeriodicReportScheduler(
    private val generator: PeriodicReportGenerator,
    private val checkInterval: Duration = DEFAULT_CHECK_INTERVAL,
) {
    private var loopJob: Job? = null

    fun start(scope: CoroutineScope) {
        if (loopJob?.isActive == true) return
        loopJob =
            scope.launch {
                while (isActive) {
                    runCatching { generator.checkAndGenerateDueReports() }
                    delay(checkInterval)
                }
            }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }

    companion object {
        private val DEFAULT_CHECK_INTERVAL = 6.hours
    }
}
