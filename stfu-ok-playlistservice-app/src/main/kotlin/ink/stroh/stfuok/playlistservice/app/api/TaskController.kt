package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskVersionJson
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import org.springframework.http.HttpStatus
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** PS5 P11: the tasks of the service (DEC Q285-Q287). */
@RestController
class TaskController(private val tasks: TaskPort) {

    /** The TaskFilter fields as query parameters; state and id may repeat (DEC Q287). */
    @GetMapping("${Api.BASE}/tasks")
    fun list(
        @RequestParam channel: Long?,
        @RequestParam state: List<TaskState>?,
        @RequestParam text: String?,
        @RequestParam from: Instant?,
        @RequestParam to: Instant?,
        @RequestParam id: List<Long>?,
        @RequestParam changedAfter: Instant?,
    ) = ApiResults.answer(
        tasks.list(
            TaskFilter(
                channel = channel?.let(::ChannelId),
                states = state.orEmpty().toSet(),
                text = text,
                from = from,
                to = to,
                ids = id.orEmpty().map(::TaskId).toSet(),
                changedAfter = changedAfter,
            ),
        ),
    ) { list -> list.map(PlaylistTask::toJson) }

    @PutMapping("${Api.BASE}/tasks/{id}")
    fun edit(@PathVariable id: Long, @RequestBody edit: TaskEditJson) =
        ApiResults.answer(tasks.edit(TaskId(id), edit.version, TaskEdit(edit.video, edit.playlist, edit.dueAt)), json = PlaylistTask::toJson)

    /** "Erneut versuchen" (DEC Q286). */
    @PostMapping("${Api.BASE}/tasks/{id}/retry")
    fun retry(@PathVariable id: Long, @RequestBody retry: TaskVersionJson) =
        ApiResults.answer(tasks.retry(TaskId(id), retry.version), json = PlaylistTask::toJson)

    @DeleteMapping("${Api.BASE}/tasks/{id}")
    fun delete(@PathVariable id: Long, @RequestParam version: Long) = ApiResults.empty(tasks.delete(TaskId(id), version))

    /** "Alle löschen" (DEC Q285). */
    @DeleteMapping("${Api.BASE}/channels/{channel}/tasks")
    fun deleteAll(@PathVariable channel: Long) = ApiResults.empty(tasks.deleteAll(ChannelId(channel)))

    @PostMapping("${Api.BASE}/tasks")
    fun create(@RequestBody task: TaskCreateJson) =
        ApiResults.answer(tasks.create(TaskInput(ChannelId(task.channel), task.video, task.playlist, task.dueAt)), HttpStatus.CREATED, PlaylistTask::toJson)
}
