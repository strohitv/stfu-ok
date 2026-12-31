package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.testkit.ManualScheduler
import ink.stroh.stfuok.testkit.MutableClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7b P8: the window's refresh on stfu-ok's scheduler. */
class SchedulerTickerTest {
    private val scheduler = ManualScheduler(MutableClock())

    @Test
    fun theActionRunsEveryPeriodUntilClosed() {
        var runs = 0
        val ticking = SchedulerTicker(scheduler).every(Duration.ofSeconds(60)) { runs++ }

        scheduler.advance(Duration.ofSeconds(59))
        val early = runs
        scheduler.advance(Duration.ofSeconds(121))
        val later = runs
        ticking.close()
        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(listOf(0, 3, 3), listOf(early, later, runs))
        assertEquals(0, scheduler.pendingTasks)
    }
}
