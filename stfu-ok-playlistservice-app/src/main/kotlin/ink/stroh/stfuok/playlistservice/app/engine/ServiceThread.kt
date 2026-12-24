package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import java.time.Duration
import java.util.concurrent.ExecutionException
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * PS5 P10 (PS2 P7): the one thread of the core. The task timer runs on it, and so does every use-case call of the
 * API ([call]), so the core never sees two calls at once.
 */
class ServiceThread : SchedulerPort, AutoCloseable {
    private val executor = ScheduledThreadPoolExecutor(1) { runnable -> Thread(runnable, THREAD_NAME) }

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        // A run that is due but still waits for the thread must not start once the service stops: the executor's
        // shutdown drops only runs that are not due yet.
        val future = executor.schedule({ if (!executor.isShutdown) task() }, delay.toNanos(), TimeUnit.NANOSECONDS)
        return ScheduledTask { future.cancel(false) }
    }

    /** Runs [action] on the service thread after what runs there now and gives its result. */
    fun <T> call(action: () -> T): T = try {
        executor.submit<T>(action).get()
    } catch (failure: ExecutionException) {
        throw failure.cause ?: failure
    }

    /** True once [close] began. */
    val stopping: Boolean get() = executor.isShutdown

    /**
     * PS5 P1: no new runs start; a running one may finish within [STOP_TIMEOUT] (a YouTube call), then the thread is
     * interrupted.
     */
    override fun close() {
        executor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false)
        executor.shutdown()
        if (!executor.awaitTermination(STOP_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) executor.shutdownNow()
    }

    private companion object {
        const val THREAD_NAME = "playlistservice"
        val STOP_TIMEOUT: Duration = Duration.ofSeconds(30)
    }
}
