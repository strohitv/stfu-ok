package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import java.time.Instant
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * PS6 items 22-26, P8: what every implementation of the client port does, run on the fake (unit test) and on the HTTP
 * client against the real service (IT). Each test starts with a service without channels and tasks.
 */
abstract class PlaylistServiceClientContract {
    /** A client of the service with its current access key. */
    protected abstract fun client(): PlaylistServiceClient

    /** The key the service accepts now. */
    protected abstract fun accessKey(): String

    /** A client of the service that presents [key]. */
    protected abstract fun clientWithKey(key: String): PlaylistServiceClient

    /** The OAuth client id the service redeems sign-in codes with (PS7a P3). */
    protected abstract val serviceClientId: String

    /** The service's YouTube: scripts sign-ins, videos and playlists. */
    protected abstract val youTube: FakeYouTube

    protected fun <T> ok(result: ClientResult<T>): T = assertIs<ClientResult.Success<T>>(result, "$result").value

    @Test
    fun theServiceSpeaksApiVersionOneAndHasNoChannelsAtFirst() {
        assertEquals(1, ok(client().version()).apiVersion)
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
    }

    protected val signIn = LinkJson("auth-code", "pkce-verifier", "http://127.0.0.1:50123/")

    /** Links the channel "Kanal" (UC-1) as the window does after the user signed in (DEC Q279). */
    protected fun linkChannel(): ChannelJson {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//refresh"))
        return ok(client().link(signIn))
    }

    @Test
    fun aLinkedChannelIsListed() {
        val channel = linkChannel()

        assertEquals("Kanal", channel.title)
        assertEquals("UC-1", channel.youTubeChannelId)
        assertEquals(false, channel.needsSignIn)
        assertEquals(listOf(channel), ok(client().channels()))
    }

    /** The error code of a call that failed with a service error. */
    protected fun code(result: ClientResult<*>): String =
        assertIs<ClientError.ServiceError>(assertIs<ClientResult.Failure>(result, "$result").error).code

    @Test
    fun aRefusedSignInIsSignInFailedAndLinksNothing() {
        youTube.linkAnswer = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "invalid_grant")

        assertEquals("SIGN_IN_FAILED", code(client().link(signIn)))
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
    }

    @Test
    fun theChannelsPlaylistsAreReadAndAnUnknownChannelIsNotFound() {
        val channel = linkChannel()
        youTube.playlists[ChannelId(channel.id)] = YouTubeResult.Ok(listOf(PlaylistInfo("PL-1", "Musik"), PlaylistInfo("PL-2", "Spiele")))

        assertEquals(listOf(PlaylistJson("PL-1", "Musik"), PlaylistJson("PL-2", "Spiele")), ok(client().playlists(channel.id)))
        assertEquals("CHANNEL_NOT_FOUND", code(client().playlists(channel.id + 99)))
    }

    @Test
    fun unlinkRemovesTheChannelAndAnUnknownOneIsNotFound() {
        val channel = linkChannel()

        assertEquals(Unit, ok(client().unlink(channel.id)))
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
        assertEquals("CHANNEL_NOT_FOUND", code(client().unlink(channel.id)))
    }

    protected val video = "dQw4w9WgXcQ"
    protected val playlist = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"
    /** Far ahead, so the real service's timer never runs a task during a test (the fake has no timer). */
    protected val planned: Instant = Instant.parse("2099-01-01T10:00:00Z")
    private val later: Instant = planned.plusSeconds(3600)

    @Test
    fun tasksAreCreatedByIdOrLinkAndListedWithEveryFilterField() {
        val channel = linkChannel()
        val byId = ok(client().createTask(TaskCreateJson(channel.id, video, playlist, planned)))
        val byLink = ok(client().createTask(TaskCreateJson(channel.id, "https://youtu.be/$video", "https://www.youtube.com/playlist?list=$playlist", later)))

        assertEquals(listOf(video, playlist, "OPEN", 0, 1L), listOf(byId.videoId, byId.playlistId, byId.state, byId.attempts, byId.version))
        assertEquals(planned, byId.dueAt)
        assertEquals(listOf(video, playlist), listOf(byLink.videoId, byLink.playlistId))
        fun ids(filter: TaskQuery) = ok(client().tasks(filter)).map(TaskJson::id).toSet()
        assertEquals(setOf(byId.id, byLink.id), ids(TaskQuery()))
        assertEquals(setOf(byId.id, byLink.id), ids(TaskQuery(channel = channel.id, states = listOf("OPEN"))))
        assertEquals(emptySet(), ids(TaskQuery(channel = channel.id + 99)))
        assertEquals(emptySet(), ids(TaskQuery(states = listOf("DONE", "FAILED"))))
        assertEquals(emptySet(), ids(TaskQuery(text = "no title has this")))
        assertEquals(setOf(byId.id), ids(TaskQuery(from = planned, to = planned)))
        assertEquals(setOf(byLink.id), ids(TaskQuery(ids = listOf(byLink.id))))
        assertEquals(emptySet(), ids(TaskQuery(changedAfter = planned)))
    }

    @Test
    fun aTaskNeedsAKnownChannelAVideoAndAPlaylist() {
        val channel = linkChannel()

        assertEquals("CHANNEL_NOT_FOUND", code(client().createTask(TaskCreateJson(channel.id + 99, video, playlist))))
        assertEquals("INVALID_VIDEO", code(client().createTask(TaskCreateJson(channel.id, "no video", playlist))))
        assertEquals("INVALID_PLAYLIST", code(client().createTask(TaskCreateJson(channel.id, video, video))))
        assertEquals(emptyList<TaskJson>(), ok(client().tasks()))
    }

    protected fun createdTask(): TaskJson = ok(client().createTask(TaskCreateJson(linkChannel().id, video, playlist, planned)))

    @Test
    fun anEditStartsTheTaskAgainInTheNextVersionAndAStaleOrUnknownOneIsRefused() {
        val task = createdTask()
        val otherVideo = "aaaaaaaaaaa"

        val edited = ok(client().editTask(task.id, TaskEditJson(task.version, "https://youtu.be/$otherVideo", playlist, later)))

        assertEquals(listOf(otherVideo, "OPEN", 2L), listOf(edited.videoId, edited.state, edited.version))
        assertEquals(later, edited.dueAt)
        assertEquals("VERSION_CONFLICT", code(client().editTask(task.id, TaskEditJson(task.version, video, playlist, planned))))
        assertEquals("TASK_NOT_FOUND", code(client().editTask(task.id + 99, TaskEditJson(1, video, playlist, planned))))
    }

    @Test
    fun retryStartsTheTaskAgainAndAStaleOrUnknownOneIsRefused() {
        val task = createdTask()

        val retried = ok(client().retryTask(task.id, task.version))

        assertEquals(listOf("OPEN", 0, task.version + 1), listOf(retried.state, retried.attempts, retried.version))
        assertEquals("VERSION_CONFLICT", code(client().retryTask(task.id, task.version)))
        assertEquals("TASK_NOT_FOUND", code(client().retryTask(task.id + 99, 1)))
    }

    @Test
    fun deleteRemovesTheTaskOfItsVersionOnly() {
        val task = createdTask()

        assertEquals("VERSION_CONFLICT", code(client().deleteTask(task.id, task.version + 1)))
        assertEquals(Unit, ok(client().deleteTask(task.id, task.version)))
        assertEquals(emptyList<TaskJson>(), ok(client().tasks()))
        assertEquals("TASK_NOT_FOUND", code(client().deleteTask(task.id, task.version)))
    }

    @Test
    fun deleteAllRemovesEveryTaskOfTheChannel() {
        val channel = linkChannel()
        repeat(2) { ok(client().createTask(TaskCreateJson(channel.id, video, playlist, planned))) }

        assertEquals(Unit, ok(client().deleteAllTasks(channel.id)))
        assertEquals(emptyList<TaskJson>(), ok(client().tasks()))
    }

    @Test
    fun theRunningSettingsAreReadAndChangedAndAnInvalidValueIsRefused() {
        val before = ok(client().settings())

        val changed = ok(client().changeSettings(SettingsChangeJson(logLevel = "DEBUG")))

        assertEquals(before.copy(logLevel = "DEBUG"), changed)
        assertEquals(changed, ok(client().settings()))
        assertEquals("INVALID_REQUEST", code(client().changeSettings(SettingsChangeJson(logLevel = "LOUD"))))
        assertEquals(changed, ok(client().settings()))
    }

    @Test
    fun aRenewedKeyWorksAndTheOldOneIsDeniedAtOnce() {
        val oldKey = accessKey()
        val client = client()

        val newKey = ok(client.renewAccessKey())

        assertEquals(newKey, accessKey())
        assertEquals(emptyList<ChannelJson>(), ok(client.channels()), "the renewing client goes on with the new key")
        assertEquals(ClientResult.Failure(ClientError.AccessDenied), clientWithKey(oldKey).channels())
    }

    @Test
    fun theSignInDataNameTheServicesClientAndTheYouTubeScope() {
        val signIn = ok(client().signInData())

        assertEquals(serviceClientId, signIn.clientId)
        assertEquals(Api.YOUTUBE_SCOPE, signIn.scope)
    }

    /** PS7c item 19 (DEC Q315 a): a stop with the key ends the service, so it answers no more; a wrong key stops nothing. */
    @Test
    fun aStopWithTheKeyEndsTheServiceAndAWrongKeyIsRefused() {
        val refused = clientWithKey("wrong-key").stop()
        val stillRunning = client().version()

        val stopped = client().stop()
        val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(30)
        var after = client().version()
        while (after is ClientResult.Success && System.nanoTime() < deadline) after = client().version()

        assertEquals(ClientResult.Failure(ClientError.AccessDenied), refused)
        assertIs<ClientResult.Success<*>>(stillRunning)
        assertEquals(ClientResult.Success(Unit), stopped)
        assertIs<ClientError.Unreachable>(assertIs<ClientResult.Failure>(after).error)
    }
}
