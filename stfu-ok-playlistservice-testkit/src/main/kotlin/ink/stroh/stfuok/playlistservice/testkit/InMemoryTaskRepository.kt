package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository

/** Task repository in memory; ids count up from 1. */
class InMemoryTaskRepository : TaskRepository {

    private val tasks = linkedMapOf<TaskId, PlaylistTask>()
    private var nextId = 1L

    override fun add(task: PlaylistTask): PlaylistTask {
        val stored = task.copy(id = TaskId(nextId++))
        tasks[stored.id] = stored
        return stored
    }

    override fun update(task: PlaylistTask) {
        check(task.id in tasks) { "unknown task ${task.id}" }
        tasks[task.id] = task
    }

    override fun find(id: TaskId): PlaylistTask? = tasks[id]

    override fun list(): List<PlaylistTask> = tasks.values.toList()

    override fun delete(id: TaskId) {
        tasks.remove(id)
    }

    override fun deleteByChannel(channel: ChannelId) {
        tasks.values.removeIf { it.channel == channel }
    }
}
