package ink.stroh.stfuok.testkit

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class ManualSchedulerTest {

    private val clock = MutableClock()
    private val scheduler = ManualScheduler(clock)
    private val ran = mutableListOf<String>()

    @Test
    fun aTaskRunsOnceWhenItsDelayHasPassed() {
        scheduler.schedule(Duration.ofSeconds(5)) { ran += "task" }

        scheduler.advance(Duration.ofSeconds(4))
        val before = ran.toList()
        scheduler.advance(Duration.ofSeconds(1))
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(listOf(emptyList(), listOf("task")), listOf(before, ran))
    }

    @Test
    fun aCancelledTaskDoesNotRun() {
        val task = scheduler.schedule(Duration.ofSeconds(5)) { ran += "task" }

        task.cancel()
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(emptyList(), ran)
    }

    /** The clock shows each task its own due time, and tasks scheduled while running also run when due. */
    @Test
    fun tasksRunInDueOrderAtTheirDueTimeIncludingTasksTheyScheduled() {
        val start = clock.instant()
        fun record(name: String) { ran += "$name ${Duration.between(start, clock.instant()).seconds}" }
        scheduler.schedule(Duration.ofSeconds(3)) {
            record("a")
            scheduler.schedule(Duration.ofSeconds(3)) { record("b") }
        }
        scheduler.schedule(Duration.ofSeconds(5)) { record("c") }

        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(listOf("a 3", "c 5", "b 6"), ran)
        assertEquals(start.plusSeconds(10), clock.instant())
    }
}
