package ink.stroh.stfuok.playlistservice.core.port.outbound

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId

/** Outbound port: the tasks of the playlist service. */
interface TaskRepository {
    /** Stores a new task and gives it an id. */
    fun add(task: PlaylistTask): PlaylistTask
    fun update(task: PlaylistTask)
    fun find(id: TaskId): PlaylistTask?
    fun list(): List<PlaylistTask>
    fun delete(id: TaskId)
    fun deleteByChannel(channel: ChannelId)
}
