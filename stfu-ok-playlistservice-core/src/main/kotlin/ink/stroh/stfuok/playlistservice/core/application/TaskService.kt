package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.YouTubeInput
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import java.time.Clock
import java.time.Instant

/** The task use cases of the playlist service. */
class TaskService(
    private val channels: ChannelRepository,
    private val tasks: TaskRepository,
    private val clock: Clock,
) : TaskPort {

    override fun create(input: TaskInput): UseCaseResult<PlaylistTask> {
        val now = clock.instant()
        val task = PlaylistTask(
            id = TaskId.NEW,
            channel = input.channel,
            videoId = YouTubeInput.videoId(input.video)!!,
            playlistId = YouTubeInput.playlistId(input.playlist)!!,
            dueAt = notBefore(input.dueAt ?: now, now),
            changedAt = now,
        )
        return UseCaseResult.Success(tasks.add(task))
    }

    /** A time in the past means due at once (the old service used now + 10 s, analysis/15 5). */
    private fun notBefore(time: Instant, now: Instant): Instant = if (time.isBefore(now)) now else time
}
