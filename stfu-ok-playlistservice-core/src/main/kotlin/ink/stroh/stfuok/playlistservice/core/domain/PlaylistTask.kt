package ink.stroh.stfuok.playlistservice.core.domain

import java.time.Instant

/** Id of a task; [NEW] until the repository stored it. */
@JvmInline
value class TaskId(val value: Long) {
    companion object {
        val NEW = TaskId(0)
    }
}

enum class TaskState { OPEN, DONE, FAILED }

/**
 * Adds [videoId] to [playlistId] of [channel] once the video is public (DEC Q282). [dueAt] is when it runs next,
 * [version] rises with every change by a user (PS2 P5), [changedAt] with every change at all (PS2 P4).
 */
data class PlaylistTask(
    val id: TaskId,
    val channel: ChannelId,
    val videoId: String,
    val playlistId: String,
    val dueAt: Instant,
    val state: TaskState = TaskState.OPEN,
    val attempts: Int = 0,
    val version: Long = 1,
    val changedAt: Instant,
    val videoTitle: String? = null,
    val playlistTitle: String? = null,
    val lastError: TaskError? = null,
    val notPublicSince: Instant? = null,
    val temporaryFailures: Int = 0,
    val failingSince: Instant? = null,
) {
    /** A user starts the task again (edit, "Erneut versuchen"): Open, nothing left of earlier runs (DEC Q286). */
    fun startedAgain(dueAt: Instant, now: Instant): PlaylistTask = copy(
        dueAt = dueAt,
        state = TaskState.OPEN,
        attempts = 0,
        version = version + 1,
        changedAt = now,
        lastError = null,
        notPublicSince = null,
        temporaryFailures = 0,
        failingSince = null,
    )
}

/** Why the last run did not finish the task: a stable [code] the window translates, and a [detail] for the log. */
data class TaskError(val code: TaskErrorCode, val detail: String)

/** Stable codes of [TaskError]: never rename. */
enum class TaskErrorCode {
    NOT_PUBLISHED,
    VIDEO_NOT_FOUND,
    PLAYLIST_NOT_FOUND,
    YOUTUBE_UNAVAILABLE,
    QUOTA_EXCEEDED,
    YOUTUBE_REFUSED,
    SIGN_IN_REQUIRED,
}

/** What a user gives for a new task: the video and playlist as an id or a link (PS2 P8); no time means now. */
data class TaskInput(
    val channel: ChannelId,
    val video: String,
    val playlist: String,
    val dueAt: Instant? = null,
)

/** A user's change of a task: video, playlist and time as for a new task (DEC Q286). */
data class TaskEdit(
    val video: String,
    val playlist: String,
    val dueAt: Instant? = null,
)
