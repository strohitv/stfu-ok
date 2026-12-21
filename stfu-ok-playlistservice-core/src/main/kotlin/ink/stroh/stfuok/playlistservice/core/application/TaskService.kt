package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.domain.YouTubeInput
import ink.stroh.stfuok.playlistservice.core.port.inbound.ErrorCode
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
        if (channels.find(input.channel) == null) {
            return UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${input.channel.value}")
        }
        val videoId = YouTubeInput.videoId(input.video)
            ?: return UseCaseResult.Failure(ErrorCode.INVALID_VIDEO, input.video)
        val playlistId = YouTubeInput.playlistId(input.playlist)
            ?: return UseCaseResult.Failure(ErrorCode.INVALID_PLAYLIST, input.playlist)
        val now = clock.instant()
        val task = PlaylistTask(
            id = TaskId.NEW,
            channel = input.channel,
            videoId = videoId,
            playlistId = playlistId,
            dueAt = notBefore(input.dueAt ?: now, now),
            changedAt = now,
        )
        return UseCaseResult.Success(tasks.add(task))
    }

    override fun edit(id: TaskId, version: Long, edit: TaskEdit): UseCaseResult<PlaylistTask> {
        val task = tasks.find(id)!!
        val videoId = YouTubeInput.videoId(edit.video)
            ?: return UseCaseResult.Failure(ErrorCode.INVALID_VIDEO, edit.video)
        val playlistId = YouTubeInput.playlistId(edit.playlist)
            ?: return UseCaseResult.Failure(ErrorCode.INVALID_PLAYLIST, edit.playlist)
        val now = clock.instant()
        val edited = task.copy(
            videoId = videoId,
            playlistId = playlistId,
            dueAt = notBefore(edit.dueAt ?: now, now),
            state = TaskState.OPEN,
            attempts = 0,
            version = task.version + 1,
            changedAt = now,
        )
        tasks.update(edited)
        return UseCaseResult.Success(edited)
    }

    /** A time in the past means due at once (the old service used now + 10 s, analysis/15 5). */
    private fun notBefore(time: Instant, now: Instant): Instant = if (time.isBefore(now)) now else time
}
