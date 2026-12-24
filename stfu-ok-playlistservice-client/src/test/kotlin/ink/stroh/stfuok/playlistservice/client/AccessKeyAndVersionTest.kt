package ink.stroh.stfuok.playlistservice.client

import org.junit.jupiter.api.AfterEach
import kotlin.test.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS6 items 13-17, P2, P6 (DEC Q278, Q295): the access key and the API version check. */
class AccessKeyAndVersionTest {
    private val identity = TestTls.selfSigned("localhost")
    private val stub = HttpsStub(identity).apply { answer("GET", "/api/v1/channels", 200, "[]") }

    @AfterEach
    fun close() = stub.close()

    private fun client(key: String = "the-key") =
        HttpPlaylistServiceClient(PlaylistServiceConnection("localhost:${stub.port}", key, identity.fingerprint), systemTrust = TestTls.Ca().trust())

    @Test
    fun everyKeyedCallSendsTheKeyAndTheVersionCallNone() {
        val client = client()
        client.version()
        assertEquals(ClientResult.Success(emptyList()), client.channels())

        assertEquals(listOf(null), stub.requests.filter { it.pathAndQuery == "/api/v1/version" }.map { it.authorization }.distinct())
        assertEquals("Bearer the-key", stub.requests.single { it.pathAndQuery == "/api/v1/channels" }.authorization)
    }

    @Test
    fun aRefusedKeyIsAccessDenied() {
        stub.answer("GET", "/api/v1/channels", 401, """{"code":"ACCESS_DENIED","category":"ACCESS_DENIED","detail":"The access key is missing or wrong"}""")

        assertEquals(ClientResult.Failure(ClientError.AccessDenied), client("wrong").channels())
    }

    @Test
    fun anotherApiVersionIsIncompatibleAndNoKeyedCallIsMade() {
        stub.answer("GET", "/api/v1/version", 200, """{"version":"9.0.0","apiVersion":2}""")

        assertEquals(ClientResult.Failure(ClientError.IncompatibleVersion("9.0.0", 2, 1)), client().channels())
        assertEquals(emptyList(), stub.keyedRequests)
    }

    @Test
    fun aFittingVersionIsAskedOncePerInstanceAndAgainAfterAnUnreachableService() {
        val client = HttpPlaylistServiceClient(
            PlaylistServiceConnection("localhost:${stub.port}", "the-key", identity.fingerprint),
            systemTrust = TestTls.Ca().trust(),
            requestTimeout = Duration.ofMillis(300),
        )
        fun versionChecks() = stub.requests.count { it.pathAndQuery == "/api/v1/version" }

        client.channels()
        client.channels()
        assertEquals(1, versionChecks())

        stub.answer("GET", "/api/v1/channels", 200, "[]", hang = true)
        assertIs<ClientError.Unreachable>(assertIs<ClientResult.Failure>(client.channels()).error)
        stub.answer("GET", "/api/v1/channels", 200, "[]")
        client.channels()
        assertEquals(2, versionChecks())
    }
}
