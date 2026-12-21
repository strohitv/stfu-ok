package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskError
import ink.stroh.stfuok.playlistservice.core.domain.TaskErrorCode
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Contract every [TaskRepository] implementation must fulfil (PS2 test 36; the real ones follow in PS3). */
abstract class TaskRepositoryContract {

    protected abstract fun createRepository(): TaskRepository

    /** A channel the tasks may belong to (a database checks the reference). */
    protected abstract fun createChannel(youTubeChannelId: String): ChannelId

    private val time = Instant.parse("2026-03-01T12:00:00Z")

    private fun task(channel: ChannelId, video: String = "dQw4w9WgXcQ") =
        PlaylistTask(TaskId.NEW, channel, video, "PL-playlist-1", time, changedAt = time)

    @Test
    fun anAddedTaskGetsAnIdAndKeepsEveryField() {
        val repository = createRepository()
        val channel = createChannel("UC-1")

        val first = repository.add(task(channel))
        val second = repository.add(task(channel))

        assertNotEquals(first.id, second.id)
        assertNotEquals(TaskId.NEW, first.id)
        assertEquals(task(channel).copy(id = first.id), first)
        assertEquals(first, repository.find(first.id))
        assertNull(repository.find(TaskId(-1)))
    }

    @Test
    fun anUpdateKeepsEveryFieldOfTheTask() {
        val repository = createRepository()
        val stored = repository.add(task(createChannel("UC-1")))
        val changed = stored.copy(
            videoId = "aaaaaaaaaaa",
            playlistId = "PL-playlist-2",
            dueAt = time.plusSeconds(3600),
            state = TaskState.FAILED,
            attempts = 7,
            version = 4,
            changedAt = time.plusSeconds(60),
            videoTitle = "Minecraft #12",
            playlistTitle = "Let's Play",
            lastError = TaskError(TaskErrorCode.YOUTUBE_UNAVAILABLE, "HTTP 503"),
            notPublicSince = time.minusSeconds(86_400),
            temporaryFailures = 3,
            failingSince = time.minusSeconds(600),
        )

        repository.update(changed)

        assertEquals(changed, repository.find(stored.id))
    }

    @Test
    fun tasksAreListedInTheOrderTheyWereAdded() {
        val repository = createRepository()
        val channel = createChannel("UC-1")
        val first = repository.add(task(channel, "bbbbbbbbbbb"))
        val second = repository.add(task(channel, "aaaaaaaaaaa"))

        assertEquals(listOf(first, second), repository.list())
    }

    @Test
    fun aTaskIsDeletedAloneOrWithEveryTaskOfItsChannel() {
        val repository = createRepository()
        val channel = createChannel("UC-1")
        val other = createChannel("UC-2")
        val first = repository.add(task(channel))
        val second = repository.add(task(channel))
        val kept = repository.add(task(other))

        repository.delete(first.id)
        assertEquals(listOf(second, kept), repository.list())

        repository.deleteByChannel(channel)
        assertEquals(listOf(kept), repository.list())
    }
}
