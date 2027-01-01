package ink.stroh.stfuok.playlistservice.app

import ink.stroh.stfuok.playlistservice.app.tls.Pem
import ink.stroh.stfuok.playlistservice.app.tls.SelfSignedCertificate
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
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
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.time.Clock
import java.time.Duration
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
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
            "--stfuok.playlistservice.folder=$folder",
            "--stfuok.playlistservice.server.port=$port",
            "--STFUOK_GOOGLE_CLIENT_ID=id-it",
            "--STFUOK_GOOGLE_CLIENT_SECRET=secret-it",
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

    private fun send(client: HttpClient, method: String, path: String, key: String, json: String? = null): HttpResponse<String> {
        val body = json?.let(HttpRequest.BodyPublishers::ofString) ?: HttpRequest.BodyPublishers.noBody()
        val request = HttpRequest.newBuilder(URI("https://127.0.0.1:$port$path"))
            .header("Authorization", "Bearer $key")
            .header("Content-Type", "application/json")
            .method(method, body)
            .build()
        return client.send(request, HttpResponse.BodyHandlers.ofString())
    }

    private fun accessKey(): String = Files.readString(folder.resolve("access-key")).trim()

    private fun fake(context: ConfigurableApplicationContext) = context.getBean(FakeYouTube::class.java)

    /** Links a channel through the API, as the window will (PS7a). */
    private fun link(context: ConfigurableApplicationContext, client: HttpClient): Long {
        fake(context).linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-it", "IT-Kanal", "1//refresh-it"))
        val answer = send(client, "POST", "/api/v1/channels", accessKey(), """{"code":"code-it","codeVerifier":"verifier-it","redirectUri":"http://127.0.0.1:50123/"}""")
        assertEquals(201, answer.statusCode(), answer.body())
        return Regex("\"id\"\\s*:\\s*(\\d+)").find(answer.body())!!.groupValues[1].toLong()
    }

    /** PS5 test 28: link, create, the timer adds the video, the list shows the task Done. */
    @Test
    fun `a task for a public video is done by the timer`() {
        val context = start()
        val client = client(selfSigned())
        val channel = link(context, client)
        fake(context).videos["video000001"] = YouTubeResult.Ok(VideoInfo("Video", Privacy.PUBLIC, null))
        fake(context).playlistsById["PLaaaaaaaaaaaa"] = YouTubeResult.Ok(PlaylistInfo("PLaaaaaaaaaaaa", "Liste"))

        val created = send(client, "POST", "/api/v1/tasks", accessKey(), """{"channel":$channel,"video":"video000001","playlist":"PLaaaaaaaaaaaa"}""")
        assertEquals(201, created.statusCode(), created.body())

        val deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos()
        var tasks = send(client, "GET", "/api/v1/tasks", accessKey()).body()
        while (""""state":"DONE"""" !in tasks && System.nanoTime() < deadline) tasks = send(client, "GET", "/api/v1/tasks", accessKey()).body()
        assertTrue(""""state":"DONE"""" in tasks, tasks)
        assertEquals(listOf("PLaaaaaaaaaaaa" to "video000001"), fake(context).adds)
    }

    /** PS5 test 29: channels, tasks, access key and certificate stay over a restart. */
    @Test
    fun `a restart on the same folder keeps channels, tasks, access key and certificate`() {
        val first = start()
        val certificate = selfSigned()
        val client = client(certificate)
        val channel = link(first, client)
        send(client, "POST", "/api/v1/tasks", accessKey(), """{"channel":$channel,"video":"video000001","playlist":"PLaaaaaaaaaaaa","dueAt":"2099-01-01T00:00:00Z"}""")
        val key = accessKey()
        first.close()

        start()

        assertEquals(certificate, selfSigned())
        assertEquals(key, accessKey())
        val channels = send(client, "GET", "/api/v1/channels", key)
        assertEquals(200, channels.statusCode())
        assertTrue(""""youTubeChannelId":"UC-it"""" in channels.body(), channels.body())
        assertTrue(""""dueAt":"2099-01-01T00:00:00Z"""" in send(client, "GET", "/api/v1/tasks", key).body())
    }

    /** PS5 tests 9, 13, 16, 26: the log lies in logs/, names the key file and the fingerprint, and holds no secret. */
    @Test
    fun `the log names the key file and the fingerprint and holds no key, token, code or verifier`() {
        val context = start()
        val client = client(selfSigned())
        val oldKey = accessKey()
        link(context, client)
        val renewed = send(client, "POST", "/api/v1/access-key", oldKey).body()
        send(client, "GET", "/api/v1/channels", accessKey())
        assertEquals(200, send(client, "PUT", "/api/v1/settings", accessKey(), """{"logLevel":"DEBUG"}""").statusCode())
        send(client, "GET", "/api/v1/settings", accessKey())
        val privateKey = Files.readString(folder.resolve("tls").resolve("self-signed-key.pem")).lines()[1]
        context.close()

        val log = Files.readString(folder.resolve("logs").resolve("playlistservice.log"))
        assertTrue("The access key for clients is in ${folder.resolve("access-key")}" in log, log)
        assertTrue("SHA-256 fingerprint" in log, log)
        listOf(oldKey, accessKey(), "Bearer", "code-it", "verifier-it", "1//refresh-it", privateKey).forEach { secret ->
            assertFalse(secret in log, "'$secret' is in the log")
        }
        assertTrue(accessKey() in renewed)
    }

    /** PS5 test 14 (DEC Q307): a given certificate is served, no self-signed one is created. */
    @Test
    fun `a given pem certificate is served instead of a self-signed one`() {
        val given = SelfSignedCertificate.ensure(folder.resolve("given"), Clock.systemUTC(), "given-host")
        val certificate = folder.resolve("cert.pem").also { Files.writeString(it, Pem.text(given.certificate)) }
        val key = folder.resolve("key.pem").also { Files.writeString(it, Pem.text(given.privateKey)) }

        start("--stfuok.playlistservice.tls.certificate=$certificate", "--stfuok.playlistservice.tls.private-key=$key")

        assertEquals(200, get(client(given.certificate), "/api/v1/version").statusCode())
        assertFalse(Files.exists(folder.resolve("tls")))
    }

    /** PS5 test 15: plain HTTP gets no API answer (Tomcat only answers its fixed "requires TLS" hint). */
    @Test
    fun `plain http on the port gets no api answer`() {
        start()

        val answer = runCatching {
            HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI("http://127.0.0.1:$port/api/v1/version")).build(), HttpResponse.BodyHandlers.ofString())
        }

        answer.onSuccess { assertEquals(400, it.statusCode()); assertFalse("apiVersion" in it.body(), it.body()) }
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

    /** PS7c item 18: POST /stop answers 202, then the service ends gracefully and frees its lock. */
    @Test
    fun aStopRequestEndsTheServiceAndFreesItsLock() {
        val context = start()
        val client = client(selfSigned())
        val key = java.nio.file.Files.readString(folder.resolve("access-key")).trim()

        val answer = send(client, "POST", "/api/v1/stop", key)
        val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(30)
        while (context.isActive && System.nanoTime() < deadline) Thread.onSpinWait()

        assertEquals(202, answer.statusCode())
        assertEquals(false, context.isActive)
        val lock = ink.stroh.stfuok.playlistservice.app.start.InstanceLock.claim(folder)
        assertEquals(true, lock != null)
        lock?.close()
    }
}
