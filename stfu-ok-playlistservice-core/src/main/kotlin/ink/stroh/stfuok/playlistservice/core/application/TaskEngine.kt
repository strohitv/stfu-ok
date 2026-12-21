package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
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
        tasks.list().filter { it.state == TaskState.OPEN && !it.dueAt.isAfter(now) }.forEach { tasks.update(run(it)) }
        changed()
    }

    /** One attempt of [task]: loads video and playlist, refreshes their titles, then adds
     * unless the playlist already holds the video (DEC Q284; the old service added it again). */
    private fun run(task: PlaylistTask): PlaylistTask {
        val attempt = task.copy(attempts = task.attempts + 1, changedAt = clock.instant())
        val video = (youTube.video(task.channel, task.videoId) as YouTubeResult.Ok).value!!
        val playlist = (youTube.playlist(task.channel, task.playlistId) as YouTubeResult.Ok).value!!
        val titled = attempt.copy(videoTitle = video.title, playlistTitle = playlist.title)
        val now = clock.instant()
        if (video.privacy != Privacy.PUBLIC && video.publishAt?.isAfter(now) == true) {
            return titled.copy(dueAt = video.publishAt.plus(AFTER_PUBLICATION))
        }
        val present = (youTube.contains(task.channel, task.playlistId, task.videoId) as YouTubeResult.Ok).value
        if (!present) youTube.add(task.channel, task.playlistId, task.videoId)
        return titled.copy(state = TaskState.DONE)
    }
}

/** A scheduled video is checked again this long after its publication time (as the old service). */
private val AFTER_PUBLICATION: Duration = Duration.ofSeconds(10)

/** Told whenever tasks changed, so that the timer points at the next due task. */
fun interface DueTasks {
    fun changed()
}
