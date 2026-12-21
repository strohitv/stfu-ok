package ink.stroh.stfuok.playlistservice.core.port.inbound

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput

/** Inbound port: the tasks of the playlist service (DEC Q285-Q287). */
interface TaskPort {
    fun create(input: TaskInput): UseCaseResult<PlaylistTask>
}
