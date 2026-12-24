package ink.stroh.stfuok.playlistservice.client

import java.net.ServerSocket
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS6 item 12, P2, P7: a service that cannot be reached gives Unreachable with a reason; no call throws. */
class UnreachableTest {
    private val identity = TestTls.selfSigned("localhost")

    private fun unreachable(address: String, requestTimeout: Duration = Duration.ofSeconds(60)): ClientError.Unreachable {
        val client = HttpPlaylistServiceClient(
            PlaylistServiceConnection(address, "key", identity.fingerprint),
            systemTrust = TestTls.Ca().trust(),
            requestTimeout = requestTimeout,
        )
        val failure = assertIs<ClientResult.Failure>(client.version())
        return assertIs<ClientError.Unreachable>(failure.error).also { assertTrue(it.reason.isNotBlank()) }
    }

    @Test
    fun aRefusedConnectionAnUnknownHostAndASlowAnswerAreUnreachable() {
        val closedPort = ServerSocket(0).use { it.localPort }
        unreachable("localhost:$closedPort")
        unreachable("no-such-host.invalid")
        HttpsStub(identity).use { stub ->
            stub.answer("GET", "/api/v1/version", 200, """{"version":"1","apiVersion":1}""", hang = true)
            unreachable("localhost:${stub.port}", requestTimeout = Duration.ofMillis(300))
        }
    }
}
