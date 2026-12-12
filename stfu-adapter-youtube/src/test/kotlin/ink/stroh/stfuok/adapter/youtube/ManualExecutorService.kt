package ink.stroh.stfuok.adapter.youtube

import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

/** An executor that only queues its tasks; the test runs them with [runAll]. No threads, no waiting. */
class ManualExecutorService : AbstractExecutorService() {
    val queued = ArrayDeque<Runnable>()
    private var shutdown = false

    /** The timeouts awaitTermination was asked for, as (amount, unit). */
    val waits = mutableListOf<Pair<Long, TimeUnit>>()

    fun runAll() {
        while (queued.isNotEmpty()) queued.removeFirst().run()
    }

    override fun execute(command: Runnable) {
        if (shutdown) throw RejectedExecutionException("shut down")
        queued += command
    }

    override fun shutdown() {
        shutdown = true
    }

    override fun shutdownNow(): List<Runnable> {
        shutdown = true
        return queued.toList().also { queued.clear() }
    }

    override fun isShutdown() = shutdown

    override fun isTerminated() = shutdown && queued.isEmpty()

    /** Does not wait: terminated only when nothing is queued. */
    override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean {
        waits += timeout to unit
        return isTerminated
    }
}
