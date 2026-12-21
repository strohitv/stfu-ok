package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.application.TaskService
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskError
import ink.stroh.stfuok.playlistservice.core.domain.TaskErrorCode
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.inbound.ErrorCode
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS2 tests 10-17: creating, editing, deleting and listing tasks (DEC Q285, Q286, PS2 P4, P5). */
class TaskServiceTest {

    private val clock = MutableClock()
    private val channels = InMemoryChannelRepository()
    private val tasks = InMemoryTaskRepository()
    private val service = TaskService(channels, tasks, clock) {}
    private val channel = channels.add("Strohi", "UC-1")
    private val video = "dQw4w9WgXcQ"
    private val playlist = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"

    @Test
    fun aNewTaskIsOpenWithoutAttemptsInVersionOneAndDueAtItsTimeOrNow() {
        val later = clock.instant().plus(Duration.ofHours(3))

        val planned = (service.create(TaskInput(channel.id, "https://youtu.be/$video", playlist, later)) as UseCaseResult.Success).value
        val now = (service.create(TaskInput(channel.id, video, playlist)) as UseCaseResult.Success).value
        val past = (service.create(TaskInput(channel.id, video, playlist, clock.instant().minusSeconds(60))) as UseCaseResult.Success).value

        assertEquals(PlaylistTask(planned.id, channel.id, video, playlist, later, changedAt = clock.instant()), planned)
        assertEquals(TaskState.OPEN, planned.state)
        assertEquals(0, planned.attempts)
        assertEquals(1, planned.version)
        assertEquals(clock.instant(), now.dueAt)
        assertEquals(clock.instant(), past.dueAt)
        assertEquals(listOf(planned, now, past), tasks.list())
    }

    @Test
    fun aTaskNeedsALinkedChannelAVideoAndAPlaylist() {
        assertEquals(UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "99"), service.create(TaskInput(ChannelId(99), video, playlist)))
        assertEquals(UseCaseResult.Failure(ErrorCode.INVALID_VIDEO, "no video"), service.create(TaskInput(channel.id, "no video", playlist)))
        assertEquals(UseCaseResult.Failure(ErrorCode.INVALID_PLAYLIST, video), service.create(TaskInput(channel.id, video, video)))
        assertEquals(emptyList(), tasks.list())
    }

    @Test
    fun anEditReplacesVideoPlaylistAndTimeAndStartsAgainInTheNextVersion() {
        val task = created()
        tasks.update(task.copy(state = TaskState.FAILED, attempts = 3))
        clock.advance(Duration.ofMinutes(10))
        val otherVideo = "aaaaaaaaaaa"
        val otherPlaylist = "PL-other-playlist"
        val time = clock.instant().plus(Duration.ofDays(1))

        val edited = service.edit(task.id, task.version, TaskEdit("https://www.youtube.com/watch?v=$otherVideo", otherPlaylist, time))

        val expected = task.copy(videoId = otherVideo, playlistId = otherPlaylist, dueAt = time, version = 2, changedAt = clock.instant())
        assertEquals(UseCaseResult.Success(expected), edited)
        assertEquals(expected, tasks.find(task.id))
    }

    @Test
    fun tryingAgainMakesAFinishedTaskOpenWithoutAttemptsAndDueNow() {
        for (state in listOf(TaskState.FAILED, TaskState.DONE)) {
            val task = created().copy(dueAt = clock.instant().plus(Duration.ofDays(2)), state = state, attempts = 13)
            tasks.update(task)
            clock.advance(Duration.ofMinutes(1))

            val retried = service.retry(task.id, task.version)

            val expected = task.copy(dueAt = clock.instant(), state = TaskState.OPEN, attempts = 0, version = 2, changedAt = clock.instant())
            assertEquals(UseCaseResult.Success(expected), retried)
            assertEquals(expected, tasks.find(task.id))
        }
    }

    @Test
    fun changesBasedOnAnOlderVersionConflictAndUnknownTasksAreNotFound() {
        val task = created()
        val current = (service.retry(task.id, task.version) as UseCaseResult.Success).value
        val edit = TaskEdit(video, playlist)

        assertEquals(UseCaseResult.Failure(ErrorCode.VERSION_CONFLICT, "1"), service.edit(task.id, 1, edit))
        assertEquals(UseCaseResult.Failure(ErrorCode.VERSION_CONFLICT, "1"), service.retry(task.id, 1))
        assertEquals(current, tasks.find(task.id))
        assertEquals(UseCaseResult.Failure(ErrorCode.TASK_NOT_FOUND, "99"), service.edit(TaskId(99), 1, edit))
        assertEquals(UseCaseResult.Failure(ErrorCode.TASK_NOT_FOUND, "99"), service.retry(TaskId(99), 1))
    }

    @Test
    fun aTaskIsDeletedInItsCurrentVersionAndAllTasksOfAChannelAtOnce() {
        val first = created()
        val second = created()
        val other = channels.add("Other", "UC-2")
        val foreign = (service.create(TaskInput(other.id, video, playlist)) as UseCaseResult.Success).value

        assertEquals(UseCaseResult.Failure(ErrorCode.VERSION_CONFLICT, "7"), service.delete(first.id, 7))
        assertEquals(UseCaseResult.Success(Unit), service.delete(first.id, first.version))
        assertEquals(listOf(second, foreign), tasks.list())
        assertEquals(UseCaseResult.Failure(ErrorCode.TASK_NOT_FOUND, "${first.id.value}"), service.delete(first.id, first.version))

        assertEquals(UseCaseResult.Success(Unit), service.deleteAll(channel.id))
        assertEquals(listOf(foreign), tasks.list())
        assertEquals(UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "99"), service.deleteAll(ChannelId(99)))
    }

    @Test
    fun withoutFilterEveryTaskIsListedOldestTimeFirst() {
        val late = created(Duration.ofHours(5)).copy(state = TaskState.DONE).also { tasks.update(it) }
        val early = created(Duration.ofHours(1)).copy(state = TaskState.FAILED).also { tasks.update(it) }
        val middle = created(Duration.ofHours(3))

        assertEquals(UseCaseResult.Success(listOf(early, middle, late)), service.list(TaskFilter()))
    }

    @Test
    fun everySetFilterNarrowsTheList() {
        val other = channels.add("Other", "UC-2")
        val a = created(Duration.ofHours(1)).copy(videoTitle = "Minecraft #12", playlistTitle = "Let's Play").also { tasks.update(it) }
        val b = created(Duration.ofHours(2)).copy(state = TaskState.FAILED, playlistTitle = "SHORTS").also { tasks.update(it) }
        val c = (service.create(TaskInput(other.id, video, playlist, clock.instant().plus(Duration.ofHours(3)))) as UseCaseResult.Success).value
        val before = clock.instant()
        clock.advance(Duration.ofMinutes(5))
        val d = created(Duration.ofHours(4)).copy(state = TaskState.DONE, changedAt = clock.instant()).also { tasks.update(it) }

        fun listed(filter: TaskFilter) = (service.list(filter) as UseCaseResult.Success).value
        assertEquals(listOf(c), listed(TaskFilter(channel = other.id)))
        assertEquals(listOf(b, d), listed(TaskFilter(states = setOf(TaskState.FAILED, TaskState.DONE))))
        assertEquals(listOf(a), listed(TaskFilter(text = "minecraft")))
        assertEquals(listOf(a, b), listed(TaskFilter(text = "s")))
        assertEquals(listOf(b, c), listed(TaskFilter(from = b.dueAt, to = c.dueAt)))
        assertEquals(listOf(a, d), listed(TaskFilter(ids = setOf(d.id, a.id))))
        assertEquals(listOf(d), listed(TaskFilter(changedAfter = before)))
        assertEquals(listOf(b), listed(TaskFilter(channel = channel.id, states = setOf(TaskState.FAILED), text = "short")))
    }

    @Test
    fun startingATaskAgainForgetsItsLastErrorAndTheDaysItWasNotPublic() {
        val error = TaskError(TaskErrorCode.NOT_PUBLISHED, "not public")
        val first = created().copy(state = TaskState.FAILED, lastError = error, notPublicSince = clock.instant()).also { tasks.update(it) }
        val second = created().copy(state = TaskState.FAILED, lastError = error, notPublicSince = clock.instant()).also { tasks.update(it) }

        val edited = (service.edit(first.id, first.version, TaskEdit(video, playlist)) as UseCaseResult.Success).value
        val retried = (service.retry(second.id, second.version) as UseCaseResult.Success).value

        for (task in listOf(edited, retried)) {
            assertEquals(null, task.lastError)
            assertEquals(null, task.notPublicSince)
        }
    }

    private fun created(after: Duration): PlaylistTask =
        (service.create(TaskInput(channel.id, video, playlist, clock.instant().plus(after))) as UseCaseResult.Success).value

    private fun created(): PlaylistTask =
        (service.create(TaskInput(channel.id, video, playlist)) as UseCaseResult.Success).value
}
