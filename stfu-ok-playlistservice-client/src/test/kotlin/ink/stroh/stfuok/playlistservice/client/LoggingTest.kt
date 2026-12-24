package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.LinkJson
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS6 P7: DEBUG lines with method, path and status only; never the key, the sign-in code or the verifier. */
class LoggingTest {
    private val identity = TestTls.selfSigned("localhost")
    private val stub = HttpsStub(identity).apply {
        answer("GET", "/api/v1/channels", 200, "[]")
        answer("POST", "/api/v1/channels", 422, """{"code":"SIGN_IN_FAILED","category":"AUTHORIZATION_REQUIRED","detail":"refused"}""")
    }
    private val lines = mutableListOf<String>()
    private val logger = Logger.getLogger(HttpPlaylistServiceClient::class.java.name)
    private val handler = object : Handler() {
        override fun publish(record: LogRecord) {
            lines += java.text.MessageFormat.format(record.message, *(record.parameters ?: emptyArray()))
        }

        override fun flush() {}

        override fun close() {}
    }.apply { level = Level.ALL }

    init {
        logger.level = Level.ALL
        logger.addHandler(handler)
    }

    @AfterTest
    fun close() {
        logger.removeHandler(handler)
        logger.level = null
        stub.close()
    }

    @Test
    fun callsAreLoggedWithMethodPathAndStatusButNoSecret() {
        val client = HttpPlaylistServiceClient(PlaylistServiceConnection("localhost:${stub.port}", "secret-key-123", identity.fingerprint), systemTrust = TestTls.Ca().trust())

        client.channels()
        client.link(LinkJson("secret-code-456", "secret-verifier-789", "http://127.0.0.1:1/"))

        assertTrue(lines.any { "GET /api/v1/channels 200" in it }, "$lines")
        assertTrue(lines.any { "POST /api/v1/channels 422" in it }, "$lines")
        listOf("secret-key-123", "secret-code-456", "secret-verifier-789").forEach { secret -> assertFalse(lines.any { secret in it }, secret) }
    }
}
