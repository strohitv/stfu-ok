package ink.stroh.stfuok.playlistservice.core.port.inbound

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput

/** Inbound port: the tasks of the playlist service (DEC Q285-Q287). */
interface TaskPort {
    fun create(input: TaskInput): UseCaseResult<PlaylistTask>

    /** Changes the task of [version]; it starts again: Open, no attempts (DEC Q286). */
    fun edit(id: TaskId, version: Long, edit: TaskEdit): UseCaseResult<PlaylistTask>

    /** "Erneut versuchen": the task of [version] is Open again, without attempts, due now (DEC Q286). */
    fun retry(id: TaskId, version: Long): UseCaseResult<PlaylistTask>

    /** Deletes the task of [version]. */
    fun delete(id: TaskId, version: Long): UseCaseResult<Unit>

    /** "Alle löschen": deletes every task of [channel] (DEC Q285). */
    fun deleteAll(channel: ChannelId): UseCaseResult<Unit>

    /** The tasks [filter] lets through, oldest time first; Done and Failed stay until deleted (DEC Q285). */
    fun list(filter: TaskFilter): UseCaseResult<List<PlaylistTask>>
}
