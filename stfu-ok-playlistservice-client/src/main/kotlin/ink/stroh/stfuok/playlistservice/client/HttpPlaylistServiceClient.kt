package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.VersionJson
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import java.io.IOException
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.X509ExtendedTrustManager

/** PS6 P1: the client port on java.net.http, over HTTPS only (DEC Q277, Q307); timeouts as in DEC Q99 (P7). */
class HttpPlaylistServiceClient(
    connection: PlaylistServiceConnection,
    systemTrust: X509ExtendedTrustManager,
    connectTimeout: Duration = Duration.ofSeconds(20),
    private val requestTimeout: Duration = Duration.ofSeconds(60),
) : PlaylistServiceClient {
    private val typedAddress = connection.address
    private val address = ServiceAddress.parse(connection.address)
    private val accessKey = connection.accessKey
    private val trustedFingerprint = connection.trustedFingerprint
    private val trust = ServiceTrustManager(systemTrust, connection.trustedFingerprint)
    private val versionFits = AtomicBoolean(false)
    private val json = JsonMapper.builder().addModule(KotlinModule.Builder().build()).build()
    private val http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(connectTimeout)
        .sslContext(SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) })
        .build()

    override fun version(): ClientResult<VersionJson> = exchange("GET", "/version", keyed = false, type = object : TypeReference<VersionJson>() {})

    override fun channels(): ClientResult<List<ChannelJson>> = keyed { exchange("GET", "/channels", type = object : TypeReference<List<ChannelJson>>() {}) }

    /** P6: a keyed call only after the service answered the API version this client speaks; kept until it is unreachable. */
    private fun <T> keyed(call: () -> ClientResult<T>): ClientResult<T> {
        if (!versionFits.get()) {
            when (val version = version()) {
                is ClientResult.Failure -> return version
                is ClientResult.Success -> if (version.value.apiVersion != Api.VERSION) {
                    return ClientResult.Failure(ClientError.IncompatibleVersion(version.value.version, version.value.apiVersion, Api.VERSION))
                }
            }
            versionFits.set(true)
        }
        return call().also { if (it is ClientResult.Failure && it.error is ClientError.Unreachable) versionFits.set(false) }
    }

    /** One call: the request, its answer as [type], or why it failed; never an exception. */
    private fun <T> exchange(method: String, path: String, keyed: Boolean = true, type: TypeReference<T>): ClientResult<T> {
        val address = address ?: return ClientResult.Failure(ClientError.InvalidAddress(typedAddress))
        val request = HttpRequest.newBuilder(address.api(path)).timeout(requestTimeout)
            .method(method, HttpRequest.BodyPublishers.noBody())
            .apply { if (keyed) header("Authorization", "Bearer $accessKey") }
            .build()
        return try {
            val response = http.send(request, HttpResponse.BodyHandlers.ofString())
            when (response.statusCode()) {
                200 -> ClientResult.Success(json.readValue(response.body(), type))
                401 -> ClientResult.Failure(ClientError.AccessDenied)
                else -> ClientResult.Failure(ClientError.UnexpectedAnswer(response.statusCode(), "Status ${response.statusCode()}"))
            }
        } catch (failure: IOException) {
            ClientResult.Failure(failed(failure))
        }
    }

    private fun failed(failure: IOException): ClientError {
        val refusal = trust.takeRefusal()
        val remembered = trustedFingerprint
        return when {
            failure !is SSLHandshakeException || refusal == null -> ClientError.Unreachable(failure.toString())
            remembered == null -> ClientError.UnknownCertificate(refusal.fingerprint, refusal.subject)
            else -> ClientError.CertificateChanged(remembered, refusal.fingerprint)
        }
    }
}
