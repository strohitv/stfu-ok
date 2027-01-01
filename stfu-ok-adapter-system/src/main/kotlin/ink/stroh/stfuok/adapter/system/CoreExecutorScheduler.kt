package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import java.time.Duration
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The production scheduler (DEC L1): one timer thread waits for the delays and hands each due task to the [core]
 * executor, so the core stays single-threaded (DEC Q31h). A task cancelled after it was handed over, while it waits
 * there, does not run: the core cancels on its own thread, so the check before the run sees it. After [close]
 * (the app ends) waiting tasks are dropped and new ones are ignored; a task due while the core executor has already
 * stopped is dropped too, logged once.
 */
class CoreExecutorScheduler(
    private val core: Executor,
    private val log: System.Logger = System.getLogger(CoreExecutorScheduler::class.java.name),
) : SchedulerPort, AutoCloseable {
    private val timer = ScheduledThreadPoolExecutor(1) { task -> Thread(task, "stfu-ok-scheduler").apply { isDaemon = true } }
        .apply { removeOnCancelPolicy = true }
    private val rejectionLogged = AtomicBoolean()

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val cancelled = AtomicBoolean()
        val future = try {
            timer.schedule({ handOver(cancelled, task) }, delay.toNanos(), TimeUnit.NANOSECONDS)
        } catch (_: RejectedExecutionException) {
            return ScheduledTask { }
        }
        return ScheduledTask {
            cancelled.set(true)
            future.cancel(false)
        }
    }

    private fun handOver(cancelled: AtomicBoolean, task: () -> Unit) {
        try {
            core.execute { if (!cancelled.get()) task() }
        } catch (e: RejectedExecutionException) {
            if (rejectionLogged.compareAndSet(false, true)) {
                log.log(System.Logger.Level.WARNING, "A scheduled task was dropped, the core executor has stopped: {0}", e.toString())
            }
        }
    }

    override fun close() {
        timer.shutdownNow()
    }
}
