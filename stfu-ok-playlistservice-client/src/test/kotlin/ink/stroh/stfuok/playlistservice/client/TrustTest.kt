package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.VersionJson
import org.junit.jupiter.api.AfterEach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS6 items 6-11, P5 (DEC Q277, Q307): which certificate the client trusts, against loopback HTTPS stubs. */
class TrustTest {
    private val ca = TestTls.Ca()
    private val stubs = mutableListOf<HttpsStub>()

    @AfterEach
    fun close() = stubs.forEach(HttpsStub::close)

    private fun stub(identity: TlsIdentity) = HttpsStub(identity).also { stubs += it }

    private fun client(address: String, fingerprint: String? = null) =
        HttpPlaylistServiceClient(PlaylistServiceConnection(address, "key", fingerprint), systemTrust = ca.trust())

    @Test
    fun aCertificateTheSystemTrustsWorksWithoutAndDespiteAFingerprint() {
        val stub = stub(ca.issue("localhost"))

        assertEquals(ClientResult.Success(VersionJson("1.2.3", 1)), client("localhost:${stub.port}").version())
        assertEquals(ClientResult.Success(VersionJson("1.2.3", 1)), client("localhost:${stub.port}", "00:11:22").version())
    }

    @Test
    fun aSystemTrustedCertificateForAnotherHostIsAnUnknownCertificate() {
        val identity = ca.issue("service.example")
        val stub = stub(identity)

        val failure = assertIs<ClientResult.Failure>(client("localhost:${stub.port}").version())
        assertEquals(ClientError.UnknownCertificate(identity.fingerprint, "CN=Issued Service"), failure.error)
    }
}
