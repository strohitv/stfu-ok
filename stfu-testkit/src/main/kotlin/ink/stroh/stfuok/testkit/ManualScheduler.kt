package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import java.time.Duration
import java.time.Instant

/** A scheduler that runs its tasks only when the test moves the clock with [advance]. */
class ManualScheduler(private val clock: MutableClock) : SchedulerPort {
    private class Pending(val due: Instant, val task: () -> Unit)

    private val pending = mutableListOf<Pending>()

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val entry = Pending(clock.instant().plus(delay), task)
        pending += entry
        return ScheduledTask { pending -= entry }
    }

    fun advance(duration: Duration) {
        clock.advance(duration)
        val due = pending.filter { !it.due.isAfter(clock.instant()) }
        pending -= due.toSet()
        due.forEach { it.task() }
    }
}
