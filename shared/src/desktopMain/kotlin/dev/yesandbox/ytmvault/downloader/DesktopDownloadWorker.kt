package dev.yesandbox.ytmvault.downloader

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Bounded single-concurrency Desktop coroutine worker that drains [LazyDownloadQueue]
 * whenever triggered via [triggerDrain].
 */
class DesktopDownloadWorker(
    private val queue: LazyDownloadQueue,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val triggerChannel = Channel<Unit>(capacity = Channel.CONFLATED)
    private var workerJob: Job? = null

    fun start(scope: CoroutineScope) {
        if (workerJob?.isActive == true) return
        workerJob =
            scope.launch(dispatcher) {
                for (unit in triggerChannel) {
                    check(unit == Unit)
                    queue.drainQueue()
                }
            }
    }

    fun triggerDrain() {
        triggerChannel.trySend(Unit)
    }

    fun stop() {
        workerJob?.cancel()
        workerJob = null
    }
}
