package ink.stroh.stfuok.playlistservice.app

import ink.stroh.stfuok.playlistservice.app.tls.Pem
import ink.stroh.stfuok.playlistservice.testapp.FullAppTestConfiguration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import ink.stroh.stfuok.playlistservice.app.engine.ServiceThread
import org.flywaydb.core.Flyway
import org.springframework.context.ConfigurableApplicationContext
import java.net.ConnectException
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Path
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** PS5 tests 27-29: the whole service on a temporary instance folder, SQLite, FakeYouTube, real HTTPS. */
class PlaylistServiceIT {
    @TempDir
    lateinit var folder: Path

    private val port = ServerSocket(0).use { it.localPort }
    private val contexts = mutableListOf<ConfigurableApplicationContext>()

    @AfterEach
    fun stop() = contexts.forEach(ConfigurableApplicationContext::close)

    private fun start(vararg extra: String): ConfigurableApplicationContext =
        PlaylistService.application(FullAppTestConfiguration::class.java).run(
            "--stfu.playlistservice.folder=$folder",
            "--stfu.playlistservice.server.port=$port",
            "--STFU_GOOGLE_CLIENT_ID=id-it",
            "--STFU_GOOGLE_CLIENT_SECRET=secret-it",
            *extra,
        ).also { contexts += it }

    private fun selfSigned(): X509Certificate =
        Pem.read(folder.resolve("tls").resolve("self-signed-certificate.pem"), folder.resolve("tls").resolve("self-signed-key.pem")).certificate

    /** A client that trusts exactly [certificate], as PS6 will after the first use. */
    private fun client(certificate: X509Certificate): HttpClient {
        val trusted = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            setCertificateEntry("service", certificate)
        }
        val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(trusted) }
        val tls = SSLContext.getInstance("TLS").apply { init(null, trust.trustManagers, null) }
        return HttpClient.newBuilder().sslContext(tls).build()
    }

    private fun get(client: HttpClient, path: String, key: String? = null): HttpResponse<String> {
        val request = HttpRequest.newBuilder(URI("https://127.0.0.1:$port$path")).apply { key?.let { header("Authorization", "Bearer $it") } }.build()
        return client.send(request, HttpResponse.BodyHandlers.ofString())
    }

    @Test
    fun `the service serves its version over https with its self-signed certificate on 127_0_0_1 and stops on close`() {
        val context = start()
        val client = client(selfSigned())

        val answer = get(client, "/api/v1/version")
        val thread = context.getBean(ServiceThread::class.java)
        val flywayBeans = context.getBeanNamesForType(Flyway::class.java).toList()
        context.close()

        assertEquals(200, answer.statusCode())
        assertTrue(""""apiVersion":1""" in answer.body() && """"version":"0.0.1-SNAPSHOT"""" in answer.body(), answer.body())
        assertTrue(thread.stopping)
        assertFailsWith<ConnectException> { get(client, "/api/v1/version") }
        assertEquals(emptyList(), flywayBeans)
    }
}
