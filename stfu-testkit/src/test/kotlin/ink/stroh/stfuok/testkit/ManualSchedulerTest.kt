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
}
