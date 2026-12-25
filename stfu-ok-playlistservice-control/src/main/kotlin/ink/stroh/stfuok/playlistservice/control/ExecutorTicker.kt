package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.window.Ticker
import java.time.Duration
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/** The program's [Ticker] on [scheduler]: the first run after one period, closing cancels the next ones. */
class ExecutorTicker(private val scheduler: ScheduledExecutorService) : Ticker {
    override fun every(period: Duration, action: Runnable): AutoCloseable {
        val millis = period.toMillis()
        val future = scheduler.scheduleAtFixedRate(action, millis, millis, TimeUnit.MILLISECONDS)
        return AutoCloseable { future.cancel(false) }
    }
}
