package ink.stroh.stfuok.playlistservice.client

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyStore
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

/** One request the stub received. */
data class StubRequest(
    val method: String,
    val pathAndQuery: String,
    val authorization: String?,
    val contentType: String?,
    val body: String,
    val userAgent: String? = null,
)

/** A loopback HTTPS server with [identity] that answers what a test sets and records what it received. */
class HttpsStub(identity: TlsIdentity) : AutoCloseable {
    private class Answer(val status: Int, val body: String?, val headers: Map<String, String>, val hang: Boolean, val drop: Boolean = false)

    private val answers = mutableMapOf<String, Answer>()
    val requests = CopyOnWriteArrayList<StubRequest>()
    private val closed = CountDownLatch(1)
    private val threads = Executors.newCachedThreadPool()

    private val server: HttpsServer = HttpsServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        val password = "stub".toCharArray()
        val store = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            setKeyEntry("service", identity.key, password, identity.chain.toTypedArray())
        }
        val keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(store, password) }
        httpsConfigurator = HttpsConfigurator(SSLContext.getInstance("TLS").apply { init(keys.keyManagers, null, null) })
        createContext("/") { exchange -> handle(exchange) }
        executor = threads
        start()
    }

    val port: Int get() = server.address.port

    init {
        answer("GET", "/api/v1/version", 200, """{"version":"1.2.3","apiVersion":1}""")
    }

    /**
     * Answers [method] on [pathAndQuery] with [status] and [body] (JSON unless [headers] say otherwise); [hang] answers
     * only at close; [drop] closes the connection without an answer, so the client finds the service unreachable at once.
     */
    fun answer(
        method: String, pathAndQuery: String, status: Int, body: String? = null, headers: Map<String, String> = emptyMap(), hang: Boolean = false,
        drop: Boolean = false,
    ) {
        answers["$method $pathAndQuery"] = Answer(status, body, headers, hang, drop)
    }

    /** The requests other than the version check. */
    val keyedRequests: List<StubRequest> get() = requests.filterNot { it.pathAndQuery == "/api/v1/version" }

    private fun handle(exchange: HttpExchange) {
        val pathAndQuery = exchange.requestURI.rawPath + (exchange.requestURI.rawQuery?.let { "?$it" } ?: "")
        requests += StubRequest(
            exchange.requestMethod, pathAndQuery, exchange.requestHeaders.getFirst("Authorization"),
            exchange.requestHeaders.getFirst("Content-Type"), exchange.requestBody.readAllBytes().decodeToString(),
            exchange.requestHeaders.getFirst("User-Agent"),
        )
        val answer = answers["${exchange.requestMethod} $pathAndQuery"] ?: Answer(404, """{"code":"NOT_FOUND","category":"NOT_FOUND","detail":"stub"}""", emptyMap(), false)
        // A hanging answer waits until the stub closes, so a client timeout always comes first; no sleeping.
        if (answer.hang) closed.await(1, TimeUnit.MINUTES)
        if (answer.drop) return exchange.close()
        val bytes = answer.body?.encodeToByteArray()
        exchange.responseHeaders.add("Content-Type", "application/json")
        answer.headers.forEach { (name, value) -> exchange.responseHeaders.set(name, value) }
        exchange.sendResponseHeaders(answer.status, if (bytes == null) -1 else bytes.size.toLong())
        bytes?.let { exchange.responseBody.write(it) }
        exchange.close()
    }

    override fun close() {
        closed.countDown()
        server.stop(0)
        threads.shutdownNow()
    }
}
