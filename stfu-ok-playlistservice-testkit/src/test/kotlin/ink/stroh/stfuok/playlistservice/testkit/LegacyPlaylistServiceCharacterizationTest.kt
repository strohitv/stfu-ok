package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.application.TaskEngine
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Behavior of the old playlist service that the port keeps (docs/analysis/15-playlistservice-old.md section 6;
 * legacy-playlistservice/service/src/main/java/tv/strohi/stfu/playlistservice/runnable/YoutubePlaylistAddRunnable.java).
 * The deliberate differences are listed in analysis/15 "Port differences".
 */
class LegacyPlaylistServiceCharacterizationTest {

    private val clock = MutableClock()
    private val scheduler = ManualScheduler(clock)
    private val channels = InMemoryChannelRepository()
    private val tasks = InMemoryTaskRepository()
    private val youTube = FakeYouTube()
    private val engine = TaskEngine(tasks, channels, youTube, scheduler, clock, FixedRandom(1))
    private val channel = channels.add("Strohi", "UC-1")
    private val video = "dQw4w9WgXcQ"
    private val playlist = "PL-lets-play-1"

    init {
        youTube.playlistsById[playlist] = YouTubeResult.Ok(PlaylistInfo(playlist, "Let's Play"))
    }

    private fun stored(dueAt: Instant, state: TaskState = TaskState.OPEN): PlaylistTask =
        tasks.add(PlaylistTask(TaskId.NEW, channel.id, video, playlist, dueAt, state = state, changedAt = dueAt))

    private fun runAll() {
        engine.start()
        scheduler.advance(Duration.ZERO)
    }

    /** YoutubePlaylistAddRunnable.java:56: only Open tasks run; Done and Failed ones never run again by themselves. */
    @Test
    fun onlyOpenTasksRun() {
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Public", Privacy.PUBLIC, null))
        stored(clock.instant().minusSeconds(60), TaskState.DONE)
        stored(clock.instant().minusSeconds(60), TaskState.FAILED)

        runAll()

        assertEquals(0, youTube.calls)
    }

    /** YoutubePlaylistAddRunnable.java:103: a private video with a future publishAt is due again at publishAt + 10 s. */
    @Test
    fun aScheduledVideoIsDueTenSecondsAfterItsPublicationTime() {
        val publishAt = clock.instant().plus(Duration.ofDays(1))
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("Scheduled", Privacy.PRIVATE, publishAt))
        val task = stored(clock.instant())

        runAll()

        assertEquals(publishAt.plusSeconds(10), tasks.find(task.id)?.dueAt)
    }

    /** YoutubePlaylistAddRunnable.java:106-113: a missing video or playlist fails the task at once. */
    @Test
    fun aMissingVideoFailsAtOnce() {
        youTube.videos[video] = YouTubeResult.Ok(null)
        val task = stored(clock.instant())

        runAll()

        assertEquals(TaskState.FAILED, tasks.find(task.id)?.state)
        assertEquals(1, tasks.find(task.id)?.attempts)
    }

    /** YoutubePlaylistAddRunnable.java:79-80: every run refreshes the video and playlist titles. */
    @Test
    fun aRunRefreshesTheTitles() {
        youTube.videos[video] = YouTubeResult.Ok(VideoInfo("New title", Privacy.PUBLIC, null))
        val task = stored(clock.instant())

        runAll()

        assertEquals("New title" to "Let's Play", tasks.find(task.id)?.let { it.videoTitle to it.playlistTitle })
    }
}
