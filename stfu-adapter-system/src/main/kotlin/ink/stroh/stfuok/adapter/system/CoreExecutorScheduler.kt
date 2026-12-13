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
 * (the app ends) waiting tasks are dropped and new ones are ignored.
 */
class CoreExecutorScheduler(private val core: Executor) : SchedulerPort, AutoCloseable {
    private val timer = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val cancelled = AtomicBoolean()
        val future = try {
            timer.schedule({ core.execute { if (!cancelled.get()) task() } }, delay.toNanos(), TimeUnit.NANOSECONDS)
        } catch (_: RejectedExecutionException) {
            return ScheduledTask { }
        }
        return ScheduledTask {
            cancelled.set(true)
            future.cancel(false)
        }
    }

    override fun close() {
        timer.shutdownNow()
    }
}
