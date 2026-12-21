package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import java.time.Duration
import java.time.Instant

/** A scheduler that runs its tasks only when the test moves the clock with [advance]. */
class ManualScheduler(private val clock: MutableClock) : SchedulerPort {
    private class Pending(val due: Instant, val task: () -> Unit)

    private val pending = mutableListOf<Pending>()

    /** How many tasks wait for their time. */
    val pendingTasks: Int get() = pending.size

    override fun schedule(delay: Duration, task: () -> Unit): ScheduledTask {
        val entry = Pending(clock.instant().plus(delay), task)
        pending += entry
        return ScheduledTask { pending -= entry }
    }

    /** Moves the clock to each due task in turn, runs it, and ends at the old time plus [duration]. */
    fun advance(duration: Duration) {
        val end = clock.instant().plus(duration)
        while (true) {
            val next = pending.filter { !it.due.isAfter(end) }.minByOrNull { it.due } ?: break
            pending -= next
            clock.advance(Duration.between(clock.instant(), next.due))
            next.task()
        }
        clock.advance(Duration.between(clock.instant(), end))
    }
}
