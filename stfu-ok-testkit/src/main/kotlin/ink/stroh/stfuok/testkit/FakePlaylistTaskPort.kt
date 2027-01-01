package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskState
import java.time.Instant

/** The playlist service as the upload step sees it (PS8 P1): linked channels and tasks in maps; switches for failures. */
class FakePlaylistTaskPort : PlaylistTaskPort {
    data class Task(val channel: Long, val videoId: String, val playlistId: String, val dueAt: Instant?, val done: Boolean = false)

    private val channels = mutableMapOf<String, Long>()
    val tasks = linkedMapOf<Long, Task>()
    private var nextId = 1L

    /** False: no connection to a service (PS7b). */
    var setUp = true

    /** The next call fails with this answer. */
    var failNext: PlaylistTaskResult<Nothing>? = null

    /** Every call, in order. */
    val calls = mutableListOf<String>()

    fun link(youTubeChannelId: String): Long = channels.getOrPut(youTubeChannelId) { channels.size + 1L }

    /** The service added the video of [taskId]. */
    fun finish(taskId: Long) {
        tasks[taskId] = tasks.getValue(taskId).copy(done = true)
    }

    private fun <T> answer(call: String, result: () -> PlaylistTaskResult<T>): PlaylistTaskResult<T> {
        calls += call
        if (!setUp) return PlaylistTaskResult.NotSetUp
        failNext?.let { failure -> failNext = null; return failure }
        return result()
    }

    override fun channelOf(youTubeChannelId: String) = answer("channelOf $youTubeChannelId") { PlaylistTaskResult.Done(channels[youTubeChannelId]) }

    override fun create(channel: Long, videoId: String, playlistId: String, dueAt: Instant?) = answer("create $videoId $playlistId $dueAt") {
        val id = nextId++
        tasks[id] = Task(channel, videoId, playlistId, dueAt)
        PlaylistTaskResult.Done(id)
    }

    override fun update(taskId: Long, videoId: String, playlistId: String, dueAt: Instant?) = answer("update $taskId $playlistId $dueAt") {
        val task = tasks[taskId] ?: return@answer PlaylistTaskResult.Refused("TASK_NOT_FOUND")
        tasks[taskId] = task.copy(videoId = videoId, playlistId = playlistId, dueAt = dueAt)
        PlaylistTaskResult.Done(Unit)
    }

    override fun delete(taskId: Long) = answer("delete $taskId") {
        if (tasks.remove(taskId) == null) PlaylistTaskResult.Refused("TASK_NOT_FOUND") else PlaylistTaskResult.Done(Unit)
    }

    override fun state(taskId: Long) = answer("state $taskId") {
        tasks[taskId]?.let { PlaylistTaskResult.Done(PlaylistTaskState(it.done, it.playlistId)) } ?: PlaylistTaskResult.Refused("TASK_NOT_FOUND")
    }
}
