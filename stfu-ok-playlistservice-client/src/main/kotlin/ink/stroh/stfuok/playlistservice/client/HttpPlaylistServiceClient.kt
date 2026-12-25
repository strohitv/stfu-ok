package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.AccessKeyJson
import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.ErrorJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.api.TaskVersionJson
import ink.stroh.stfuok.playlistservice.api.VersionJson
import tools.jackson.core.JacksonException
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import java.io.IOException
import java.net.ProxySelector
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.X509ExtendedTrustManager

/**
 * PS6 P1: the client port on java.net.http, over HTTPS only (DEC Q277, Q307); timeouts as in DEC Q99 and the
 * system's proxy selection like the Updater (DEC Q126, P7).
 */
class HttpPlaylistServiceClient(
    connection: PlaylistServiceConnection,
    systemTrust: X509ExtendedTrustManager = SystemTrust.runtime(),
    connectTimeout: Duration = Duration.ofSeconds(20),
    private val requestTimeout: Duration = Duration.ofSeconds(60),
    proxy: ProxySelector = ProxySelector.getDefault() ?: HttpClient.Builder.NO_PROXY,
) : PlaylistServiceClient {
    private val typedAddress = connection.address
    private val address = ServiceAddress.parse(connection.address)
    private val accessKey = AtomicReference(connection.accessKey)
    private val trustedFingerprint = connection.trustedFingerprint
    private val trust = ServiceTrustManager(systemTrust, connection.trustedFingerprint)
    private val log = System.getLogger(HttpPlaylistServiceClient::class.java.name)
    private val versionFits = AtomicBoolean(false)
    private val json = JsonMapper.builder().addModule(KotlinModule.Builder().build())
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()
    private val http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(connectTimeout)
        .proxy(proxy)
        .sslContext(SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) })
        .build()

    override fun version(): ClientResult<VersionJson> = exchange("GET", "/version", keyed = false, type = object : TypeReference<VersionJson>() {})

    override fun testConnection(): ClientResult<Connected> {
        val version = when (val checked = checkVersion()) {
            is ClientResult.Failure -> return checked
            is ClientResult.Success -> checked.value
        }
        return when (val channels = channelsCall()) {
            is ClientResult.Failure -> channels
            is ClientResult.Success -> ClientResult.Success(Connected(version.version, version.apiVersion, trust.lastTrust() ?: ServiceTrust.System))
        }
    }

    override fun channels(): ClientResult<List<ChannelJson>> = keyed(::channelsCall)

    override fun renewAccessKey(): ClientResult<String> =
        when (val renewed = keyed { exchange("POST", "/access-key", type = object : TypeReference<AccessKeyJson>() {}) }) {
            is ClientResult.Failure -> renewed
            is ClientResult.Success -> ClientResult.Success(renewed.value.accessKey.also(accessKey::set))
        }

    override fun signInData(): ClientResult<SignInJson> = keyed { exchange("GET", "/sign-in", type = object : TypeReference<SignInJson>() {}) }

    override fun link(signIn: LinkJson): ClientResult<ChannelJson> =
        keyed { exchange("POST", "/channels", signIn, type = object : TypeReference<ChannelJson>() {}) }

    override fun unlink(channel: Long): ClientResult<Unit> = keyed { exchangeEmpty("DELETE", "/channels/$channel") }

    override fun stop(): ClientResult<Unit> = keyed { respond("POST", "/stop", null, true, setOf(202)) { ClientResult.Success(Unit) } }

    override fun playlists(channel: Long): ClientResult<List<PlaylistJson>> =
        keyed { exchange("GET", "/channels/$channel/playlists", type = object : TypeReference<List<PlaylistJson>>() {}) }

    override fun tasks(filter: TaskQuery): ClientResult<List<TaskJson>> =
        keyed { exchange("GET", "/tasks${queryOf(filter)}", type = object : TypeReference<List<TaskJson>>() {}) }

    override fun createTask(task: TaskCreateJson): ClientResult<TaskJson> =
        keyed { exchange("POST", "/tasks", task, type = object : TypeReference<TaskJson>() {}) }

    override fun editTask(id: Long, edit: TaskEditJson): ClientResult<TaskJson> =
        keyed { exchange("PUT", "/tasks/$id", edit, type = object : TypeReference<TaskJson>() {}) }

    override fun retryTask(id: Long, version: Long): ClientResult<TaskJson> =
        keyed { exchange("POST", "/tasks/$id/retry", TaskVersionJson(version), type = object : TypeReference<TaskJson>() {}) }

    override fun deleteTask(id: Long, version: Long): ClientResult<Unit> = keyed { exchangeEmpty("DELETE", "/tasks/$id?version=$version") }

    override fun deleteAllTasks(channel: Long): ClientResult<Unit> = keyed { exchangeEmpty("DELETE", "/channels/$channel/tasks") }

    override fun settings(): ClientResult<SettingsJson> = keyed { exchange("GET", "/settings", type = object : TypeReference<SettingsJson>() {}) }

    override fun changeSettings(change: SettingsChangeJson): ClientResult<SettingsJson> =
        keyed { exchange("PUT", "/settings", change, type = object : TypeReference<SettingsJson>() {}) }

    private fun channelsCall() = exchange("GET", "/channels", type = object : TypeReference<List<ChannelJson>>() {})

    /** P6: GET /version and whether this client speaks its API version; a fitting one is kept until a call is unreachable. */
    private fun checkVersion(): ClientResult<VersionJson> {
        val version = when (val answer = version()) {
            is ClientResult.Failure -> return answer
            is ClientResult.Success -> answer.value
        }
        if (version.apiVersion != Api.VERSION) {
            versionFits.set(false)
            return ClientResult.Failure(ClientError.IncompatibleVersion(version.version, version.apiVersion, Api.VERSION))
        }
        versionFits.set(true)
        return ClientResult.Success(version)
    }

    /** A call with the access key, only after the version check. */
    private fun <T> keyed(call: () -> ClientResult<T>): ClientResult<T> {
        if (!versionFits.get()) {
            (checkVersion() as? ClientResult.Failure)?.let { return it }
        }
        return call()
    }

    /** One call whose answer is [type]; never an exception. */
    private fun <T> exchange(method: String, path: String, body: Any? = null, keyed: Boolean = true, type: TypeReference<T>): ClientResult<T> =
        respond(method, path, body, keyed, setOf(200, 201)) { read(it, type) }

    /** One call answered with 204 No Content. */
    private fun exchangeEmpty(method: String, path: String): ClientResult<Unit> =
        respond(method, path, null, true, setOf(204)) { ClientResult.Success(Unit) }

    private fun <T> respond(
        method: String,
        path: String,
        body: Any?,
        keyed: Boolean,
        success: Set<Int>,
        answer: (HttpResponse<String>) -> ClientResult<T>,
    ): ClientResult<T> {
        val address = address ?: return ClientResult.Failure(ClientError.InvalidAddress(typedAddress))
        val request = HttpRequest.newBuilder(address.api(path)).timeout(requestTimeout)
            .method(method, body?.let { HttpRequest.BodyPublishers.ofString(json.writeValueAsString(it)) } ?: HttpRequest.BodyPublishers.noBody())
            .header("User-Agent", USER_AGENT)
            .apply { if (body != null) header("Content-Type", "application/json") }
            .apply { if (keyed) header("Authorization", "Bearer ${accessKey.get()}") }
            .build()
        val response = try {
            http.send(request, HttpResponse.BodyHandlers.ofString())
        } catch (failure: IOException) {
            return ClientResult.Failure(failed(failure))
        }
        // P7: method, path and status only; the query may hold a title the user searched for, the body a sign-in code.
        log.log(System.Logger.Level.DEBUG, "{0} {1} {2}", method, address.api(path).rawPath, response.statusCode())
        return when (response.statusCode()) {
            in success -> answer(response)
            401 -> ClientResult.Failure(ClientError.AccessDenied)
            else -> ClientResult.Failure(errorOf(response))
        }
    }

    /** P2, item 20: the filter as query parameters, state and id repeated, every value URL-encoded. */
    private fun queryOf(filter: TaskQuery): String {
        val parameters = buildList {
            filter.channel?.let { add("channel" to it.toString()) }
            filter.states.forEach { add("state" to it) }
            filter.text?.let { add("text" to it) }
            filter.from?.let { add("from" to it.toString()) }
            filter.to?.let { add("to" to it.toString()) }
            filter.ids.forEach { add("id" to it.toString()) }
            filter.changedAfter?.let { add("changedAfter" to it.toString()) }
        }
        if (parameters.isEmpty()) return ""
        return parameters.joinToString("&", prefix = "?") { (name, value) -> "$name=${URLEncoder.encode(value, StandardCharsets.UTF_8)}" }
    }

    /** An error answer of the API, or an unexpected one (another program on the address, a proxy page). */
    private fun errorOf(response: HttpResponse<String>): ClientError = try {
        val error = json.readValue(response.body(), ErrorJson::class.java)
        ClientError.ServiceError(response.statusCode(), error.code, error.category, error.detail)
    } catch (_: JacksonException) {
        ClientError.UnexpectedAnswer(response.statusCode(), "Status ${response.statusCode()}")
    }

    private fun <T> read(response: HttpResponse<String>, type: TypeReference<T>): ClientResult<T> = try {
        ClientResult.Success(json.readValue(response.body(), type))
    } catch (failure: JacksonException) {
        ClientResult.Failure(ClientError.UnexpectedAnswer(response.statusCode(), "The answer is not the expected JSON: ${failure.originalMessage}"))
    }

    private fun failed(failure: IOException): ClientError {
        val refusal = trust.takeRefusal()
        val remembered = trustedFingerprint
        return when {
            failure !is SSLHandshakeException || refusal == null -> {
                // The service may come back as another version (P6).
                versionFits.set(false)
                ClientError.Unreachable(failure.toString())
            }
            remembered == null -> ClientError.UnknownCertificate(refusal.fingerprint, refusal.subject)
            else -> ClientError.CertificateChanged(remembered, refusal.fingerprint)
        }
    }

    private companion object {
        const val USER_AGENT = "stfu-ok-playlistservice-client"
    }
}
