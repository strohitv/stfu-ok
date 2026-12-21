package ink.stroh.stfuok.playlistservice.core.port.inbound

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput

/** Inbound port: the tasks of the playlist service (DEC Q285-Q287). */
interface TaskPort {
    fun create(input: TaskInput): UseCaseResult<PlaylistTask>

    /** Changes the task of [version]; it starts again: Open, no attempts (DEC Q286). */
    fun edit(id: TaskId, version: Long, edit: TaskEdit): UseCaseResult<PlaylistTask>
}
