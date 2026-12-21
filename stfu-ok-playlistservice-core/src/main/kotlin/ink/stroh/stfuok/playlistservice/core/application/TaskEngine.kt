package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import java.time.Clock
import java.time.Duration

/**
 * Runs the due tasks with one timer for the next one (DEC Q300). Expects one call at a time (PS2 P7): the service
 * app runs the API calls and the timer on one thread.
 */
class TaskEngine(
    private val tasks: TaskRepository,
    private val channels: ChannelRepository,
    private val youTube: YouTubePort,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
) : DueTasks {

    private var timer: ScheduledTask? = null

    override fun changed() {
        timer?.cancel()
        timer = null
        val next = tasks.list().filter { it.state == TaskState.OPEN }.minByOrNull { it.dueAt } ?: return
        val delay = Duration.between(clock.instant(), next.dueAt).coerceAtLeast(Duration.ZERO)
        timer = scheduler.schedule(delay) { runDue() }
    }

    private fun runDue() {
        val now = clock.instant()
        tasks.list().filter { it.state == TaskState.OPEN && !it.dueAt.isAfter(now) }.forEach { task ->
            youTube.add(task.channel, task.playlistId, task.videoId)
            tasks.update(task.copy(state = TaskState.DONE, changedAt = now))
        }
        changed()
    }
}

/** Told whenever tasks changed, so that the timer points at the next due task. */
fun interface DueTasks {
    fun changed()
}
