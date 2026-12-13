package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import java.time.Duration
import java.util.concurrent.Executor
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** The production scheduler (DEC L1): one timer thread runs each task once after its delay. */
class CoreExecutorScheduler(private val core: Executor) : SchedulerPort, AutoCloseable {
    private val timer = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val future = timer.schedule(task, delay.toNanos(), TimeUnit.NANOSECONDS)
        return ScheduledTask { future.cancel(false) }
    }

    override fun close() {
        timer.shutdownNow()
    }
}
