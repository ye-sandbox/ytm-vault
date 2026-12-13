package dev.yesandbox.ytmvault.automation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Desktop JVM coroutine scheduler that periodically runs [BackgroundAutomationRunner.runCycle]
 * while the application is running.
 */
class DesktopAutomationScheduler(
    private val runner: BackgroundAutomationRunner,
    private val ruleStore: AutomationRuleStore,
    private val interval: Duration = DEFAULT_INTERVAL,
    private val initialDelay: Duration = DEFAULT_INITIAL_DELAY,
) {
    private var loopJob: Job? = null

    fun start(scope: CoroutineScope) {
        if (loopJob?.isActive == true) return
        loopJob =
            scope.launch {
                if (initialDelay > Duration.ZERO) {
                    delay(initialDelay)
                }
                while (isActive) {
                    val rules = ruleStore.load()
                    if (rules.hasAnyActiveTask()) {
                        try {
                            runner.runCycle(rules)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Diagnostics are recorded inside BackgroundAutomationRunner; keep loop alive.
                        }
                    }
                    delay(interval)
                }
            }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }

    companion object {
        private val DEFAULT_INTERVAL = 6.hours
        private val DEFAULT_INITIAL_DELAY = 1.minutes
    }
}
