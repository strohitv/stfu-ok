package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskErrorJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.api.VersionJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.Connected
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.ServiceTrust
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.application.TaskService
import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.inbound.ResultCategory
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import java.time.Clock

/**
 * PS6 P8 (a): the client port in memory for the tests of the window, stfu-ok and the control program. It runs the PS2
 * core with the in-memory fakes, so it follows the service's rules by construction; [failNext] and [failAll] make
 * calls fail as a real connection can. Not thread-safe: tests call it from one thread at a time.
 */
class FakePlaylistServiceClient private constructor(private val service: Service, private val presentedKey: String?) : PlaylistServiceClient {

    constructor(youTube: FakeYouTube = FakeYouTube(), clock: Clock = MutableClock(), version: String = "0.0.1-fake") :
        this(Service(youTube, clock, version), null)

    private class Service(val youTube: FakeYouTube, val clock: Clock, val version: String) {
        val channels = InMemoryChannelRepository()
        val tasks = InMemoryTaskRepository()
        val channelPort = ChannelService(youTube, channels, InMemoryTokenStore(), tasks) {}
        val taskPort = TaskService(channels, tasks, clock) {}
        var accessKey = "fake-access-key"
        var keyNumber = 0
        var settings = SettingsJson("INFO", false, "ASK", false)
        val failures = ArrayDeque<ClientError>()
        var permanentFailure: ClientError? = null
        var stopped = false
    }

    /** The FakeYouTube behind the core: scripts sign-ins, videos and playlists. */
    val youTube: FakeYouTube get() = service.youTube

    /** The key the service accepts now. */
    val accessKey: String get() = service.accessKey

    /** A client of the same service that presents [key] instead of the current one. */
    fun withKey(key: String): PlaylistServiceClient = FakePlaylistServiceClient(service, key)

    /** The next call fails with [error] (then calls work again). */
    fun failNext(error: ClientError) {
        service.failures.addLast(error)
    }

    /** Every call fails with [error] until [heal]. */
    fun failAll(error: ClientError) {
        service.permanentFailure = error
    }

    fun heal() {
        service.permanentFailure = null
        service.failures.clear()
    }

    private fun injected(): ClientError? = service.failures.removeFirstOrNull() ?: service.permanentFailure
        ?: ClientError.Unreachable("the service was stopped").takeIf { service.stopped }

    /** Whether [stop] ended the fake service. */
    val stopped: Boolean get() = service.stopped

    override fun stop(): ClientResult<Unit> = keyed {
        service.stopped = true
        ClientResult.Success(Unit)
    }

    /** A keyed call: an injected failure, a wrong key, or [call]. */
    private fun <T> keyed(call: () -> ClientResult<T>): ClientResult<T> {
        injected()?.let { return ClientResult.Failure(it) }
        if ((presentedKey ?: service.accessKey) != service.accessKey) return ClientResult.Failure(ClientError.AccessDenied)
        return call()
    }

    override fun version(): ClientResult<VersionJson> =
        injected()?.let { ClientResult.Failure(it) } ?: ClientResult.Success(VersionJson(service.version, Api.VERSION))

    override fun testConnection(): ClientResult<Connected> =
        keyed { ClientResult.Success(Connected(service.version, Api.VERSION, ServiceTrust.Fingerprint(FINGERPRINT))) }

    override fun channels(): ClientResult<List<ChannelJson>> = keyed { answer(service.channelPort.channels()) { list -> list.map(::json) } }

    override fun signInData(): ClientResult<SignInJson> = keyed { ClientResult.Success(SignInJson(CLIENT_ID, Api.YOUTUBE_SCOPE)) }

    override fun link(signIn: LinkJson): ClientResult<ChannelJson> =
        keyed { answer(service.channelPort.link(LinkRequest(signIn.code, signIn.codeVerifier, signIn.redirectUri)), ::json) }

    override fun unlink(channel: Long): ClientResult<Unit> = keyed { answer(service.channelPort.unlink(ChannelId(channel))) { it } }

    override fun playlists(channel: Long): ClientResult<List<PlaylistJson>> =
        keyed { answer(service.channelPort.playlists(ChannelId(channel))) { list -> list.map { PlaylistJson(it.id, it.title) } } }

    override fun tasks(filter: TaskQuery): ClientResult<List<TaskJson>> = keyed {
        val states = filter.states.map { name ->
            TaskState.entries.firstOrNull { it.name == name } ?: return@keyed invalidRequest("Invalid value for state")
        }
        val core = TaskFilter(
            channel = filter.channel?.let(::ChannelId),
            states = states.toSet(),
            text = filter.text,
            from = filter.from,
            to = filter.to,
            ids = filter.ids.map(::TaskId).toSet(),
            changedAfter = filter.changedAfter,
        )
        answer(service.taskPort.list(core)) { list -> list.map(::json) }
    }

    override fun createTask(task: TaskCreateJson): ClientResult<TaskJson> =
        keyed { answer(service.taskPort.create(TaskInput(ChannelId(task.channel), task.video, task.playlist, task.dueAt)), ::json) }

    override fun editTask(id: Long, edit: TaskEditJson): ClientResult<TaskJson> =
        keyed { answer(service.taskPort.edit(TaskId(id), edit.version, TaskEdit(edit.video, edit.playlist, edit.dueAt)), ::json) }

    override fun retryTask(id: Long, version: Long): ClientResult<TaskJson> = keyed { answer(service.taskPort.retry(TaskId(id), version), ::json) }

    override fun deleteTask(id: Long, version: Long): ClientResult<Unit> = keyed { answer(service.taskPort.delete(TaskId(id), version)) { it } }

    override fun deleteAllTasks(channel: Long): ClientResult<Unit> = keyed { answer(service.taskPort.deleteAll(ChannelId(channel))) { it } }

    override fun settings(): ClientResult<SettingsJson> = keyed { ClientResult.Success(service.settings) }

    /** As the service: names in any case, an invalid one changes nothing (PS5 P5). */
    override fun changeSettings(change: SettingsChangeJson): ClientResult<SettingsJson> = keyed {
        fun named(value: String?, names: List<String>, current: String): String? =
            if (value == null) current else names.firstOrNull { it.equals(value, ignoreCase = true) }
        val logLevel = named(change.logLevel, LOG_LEVELS, service.settings.logLevel) ?: return@keyed invalidRequest("Invalid log level")
        val setupQuestion = named(change.setupQuestion, SETUP_QUESTIONS, service.settings.setupQuestion) ?: return@keyed invalidRequest("Invalid setup question")
        service.settings = service.settings.copy(logLevel = logLevel, setupQuestion = setupQuestion)
        ClientResult.Success(service.settings)
    }

    override fun renewAccessKey(): ClientResult<String> = keyed {
        service.keyNumber++
        service.accessKey = "fake-access-key-${service.keyNumber}"
        ClientResult.Success(service.accessKey)
    }

    private fun <T, R> answer(result: UseCaseResult<T>, json: (T) -> R): ClientResult<R> = when (result) {
        is UseCaseResult.Success -> ClientResult.Success(json(result.value))
        is UseCaseResult.Failure ->
            ClientResult.Failure(ClientError.ServiceError(statusOf(result.code.category), result.code.name, result.code.category.name, result.detail))
    }

    private fun invalidRequest(detail: String) = ClientResult.Failure(ClientError.ServiceError(400, "INVALID_REQUEST", "INVALID_INPUT", detail))

    companion object {
        private val LOG_LEVELS = listOf("TRACE", "DEBUG", "INFO", "WARN", "ERROR")
        private val SETUP_QUESTIONS = listOf("ASK", "NEVER")

        /** The client id signInData answers. */
        const val CLIENT_ID = "fake-client-id.apps.googleusercontent.com"

        /** The fingerprint testConnection reports. */
        const val FINGERPRINT = "FA:KE"

        /** The HTTP status the service answers for a category (PS5 P11). */
        private fun statusOf(category: ResultCategory): Int = when (category) {
            ResultCategory.INVALID_INPUT -> 400
            ResultCategory.NOT_FOUND -> 404
            ResultCategory.CONFLICT -> 409
            ResultCategory.AUTHORIZATION_REQUIRED -> 422
            ResultCategory.QUOTA, ResultCategory.TEMPORARY_FAILURE -> 503
        }

        private fun json(channel: Channel) = ChannelJson(channel.id.value, channel.title, channel.youTubeChannelId, channel.needsSignIn)

        private fun json(task: PlaylistTask) = TaskJson(
            id = task.id.value,
            channel = task.channel.value,
            videoId = task.videoId,
            playlistId = task.playlistId,
            dueAt = task.dueAt,
            state = task.state.name,
            attempts = task.attempts,
            version = task.version,
            changedAt = task.changedAt,
            videoTitle = task.videoTitle,
            playlistTitle = task.playlistTitle,
            lastError = task.lastError?.let { TaskErrorJson(it.code.name, it.detail) },
            notPublicSince = task.notPublicSince,
            temporaryFailures = task.temporaryFailures,
            failingSince = task.failingSince,
        )
    }
}
