package ink.stroh.stfuok.core.port.outbound

import java.time.Instant

/**
 * Outbound port to the external playlist service, which adds a video to a playlist at a given time (ADD 6,
 * analysis/07 3.3 and 3.5, DEC Q52). Design only in version 1: no adapter, no wiring, and the pipeline step that
 * would use it is always skipped. Linking a channel is deliberately missing: the old app handed the OAuth client
 * secret to the service, which ADD 6 forbids; a redesign must let the service authorize itself.
 */
interface PlaylistScheduleService {
    fun isAvailable(): Boolean

    fun listAccounts(): PlaylistServiceResult<List<PlaylistServiceAccount>>

    /** Schedules adding [add] at its time; the result is the task's id. */
    fun scheduleAdd(accountId: Long, add: ScheduledPlaylistAdd): PlaylistServiceResult<Long>

    fun updateScheduledAdd(accountId: Long, taskId: Long, add: ScheduledPlaylistAdd): PlaylistServiceResult<Unit>

    fun cancel(accountId: Long, taskId: Long): PlaylistServiceResult<Unit>

    fun listTasks(accountId: Long, filter: PlaylistTaskFilter = PlaylistTaskFilter()): PlaylistServiceResult<List<PlaylistTask>>
}

/** A channel the service holds its own authorization for. */
data class PlaylistServiceAccount(val id: Long, val title: String, val channelId: String)

/** Titles are optional: the service can load them itself. */
data class ScheduledPlaylistAdd(
    val videoId: String,
    val playlistId: String,
    val addAt: Instant,
    val videoTitle: String? = null,
    val playlistTitle: String? = null,
)

enum class PlaylistTaskState { OPEN, DONE, FAILED }

data class PlaylistTask(
    val id: Long,
    val add: ScheduledPlaylistAdd,
    val state: PlaylistTaskState,
    val attemptCount: Int,
)

/** Every set field narrows the result. */
data class PlaylistTaskFilter(
    val ids: Set<Long> = emptySet(),
    val addAtAfter: Instant? = null,
    val addAtBefore: Instant? = null,
    val states: Set<PlaylistTaskState> = emptySet(),
    val playlistId: String? = null,
    val videoId: String? = null,
)

sealed interface PlaylistServiceResult<out T> {
    data class Done<out T>(val value: T) : PlaylistServiceResult<T>

    /** [reason] is for the log; never contains the service password. */
    data class Failed(val reason: String) : PlaylistServiceResult<Nothing>
}
