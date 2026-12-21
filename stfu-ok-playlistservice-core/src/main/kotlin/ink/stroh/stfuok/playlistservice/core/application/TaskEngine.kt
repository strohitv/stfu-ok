package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.TaskError
import ink.stroh.stfuok.playlistservice.core.domain.TaskErrorCode
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.inbound.ServiceStartPort
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.random.RandomGenerator

/**
 * Runs the due tasks with one timer for the next one (DEC Q300). Expects one call at a time (PS2 P7): the service
 * app runs the API calls and the timer on one thread.
 */
class TaskEngine(
    private val tasks: TaskRepository,
    private val channels: ChannelRepository,
    private val youTube: YouTubePort,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
    private val random: RandomGenerator,
) : DueTasks, ServiceStartPort {

    private var timer: ScheduledTask? = null

    override fun start() = changed()

    override fun changed() {
        timer?.cancel()
        timer = null
        val open = runnable()
        val next = open.minByOrNull { it.dueAt } ?: return
        val now = clock.instant()
        val start = listOfNotNull(next.dueAt, quotaPause(open, now)).max()
        val delay = Duration.between(now, start).coerceAtLeast(Duration.ZERO)
        timer = scheduler.schedule(delay) { runDue() }
    }

    private fun runDue() {
        val now = clock.instant()
        val open = runnable()
        if (quotaPause(open, now) == null) {
            for (task in open.filter { !it.dueAt.isAfter(now) }.sortedBy { it.dueAt }) {
                val ran = run(task)
                tasks.update(ran)
                if (ran.lastError?.code == TaskErrorCode.QUOTA_EXCEEDED) break
            }
        }
        changed()
    }

    /** The Open tasks whose channel does not wait for a new sign-in (DEC Q283). */
    private fun runnable(): List<PlaylistTask> {
        val waiting = channels.list().filter { it.needsSignIn }.map { it.id }.toSet()
        return tasks.list().filter { it.state == TaskState.OPEN && it.channel !in waiting }
    }

    /**
     * Until when no task may run because the quota is used up. The quota belongs to the Google Cloud project, so it
     * pauses every task (PS2 P3). Read from the task that hit it, so a restart keeps the pause.
     */
    private fun quotaPause(open: List<PlaylistTask>, now: Instant): Instant? =
        open.filter { it.lastError?.code == TaskErrorCode.QUOTA_EXCEEDED && it.dueAt.isAfter(now) }.maxOfOrNull { it.dueAt }

    /** One attempt of [task]: loads video and playlist, refreshes their titles, then adds
     * unless the playlist already holds the video (DEC Q284; the old service added it again). */
    private fun run(task: PlaylistTask): PlaylistTask {
        val attempt = task.copy(attempts = task.attempts + 1, changedAt = clock.instant())
        val answer = youTube.video(task.channel, task.videoId).orElse { return attempt.after(it) }
        val answered = attempt.copy(temporaryFailures = 0, failingSince = null)
        val video = answer ?: return answered.failed(TaskErrorCode.VIDEO_NOT_FOUND, task.videoId)
        val playlist = youTube.playlist(task.channel, task.playlistId).orElse { return answered.after(it) }
            ?: return answered.failed(TaskErrorCode.PLAYLIST_NOT_FOUND, task.playlistId)
        val titled = answered.copy(videoTitle = video.title, playlistTitle = playlist.title)
        val now = clock.instant()
        if (video.privacy != Privacy.PUBLIC) return waitForPublication(titled, video.publishAt, now)
        val present = youTube.contains(task.channel, task.playlistId, task.videoId).orElse { return titled.after(it) }
        if (!present) youTube.add(task.channel, task.playlistId, task.videoId).orElse { return titled.after(it) }
        return titled.copy(state = TaskState.DONE)
    }

    /** The quota resets at midnight Pacific Time; the tasks go on 1 to 59 random minutes later (as stfu-ok). */
    private fun quotaReset(now: Instant): Instant =
        now.atZone(QUOTA_ZONE).toLocalDate().plusDays(1).atStartOfDay(QUOTA_ZONE)
            .plusMinutes(random.nextInt(1, 60).toLong()).toInstant()

    private inline fun <T> YouTubeResult<T>.orElse(onFailure: (YouTubeResult.Failed) -> Nothing): T = when (this) {
        is YouTubeResult.Ok -> value
        is YouTubeResult.Failed -> onFailure(this)
    }

    /**
     * A permanent error fails the task at once. A revoked sign-in marks the channel; its tasks wait, uncounted,
     * until it is linked again. A temporary error is retried after 1, 5, 15 and 60 minutes, then hourly; after 7 days of errors in a row
     * (any answer from YouTube ends the series) the task fails (DEC Q283, PS2 P9).
     */
    private fun PlaylistTask.after(failure: YouTubeResult.Failed): PlaylistTask = when (failure.kind) {
        YouTubeResult.Kind.QUOTA ->
            copy(dueAt = quotaReset(clock.instant()), lastError = TaskError(TaskErrorCode.QUOTA_EXCEEDED, failure.safeReason))
        YouTubeResult.Kind.PERMANENT -> failed(TaskErrorCode.YOUTUBE_REFUSED, failure.safeReason)
        YouTubeResult.Kind.REVOKED -> {
            channels.find(channel)?.let { channels.update(it.copy(needsSignIn = true)) }
            copy(attempts = attempts - 1, lastError = TaskError(TaskErrorCode.SIGN_IN_REQUIRED, failure.safeReason))
        }
        YouTubeResult.Kind.TEMPORARY -> afterTemporary(failure.safeReason)
    }

    private fun PlaylistTask.afterTemporary(reason: String): PlaylistTask {
        val now = clock.instant()
        val since = failingSince ?: now
        if (Duration.between(since, now) >= FAILING_LIMIT) return failed(TaskErrorCode.YOUTUBE_UNAVAILABLE, reason)
        val failures = temporaryFailures + 1
        return copy(
            dueAt = now.plus(RETRY_WAITS[minOf(failures, RETRY_WAITS.size) - 1]),
            temporaryFailures = failures,
            failingSince = since,
            lastError = TaskError(TaskErrorCode.YOUTUBE_UNAVAILABLE, reason),
        )
    }

    private fun PlaylistTask.failed(code: TaskErrorCode, detail: String): PlaylistTask =
        copy(state = TaskState.FAILED, lastError = TaskError(code, detail))

    /**
     * A future publication time: due 10 s after it. Otherwise checked every hour, and Failed after 30 days in a
     * row without being public or getting a future time (DEC Q282, PS2 P9).
     */
    private fun waitForPublication(task: PlaylistTask, publishAt: Instant?, now: Instant): PlaylistTask {
        if (publishAt != null && publishAt.isAfter(now)) {
            return task.copy(dueAt = publishAt.plus(AFTER_PUBLICATION), notPublicSince = null)
        }
        val since = task.notPublicSince ?: now
        if (Duration.between(since, now) >= NOT_PUBLIC_LIMIT) {
            return task.failed(TaskErrorCode.NOT_PUBLISHED, "not public since $since")
        }
        return task.copy(dueAt = now.plus(NOT_PUBLIC_CHECK), notPublicSince = since)
    }
}

/** A scheduled video is checked again this long after its publication time (as the old service). */
private val AFTER_PUBLICATION: Duration = Duration.ofSeconds(10)

/**
 * A video that is not public and has no future publication time is checked again this often (DEC Q282: only
 * "public" counts; the old service added such a video at once).
 */
private val NOT_PUBLIC_CHECK: Duration = Duration.ofHours(1)

/** After this long without being public (and without a future publication time) a task fails (DEC Q282). */
private val NOT_PUBLIC_LIMIT: Duration = Duration.ofDays(30)

/** The waits after the first, second, ... temporary error in a row; the last one repeats (DEC Q283). */
private val RETRY_WAITS: List<Duration> = listOf(1L, 5, 15, 60).map(Duration::ofMinutes)

/** After this long of temporary errors in a row a task fails (DEC Q283). */
private val FAILING_LIMIT: Duration = Duration.ofDays(7)

/** Where the YouTube Data API quota resets at midnight. */
private val QUOTA_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

/** Told whenever tasks changed, so that the timer points at the next due task. */
fun interface DueTasks {
    fun changed()
}
