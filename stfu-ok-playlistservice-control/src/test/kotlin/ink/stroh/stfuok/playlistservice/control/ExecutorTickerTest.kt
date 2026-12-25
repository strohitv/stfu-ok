package ink.stroh.stfuok.playlistservice.control

import java.time.Duration
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** The program's Ticker: the window's refresh, the state line and the notices repeat on a scheduler. */
class ExecutorTickerTest {
    private val scheduled = mutableListOf<String>()
    private var cancelled = false
    private val scheduler = object : ScheduledThreadPoolExecutor(1) {
        override fun scheduleAtFixedRate(command: Runnable, initialDelay: Long, period: Long, unit: TimeUnit): ScheduledFuture<*> {
            scheduled += "$initialDelay $period $unit"
            command.run()
            val future = super.schedule({}, 1, TimeUnit.DAYS)
            return object : ScheduledFuture<Any?> by future as ScheduledFuture<Any?> {
                override fun cancel(mayInterruptIfRunning: Boolean): Boolean { cancelled = true; return future.cancel(mayInterruptIfRunning) }
            }
        }
    }

    @Test
    fun theActionRepeatsAtItsPeriodAfterOnePeriodAndClosingCancelsIt() {
        var runs = 0
        val ticking = ExecutorTicker(scheduler).every(Duration.ofSeconds(60)) { runs++ }

        ticking.close()
        scheduler.shutdownNow()

        assertEquals(listOf("60000 60000 MILLISECONDS"), scheduled)
        assertEquals(1 to true, runs to cancelled)
    }
}
