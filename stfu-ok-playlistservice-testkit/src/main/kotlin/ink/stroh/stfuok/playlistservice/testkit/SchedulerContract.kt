package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What every SchedulerPort of the playlist service does (PS5 test 10, as stfu-ok's DEC L2): each task runs once, not
 * before its delay, in the order of the due times (equal delays in scheduling order); a cancelled task never runs.
 * The delays are short, so a real scheduler can run the contract too.
 */
abstract class SchedulerContract {
    protected abstract val scheduler: SchedulerPort

    /** Lets [duration] pass from now and returns once every task due by then has run. */
    protected abstract fun elapse(duration: Duration)

    /** The time since the test began, on the scheduler's own time source. */
    protected abstract fun elapsed(): Duration

    private val ran = mutableListOf<String>()
    private val ranAt = mutableMapOf<String, Duration>()

    private fun task(name: String): () -> Unit = {
        synchronized(ran) {
            ran += name
            ranAt[name] = elapsed()
        }
    }

    private fun ran(): List<String> = synchronized(ran) { ran.toList() }

    private fun ms(millis: Long): Duration = Duration.ofMillis(millis)

    @Test
    fun aTaskRunsOnceAndNotBeforeItsDelay() {
        val start = elapsed()
        scheduler.schedule(ms(40), task("a"))

        elapse(ms(80))
        elapse(ms(20))

        assertEquals(listOf("a"), ran())
        assertTrue(synchronized(ran) { ranAt.getValue("a") } - start >= ms(40))
    }

    @Test
    fun tasksRunInTheOrderTheyAreDue() {
        scheduler.schedule(ms(60), task("b"))
        scheduler.schedule(ms(20), task("a"))

        elapse(ms(100))

        assertEquals(listOf("a", "b"), ran())
    }

    @Test
    fun tasksWithTheSameDelayRunInSchedulingOrder() {
        scheduler.schedule(ms(40), task("a"))
        scheduler.schedule(ms(40), task("b"))
        scheduler.schedule(ms(40), task("c"))

        elapse(ms(80))

        assertEquals(listOf("a", "b", "c"), ran())
    }

    @Test
    fun aTaskWithoutDelayRunsAsSoonAsPossible() {
        scheduler.schedule(Duration.ZERO, task("a"))

        elapse(Duration.ZERO)

        assertEquals(listOf("a"), ran())
    }

    @Test
    fun aCancelledTaskNeverRuns() {
        scheduler.schedule(ms(20), task("a")).cancel()

        elapse(ms(60))

        assertEquals(emptyList(), ran())
    }

    @Test
    fun cancellingOneTaskLeavesTheOthers() {
        val a = scheduler.schedule(ms(20), task("a"))
        scheduler.schedule(ms(40), task("b"))

        a.cancel()
        elapse(ms(80))

        assertEquals(listOf("b"), ran())
    }

    @Test
    fun cancellingATaskThatRanDoesNothing() {
        val a = scheduler.schedule(ms(20), task("a"))
        elapse(ms(40))

        a.cancel()
        elapse(ms(20))

        assertEquals(listOf("a"), ran())
    }

    /**
     * Time passes in two steps: the second starts only after "a" ran and scheduled "b", so a slow timer (macOS CI ran
     * "a" so late that "b" was due after one long step's end) cannot end the step before "b" is due.
     */
    @Test
    fun aTaskCanScheduleTheNextOne() {
        val start = elapsed()
        scheduler.schedule(ms(20)) {
            task("a")()
            scheduler.schedule(ms(20), task("b"))
        }

        elapse(ms(20))
        val afterFirst = ran()
        elapse(ms(20))

        assertEquals(listOf("a"), afterFirst)
        assertEquals(listOf("a", "b"), ran())
        assertTrue(synchronized(ran) { ranAt.getValue("b") } - start >= ms(40))
    }
}
