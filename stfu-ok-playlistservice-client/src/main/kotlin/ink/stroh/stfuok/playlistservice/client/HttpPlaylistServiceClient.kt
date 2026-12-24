package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.VersionJson
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import java.io.IOException
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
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
    private val trustedFingerprint = connection.trustedFingerprint
    private val trust = ServiceTrustManager(systemTrust, connection.trustedFingerprint)
    private val json = JsonMapper.builder().addModule(KotlinModule.Builder().build()).build()
    private val http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(connectTimeout)
        .sslContext(SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) })
        .build()

    override fun version(): ClientResult<VersionJson> {
        val address = address ?: return ClientResult.Failure(ClientError.InvalidAddress(typedAddress))
        val request = HttpRequest.newBuilder(address.api("/version")).timeout(requestTimeout).GET().build()
        return try {
            val response = http.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() != 200) {
                ClientResult.Failure(ClientError.UnexpectedAnswer(response.statusCode(), "Status ${response.statusCode()}"))
            } else {
                ClientResult.Success(json.readValue(response.body(), VersionJson::class.java))
            }
        } catch (failure: IOException) {
            val refusal = trust.takeRefusal()
            val remembered = trustedFingerprint
            if (failure is SSLHandshakeException && refusal != null) {
                ClientResult.Failure(
                    if (remembered == null) {
                        ClientError.UnknownCertificate(refusal.fingerprint, refusal.subject)
                    } else {
                        ClientError.CertificateChanged(remembered, refusal.fingerprint)
                    },
                )
            } else {
                ClientResult.Failure(ClientError.Unreachable(failure.toString()))
            }
        }
    }
}
