package ink.stroh.stfuok.core.port.outbound

import java.time.Instant

/**
 * Outbound port to the playlist service (DEC Q281, Q288, PS8 P1): its tasks add an uploaded video to a playlist once
 * the video is public. The adapter uses the stored connection (PS7b); without one every call is [PlaylistTaskResult.NotSetUp].
 */
interface PlaylistTaskPort {
    /** The service's channel linked to the YouTube channel [youTubeChannelId], or null when it is not linked (Q281). */
    fun channelOf(youTubeChannelId: String): PlaylistTaskResult<Long?>

    /** A task for [videoId] in [playlistId], due at [dueAt] (null: now); answers the task id. */
    fun create(channel: Long, videoId: String, playlistId: String, dueAt: Instant?): PlaylistTaskResult<Long>

    fun update(taskId: Long, videoId: String, playlistId: String, dueAt: Instant?): PlaylistTaskResult<Unit>

    fun delete(taskId: Long): PlaylistTaskResult<Unit>

    /** Whether the service already added the video (the task is done), and to which playlist. */
    fun state(taskId: Long): PlaylistTaskResult<PlaylistTaskState>
}

data class PlaylistTaskState(val done: Boolean, val playlistId: String)

sealed interface PlaylistTaskResult<out T> {
    data class Done<out T>(val value: T) : PlaylistTaskResult<T>

    /** stfu-ok has no connection to a playlist service (PS7b). */
    data object NotSetUp : PlaylistTaskResult<Nothing>

    /** Unreachable, quota, YouTube unavailable: worth another attempt. [reason] is for the log. */
    data class TemporaryFailure(val reason: String) : PlaylistTaskResult<Nothing>

    /** The service refused the call with its error [code] (for example TASK_NOT_FOUND). */
    data class Refused(val code: String) : PlaylistTaskResult<Nothing>
}
