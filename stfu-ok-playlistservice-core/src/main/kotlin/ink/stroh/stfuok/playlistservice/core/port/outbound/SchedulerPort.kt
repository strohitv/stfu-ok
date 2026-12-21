package ink.stroh.stfuok.playlistservice.core.port.outbound

import java.time.Duration

/** Outbound port: runs a task once after a delay. Tests use a manual fake on the test clock. */
interface SchedulerPort {
    fun schedule(delay: Duration, task: () -> Unit): ScheduledTask
}

/** A task that was scheduled; cancelling it after it ran does nothing. */
fun interface ScheduledTask {
    fun cancel()
}
