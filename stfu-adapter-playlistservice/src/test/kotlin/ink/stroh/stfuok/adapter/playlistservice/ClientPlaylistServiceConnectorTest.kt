package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.ServiceTrust
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.Connected
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.ServiceTrust as ClientTrust
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7b P3, P5: the adapter turns the client's answers into the core's results. */
class ClientPlaylistServiceConnectorTest {
    private val service = FakePlaylistServiceClient()
    private val connector = ClientPlaylistServiceConnector { connection -> service.withKey(connection.accessKey) }

    private fun answerTo(error: ClientError): ConnectionTestResult {
        service.failNext(error)
        return connector.test("playlists.example.org", service.accessKey, null)
    }

    @Test
    fun everyClientErrorBecomesItsCoreResult() {
        val answers = mapOf(
            ClientError.UnknownCertificate("AB:CD", "CN=playlists") to ConnectionTestResult.UnknownCertificate("AB:CD", "CN=playlists"),
            ClientError.CertificateChanged("AB:CD", "EF:01") to ConnectionTestResult.CertificateChanged("AB:CD", "EF:01"),
            ClientError.InvalidAddress("ftp://x") to ConnectionTestResult.Failed(ConnectionFailure.INVALID_ADDRESS, "ftp://x"),
            ClientError.Unreachable("connection refused") to ConnectionTestResult.Failed(ConnectionFailure.UNREACHABLE, "connection refused"),
            ClientError.AccessDenied to ConnectionTestResult.Failed(ConnectionFailure.ACCESS_DENIED),
            ClientError.IncompatibleVersion("2.0.0", 2, 1) to ConnectionTestResult.Failed(ConnectionFailure.INCOMPATIBLE_VERSION, "2.0.0"),
            ClientError.ServiceError(500, "INTERNAL", "INTERNAL", "boom") to ConnectionTestResult.Failed(ConnectionFailure.SERVICE_ERROR, "INTERNAL"),
            ClientError.UnexpectedAnswer(502, "no JSON") to ConnectionTestResult.Failed(ConnectionFailure.UNEXPECTED_ANSWER, "502 no JSON"),
        )

        answers.forEach { (error, expected) -> assertEquals(expected, answerTo(error), error.toString()) }
    }

    @Test
    fun theSystemsTrustAndTheRememberedFingerprintAreToldApart() {
        fun trustedBy(trust: ClientTrust): ServiceTrust {
            val client = object : PlaylistServiceClient by service {
                override fun testConnection() = ClientResult.Success(Connected("1.0.0", 1, trust))
            }
            val connected = ClientPlaylistServiceConnector { client }.test("playlists.example.org", "key", null)
            return (connected as ConnectionTestResult.Connected).trust
        }

        assertEquals(listOf(ServiceTrust.SYSTEM, ServiceTrust.FINGERPRINT), listOf(trustedBy(ClientTrust.System), trustedBy(ClientTrust.Fingerprint("AB:CD"))))
    }

    @Test
    fun everyTestBuildsANewClientWithAddressKeyAndTheGivenCertificate() {
        val built = mutableListOf<PlaylistServiceConnection>()
        val recording = ClientPlaylistServiceConnector { connection -> built += connection; service.withKey(connection.accessKey) }

        recording.test("a.example.org", "key-a", "AB:CD")
        recording.test("b.example.org:8443", "key-b", null)

        assertEquals(
            listOf(PlaylistServiceConnection("a.example.org", "key-a", "AB:CD"), PlaylistServiceConnection("b.example.org:8443", "key-b", null)),
            built,
        )
    }
}
