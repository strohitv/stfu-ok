package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import java.time.Instant

/** PS5 P11, test 22: a task with every field the core keeps; times as ISO-8601 UTC, states and codes by name. */
data class TaskJson(
    val id: Long,
    val channel: Long,
    val videoId: String,
    val playlistId: String,
    val dueAt: Instant,
    val state: String,
    val attempts: Int,
    val version: Long,
    val changedAt: Instant,
    val videoTitle: String?,
    val playlistTitle: String?,
    val lastError: TaskErrorJson?,
    val notPublicSince: Instant?,
    val temporaryFailures: Int,
    val failingSince: Instant?,
) {
    companion object {
        fun of(task: PlaylistTask) = TaskJson(
            id = task.id.value,
            channel = task.channel.value,
            videoId = task.videoId,
            playlistId = task.playlistId,
            dueAt = task.dueAt,
            state = task.state.name,
            attempts = task.attempts,
            version = task.version,
            changedAt = task.changedAt,
            videoTitle = task.videoTitle,
            playlistTitle = task.playlistTitle,
            lastError = task.lastError?.let { TaskErrorJson(it.code.name, it.detail) },
            notPublicSince = task.notPublicSince,
            temporaryFailures = task.temporaryFailures,
            failingSince = task.failingSince,
        )
    }
}

data class TaskErrorJson(val code: String, val detail: String)

/** A new task: the video and the playlist as an id or a link; no time means now. */
data class TaskCreateJson(val channel: Long, val video: String, val playlist: String, val dueAt: Instant? = null)

/** A user's change of the task of [version]; it starts again (DEC Q286). */
data class TaskEditJson(val version: Long, val video: String, val playlist: String, val dueAt: Instant? = null)

/** The version of the task a user saw (PS2 P5). */
data class TaskVersionJson(val version: Long)
