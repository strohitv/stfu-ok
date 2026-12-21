package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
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
    private val dueTasks: DueTasks,
) : TaskPort {

    override fun create(input: TaskInput): UseCaseResult<PlaylistTask> {
        if (channels.find(input.channel) == null) {
            return UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${input.channel.value}")
        }
        val now = clock.instant()
        val target = when (val read = read(input.video, input.playlist, input.dueAt, now)) {
            is UseCaseResult.Success -> read.value
            is UseCaseResult.Failure -> return read
        }
        val task = PlaylistTask(TaskId.NEW, input.channel, target.videoId, target.playlistId, target.dueAt, changedAt = now)
        return UseCaseResult.Success(tasks.add(task).also { dueTasks.changed() })
    }

    override fun edit(id: TaskId, version: Long, edit: TaskEdit): UseCaseResult<PlaylistTask> {
        val task = when (val found = current(id, version)) {
            is UseCaseResult.Success -> found.value
            is UseCaseResult.Failure -> return found
        }
        val now = clock.instant()
        val target = when (val read = read(edit.video, edit.playlist, edit.dueAt, now)) {
            is UseCaseResult.Success -> read.value
            is UseCaseResult.Failure -> return read
        }
        val edited = task.copy(
            videoId = target.videoId,
            playlistId = target.playlistId,
            dueAt = target.dueAt,
            state = TaskState.OPEN,
            attempts = 0,
            version = task.version + 1,
            changedAt = now,
        )
        tasks.update(edited)
        dueTasks.changed()
        return UseCaseResult.Success(edited)
    }

    override fun retry(id: TaskId, version: Long): UseCaseResult<PlaylistTask> {
        val task = when (val found = current(id, version)) {
            is UseCaseResult.Success -> found.value
            is UseCaseResult.Failure -> return found
        }
        val now = clock.instant()
        val retried = task.copy(dueAt = now, state = TaskState.OPEN, attempts = 0, version = task.version + 1, changedAt = now)
        tasks.update(retried)
        dueTasks.changed()
        return UseCaseResult.Success(retried)
    }

    override fun delete(id: TaskId, version: Long): UseCaseResult<Unit> {
        val task = when (val found = current(id, version)) {
            is UseCaseResult.Success -> found.value
            is UseCaseResult.Failure -> return found
        }
        tasks.delete(task.id)
        dueTasks.changed()
        return UseCaseResult.Success(Unit)
    }

    override fun deleteAll(channel: ChannelId): UseCaseResult<Unit> {
        if (channels.find(channel) == null) return UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${channel.value}")
        tasks.deleteByChannel(channel)
        dueTasks.changed()
        return UseCaseResult.Success(Unit)
    }

    override fun list(filter: TaskFilter): UseCaseResult<List<PlaylistTask>> =
        UseCaseResult.Success(tasks.list().filter(filter::matches).sortedWith(compareBy({ it.dueAt }, { it.id.value })))

    /** The task [id] if a user's change based on [version] may change it (PS2 P5). */
    private fun current(id: TaskId, version: Long): UseCaseResult<PlaylistTask> {
        val task = tasks.find(id) ?: return UseCaseResult.Failure(ErrorCode.TASK_NOT_FOUND, "${id.value}")
        if (task.version != version) return UseCaseResult.Failure(ErrorCode.VERSION_CONFLICT, "$version")
        return UseCaseResult.Success(task)
    }

    /** What a task adds where and when, read from the user's input. */
    private class Target(val videoId: String, val playlistId: String, val dueAt: Instant)

    private fun read(video: String, playlist: String, dueAt: Instant?, now: Instant): UseCaseResult<Target> {
        val videoId = YouTubeInput.videoId(video) ?: return UseCaseResult.Failure(ErrorCode.INVALID_VIDEO, video)
        val playlistId = YouTubeInput.playlistId(playlist)
            ?: return UseCaseResult.Failure(ErrorCode.INVALID_PLAYLIST, playlist)
        return UseCaseResult.Success(Target(videoId, playlistId, notBefore(dueAt ?: now, now)))
    }

    /** A time in the past means due at once (the old service used now + 10 s, analysis/15 5). */
    private fun notBefore(time: Instant, now: Instant): Instant = if (time.isBefore(now)) now else time
}
