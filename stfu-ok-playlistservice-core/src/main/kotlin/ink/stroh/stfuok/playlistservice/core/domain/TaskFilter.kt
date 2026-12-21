package ink.stroh.stfuok.playlistservice.core.domain

import java.time.Instant

/**
 * Which tasks a list shows; every set field narrows it (DEC Q287). [text] is searched in the video and playlist
 * titles, any case; [from] and [to] bound the time, both included; [changedAfter] lets clients notice new failures
 * (PS2 P4). The result is sorted by time, oldest first.
 */
data class TaskFilter(
    val channel: ChannelId? = null,
    val states: Set<TaskState> = emptySet(),
    val text: String? = null,
    val from: Instant? = null,
    val to: Instant? = null,
    val ids: Set<TaskId> = emptySet(),
    val changedAfter: Instant? = null,
) {
    fun matches(task: PlaylistTask): Boolean =
        (channel == null || task.channel == channel) &&
            (states.isEmpty() || task.state in states) &&
            (text == null || listOfNotNull(task.videoTitle, task.playlistTitle).any { it.contains(text, ignoreCase = true) }) &&
            (from == null || !task.dueAt.isBefore(from)) &&
            (to == null || !task.dueAt.isAfter(to)) &&
            (ids.isEmpty() || task.id in ids) &&
            (changedAfter == null || task.changedAt.isAfter(changedAfter))
}
