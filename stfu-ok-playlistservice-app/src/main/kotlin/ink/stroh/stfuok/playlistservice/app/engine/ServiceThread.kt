package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import java.time.Duration
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * PS5 P10 (PS2 P7): the one thread of the core. The task timer runs on it, and so does every use-case call of the
 * API ([call]), so the core never sees two calls at once.
 */
class ServiceThread : SchedulerPort, AutoCloseable {
    private val executor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, THREAD_NAME)
    }

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val future = executor.schedule(task, delay.toNanos(), TimeUnit.NANOSECONDS)
        return ScheduledTask { future.cancel(false) }
    }

    /** Runs [action] on the service thread after what runs there now and gives its result. */
    fun <T> call(action: () -> T): T = try {
        executor.submit<T>(action).get()
    } catch (failure: ExecutionException) {
        throw failure.cause ?: failure
    }

    override fun close() {
        executor.shutdownNow()
    }

    private companion object {
        const val THREAD_NAME = "playlistservice"
    }
}
