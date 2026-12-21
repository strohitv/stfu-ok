package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.application.TaskEngine
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.application.TaskService
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskError
import ink.stroh.stfuok.playlistservice.core.domain.TaskErrorCode
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS2 tests 18-35: running due tasks, errors and scheduling (DEC Q282-Q284, Q300, PS2 P3, P9). */
class TaskEngineTest {

    private val clock = MutableClock()
    private val scheduler = ManualScheduler(clock)
    private val channels = InMemoryChannelRepository()
    private val tasks = InMemoryTaskRepository()
    private val youTube = FakeYouTube()
    private val engine = TaskEngine(tasks, channels, youTube, scheduler, clock, FixedRandom(17))
    private val service = TaskService(channels, tasks, clock, engine)
    private val channelService = ChannelService(youTube, channels, InMemoryTokenStore(), tasks, engine)
    private val channel = channels.add("Strohi", "UC-1")
    private val video = "dQw4w9WgXcQ"
    private val playlist = "PL-lets-play-1"

    init {
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Minecraft #12", Privacy.PUBLIC, null))
        youTube.playlistsById[playlist] = YouTubeResult.Ok(PlaylistInfo(playlist, "Let's Play"))
    }

    @Test
    fun aTaskRunsWhenItIsDueAndNotOnAnOutdatedSchedule() {
        val task = create(Duration.ofHours(1))
        val edited = create(Duration.ofHours(1)).let { service.edit(it.id, it.version, TaskEdit(video, playlist, at(Duration.ofHours(3)))) }
        val deleted = create(Duration.ofHours(1)).also { service.delete(it.id, it.version) }

        scheduler.advance(Duration.ofMinutes(59))
        assertEquals(emptyList(), youTube.adds)

        scheduler.advance(Duration.ofMinutes(1))
        assertEquals(listOf(playlist to video), youTube.adds)
        assertEquals(TaskState.DONE, tasks.find(task.id)?.state)
        assertEquals(TaskState.OPEN, tasks.find((edited as UseCaseResult.Success).value.id)?.state)
        assertEquals(null, tasks.find(deleted.id))
    }

    @Test
    fun everyRunCountsAnAttemptAndRefreshesTheTitles() {
        val task = create(Duration.ofMinutes(1))

        scheduler.advance(Duration.ofMinutes(1))

        val ran = tasks.find(task.id)!!
        assertEquals(1, ran.attempts)
        assertEquals("Minecraft #12", ran.videoTitle)
        assertEquals("Let's Play", ran.playlistTitle)
        assertEquals(clock.instant(), ran.changedAt)
    }

    @Test
    fun aPublicVideoIsAddedUnlessThePlaylistAlreadyHoldsIt() {
        youTube.contents[playlist] = mutableListOf(video)
        val task = create(Duration.ofMinutes(1))

        scheduler.advance(Duration.ofMinutes(1))

        assertEquals(emptyList(), youTube.adds)
        assertEquals(TaskState.DONE, tasks.find(task.id)?.state)
    }

    @Test
    fun aPrivateVideoWithAFuturePublicationTimeIsDueTenSecondsAfterIt() {
        val publishAt = at(Duration.ofDays(2))
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Minecraft #12", Privacy.PRIVATE, publishAt))
        val task = create(Duration.ofMinutes(1))

        scheduler.advance(Duration.ofMinutes(1))

        assertEquals(emptyList(), youTube.adds)
        assertEquals(TaskState.OPEN, tasks.find(task.id)?.state)
        assertEquals(publishAt.plusSeconds(10), tasks.find(task.id)?.dueAt)

        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Minecraft #12", Privacy.PUBLIC, publishAt))
        scheduler.advance(Duration.between(clock.instant(), publishAt.plusSeconds(10)))
        assertEquals(listOf(playlist to video), youTube.adds)
        assertEquals(TaskState.DONE, tasks.find(task.id)?.state)
    }

    @Test
    fun aVideoThatIsNotPublicWithoutAFutureTimeIsCheckedAgainInAnHour() {
        val waiting = listOf(
            VideoInfo("Unlisted", Privacy.UNLISTED, null),
            VideoInfo("Private", Privacy.PRIVATE, null),
            VideoInfo("Late", Privacy.PRIVATE, at(Duration.ofMinutes(-5))),
        )
        for (info in waiting) {
            youTube.videos[video] = YouTubeResult.Ok(info)
            val task = create(Duration.ofMinutes(1))

            scheduler.advance(Duration.ofMinutes(1))

            assertEquals(emptyList(), youTube.adds, info.title)
            assertEquals(TaskState.OPEN, tasks.find(task.id)?.state, info.title)
            assertEquals(at(Duration.ofHours(1)), tasks.find(task.id)?.dueAt, info.title)
            service.delete(task.id, task.version)
        }
    }

    @Test
    fun aVideoNotPublicForThirtyDaysInARowFailsAndAFuturePublicationTimeStartsTheDaysAgain() {
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Private", Privacy.PRIVATE, null))
        val task = create(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofDays(10))
        val publishAt = at(Duration.ofDays(5))
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Private", Privacy.PRIVATE, publishAt))
        scheduler.advance(Duration.ofHours(1))
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Private", Privacy.PRIVATE, null))
        scheduler.advance(Duration.between(clock.instant(), publishAt.plusSeconds(10)))
        val since = clock.instant()

        scheduler.advance(Duration.ofDays(30).minusHours(1))
        assertEquals(TaskState.OPEN, tasks.find(task.id)?.state)

        scheduler.advance(Duration.ofHours(1))
        val failed = tasks.find(task.id)!!
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskError(TaskErrorCode.NOT_PUBLISHED, "not public since $since"), failed.lastError)
        assertEquals(emptyList(), youTube.adds)
        assertEquals(0, scheduler.pendingTasks)
    }

    @Test
    fun aMissingVideoOrPlaylistFailsTheTaskAtOnce() {
        youTube.videos["gone0000000"] = YouTubeResult.Ok(null)
        youTube.playlistsById["PL-gone-playlist"] = YouTubeResult.Ok(null)
        val noVideo = (service.create(TaskInput(channel.id, "gone0000000", playlist, at(Duration.ofMinutes(1)))) as UseCaseResult.Success).value
        val noPlaylist = (service.create(TaskInput(channel.id, video, "PL-gone-playlist", at(Duration.ofMinutes(1)))) as UseCaseResult.Success).value

        scheduler.advance(Duration.ofMinutes(1))

        assertEquals(TaskState.FAILED, tasks.find(noVideo.id)?.state)
        assertEquals(TaskError(TaskErrorCode.VIDEO_NOT_FOUND, "gone0000000"), tasks.find(noVideo.id)?.lastError)
        assertEquals(TaskState.FAILED, tasks.find(noPlaylist.id)?.state)
        assertEquals(TaskError(TaskErrorCode.PLAYLIST_NOT_FOUND, "PL-gone-playlist"), tasks.find(noPlaylist.id)?.lastError)
        assertEquals(emptyList(), youTube.adds)
    }

    @Test
    fun aTemporaryErrorIsRetriedAfterOneFiveFifteenAndSixtyMinutesThenHourly() {
        youTube.outage = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "HTTP 503")
        val task = create(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofMinutes(1))

        val waits = mutableListOf<Long>()
        repeat(6) {
            val current = tasks.find(task.id)!!
            assertEquals(TaskState.OPEN, current.state)
            assertEquals(TaskError(TaskErrorCode.YOUTUBE_UNAVAILABLE, "HTTP 503"), current.lastError)
            waits += Duration.between(clock.instant(), current.dueAt).toMinutes()
            scheduler.advance(Duration.between(clock.instant(), current.dueAt))
        }

        assertEquals(listOf(1L, 5, 15, 60, 60, 60), waits)
    }

    @Test
    fun sevenDaysOfTemporaryErrorsInARowFailTheTaskAndAnAnswerInBetweenStartsThemAgain() {
        val outage = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "timeout")
        youTube.outage = outage
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Private", Privacy.PRIVATE, null))
        val task = create(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofDays(6))
        youTube.outage = null
        scheduler.advance(Duration.between(clock.instant(), tasks.find(task.id)!!.dueAt))
        youTube.outage = outage
        scheduler.advance(Duration.ofHours(1))
        val firstError = clock.instant()

        scheduler.advance(Duration.ofDays(7).minusMinutes(1))
        assertEquals(TaskState.OPEN, tasks.find(task.id)?.state)

        scheduler.advance(Duration.ofHours(1))
        val failed = tasks.find(task.id)!!
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskError(TaskErrorCode.YOUTUBE_UNAVAILABLE, "timeout"), failed.lastError)
        assertEquals(true, Duration.between(firstError, failed.changedAt) >= Duration.ofDays(7))
    }

    @Test
    fun quotaExceededPausesEveryTaskUntilMidnightInLosAngelesPlusRandomMinutes() {
        val other = "bbbbbbbbbbb"
        youTube.videos[other] = YouTubeResult.Ok(VideoInfo("Other", Privacy.PUBLIC, null))
        youTube.outage = YouTubeResult.Failed(YouTubeResult.Kind.QUOTA, "quotaExceeded")
        val first = create(Duration.ofMinutes(1))
        val second = (service.create(TaskInput(channel.id, other, playlist, at(Duration.ofMinutes(2)))) as UseCaseResult.Success).value
        scheduler.advance(Duration.ofMinutes(1))
        youTube.outage = null
        val calls = youTube.calls
        val reset = Instant.parse("2026-01-02T08:17:00Z") // 2026-01-02 00:00 in Los Angeles (UTC-8) + 17 minutes

        scheduler.advance(Duration.between(clock.instant(), reset).minusSeconds(1))
        assertEquals(calls, youTube.calls)
        val waiting = tasks.find(first.id)!!
        assertEquals(TaskState.OPEN, waiting.state)
        assertEquals(TaskError(TaskErrorCode.QUOTA_EXCEEDED, "quotaExceeded"), waiting.lastError)

        scheduler.advance(Duration.ofSeconds(1))
        assertEquals(listOf(playlist to other, playlist to video), youTube.adds) // time order: the first waited for the reset
        assertEquals(TaskState.DONE, tasks.find(first.id)?.state)
        assertEquals(TaskState.DONE, tasks.find(second.id)?.state)
    }

    @Test
    fun aPermanentErrorFailsTheTaskAtOnce() {
        youTube.addFailure = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "playlistOperationUnsupported")
        val task = create(Duration.ofMinutes(1))

        scheduler.advance(Duration.ofMinutes(1))

        val failed = tasks.find(task.id)!!
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskError(TaskErrorCode.YOUTUBE_REFUSED, "playlistOperationUnsupported"), failed.lastError)
        assertEquals(0, scheduler.pendingTasks)
    }

    @Test
    fun aRevokedSignInMakesTheChannelsTasksWaitUntilItIsLinkedAgain() {
        youTube.outage = YouTubeResult.Failed(YouTubeResult.Kind.REVOKED, "invalid_grant")
        val task = create(Duration.ofMinutes(1))
        scheduler.advance(Duration.ofMinutes(1))
        val calls = youTube.calls

        scheduler.advance(Duration.ofDays(1))
        assertEquals(calls, youTube.calls)
        assertEquals(true, channels.find(channel.id)?.needsSignIn)
        val waiting = tasks.find(task.id)!!
        assertEquals(TaskState.OPEN, waiting.state)
        assertEquals(0, waiting.attempts)
        assertEquals(TaskError(TaskErrorCode.SIGN_IN_REQUIRED, "invalid_grant"), waiting.lastError)

        youTube.outage = null
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Strohi", "new credential"))
        channelService.link(LinkRequest("code", "verifier", "http://127.0.0.1:1/"))
        scheduler.advance(Duration.ZERO)

        assertEquals(false, channels.find(channel.id)?.needsSignIn)
        assertEquals(TaskState.DONE, tasks.find(task.id)?.state)
    }

    @Test
    fun errorTextsNeverContainATokenEvenWhenYouTubesAnswerHasOne() {
        val leaky = "401 for Authorization: Bearer ya29.a0AfB_byC-secret.part refresh_token=1//0gSecret-Refresh_token"
        youTube.outage = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, leaky)
        youTube.linkAnswer = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, leaky)
        val task = create(Duration.ofMinutes(1))

        scheduler.advance(Duration.ofMinutes(1))
        val linked = channelService.link(LinkRequest("code", "verifier", "http://127.0.0.1:1/"))

        val texts = listOf(tasks.find(task.id)!!.lastError!!.detail, (linked as UseCaseResult.Failure).detail)
        for (text in texts) {
            assertEquals(false, "ya29." in text || "1//" in text || "secret" in text.lowercase(), text)
            assertEquals(true, text.startsWith("401 for Authorization:"), text)
        }
    }

    @Test
    fun oneTimerPointsAtTheNextDueTaskAndCreatingEditingAndDeletingMoveIt() {
        val later = create(Duration.ofHours(5))
        val sooner = create(Duration.ofHours(2))
        assertEquals(1, scheduler.pendingTasks)

        val moved = (service.edit(sooner.id, sooner.version, TaskEdit(video, playlist, at(Duration.ofHours(9)))) as UseCaseResult.Success).value
        assertEquals(1, scheduler.pendingTasks)
        scheduler.advance(Duration.ofHours(5))
        assertEquals(TaskState.DONE, tasks.find(later.id)?.state)
        assertEquals(TaskState.OPEN, tasks.find(moved.id)?.state)

        service.delete(moved.id, moved.version)
        assertEquals(0, scheduler.pendingTasks)
    }

    @Test
    fun atStartTheTasksThatBecameDueWhileTheServiceWasOffRunAndTheOthersAreScheduled() {
        val missed = tasks.add(PlaylistTask(TaskId.NEW, channel.id, video, playlist, at(Duration.ofDays(-2)), changedAt = at(Duration.ofDays(-3))))
        val future = tasks.add(PlaylistTask(TaskId.NEW, channel.id, "bbbbbbbbbbb", playlist, at(Duration.ofHours(1)), changedAt = at(Duration.ofDays(-3))))
        youTube.videos["bbbbbbbbbbb"] = YouTubeResult.Ok(VideoInfo("Other", Privacy.PUBLIC, null))

        engine.start()
        scheduler.advance(Duration.ZERO)

        assertEquals(TaskState.DONE, tasks.find(missed.id)?.state)
        assertEquals(TaskState.OPEN, tasks.find(future.id)?.state)
        assertEquals(1, scheduler.pendingTasks)
    }

    @Test
    fun severalDueTasksRunOneAfterAnotherInTimeOrder() {
        for ((id, ago) in listOf("ccccccccccc" to 1L, "aaaaaaaaaaa" to 3L, "bbbbbbbbbbb" to 2L)) {
            youTube.videos[id] = YouTubeResult.Ok(VideoInfo(id, Privacy.PUBLIC, null))
            stored(id, at(Duration.ofHours(-ago)))
        }

        engine.start()
        scheduler.advance(Duration.ZERO)

        assertEquals(listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc"), youTube.adds.map { it.second })
    }

    @Test
    fun atStartAChannelThatNeedsASignInAndAQuotaPauseAreRespected() {
        val revoked = channels.add("Revoked", "UC-2").copy(needsSignIn = true).also { channels.update(it) }
        tasks.add(PlaylistTask(TaskId.NEW, revoked.id, video, playlist, at(Duration.ofHours(-1)), changedAt = clock.instant()))
        val reset = at(Duration.ofHours(6))
        stored("aaaaaaaaaaa", reset, TaskError(TaskErrorCode.QUOTA_EXCEEDED, "quotaExceeded"))
        stored(video, at(Duration.ofHours(-2)))

        engine.start()
        scheduler.advance(Duration.ofHours(6).minusSeconds(1))
        assertEquals(0, youTube.calls)

        youTube.videos["aaaaaaaaaaa"] = YouTubeResult.Ok(VideoInfo("A", Privacy.PUBLIC, null))
        scheduler.advance(Duration.ofSeconds(1))
        assertEquals(listOf(playlist to video, playlist to "aaaaaaaaaaa"), youTube.adds)
    }

    private fun stored(videoId: String, dueAt: Instant, error: TaskError? = null): PlaylistTask =
        tasks.add(PlaylistTask(TaskId.NEW, channel.id, videoId, playlist, dueAt, changedAt = dueAt, lastError = error))

    private fun at(after: Duration): Instant = clock.instant().plus(after)

    private fun create(after: Duration): PlaylistTask =
        (service.create(TaskInput(channel.id, video, playlist, at(after))) as UseCaseResult.Success).value
}
