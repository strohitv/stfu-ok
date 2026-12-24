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

    @Test
    fun aSelfSignedCertificateWithoutARememberedFingerprintIsUnknownAndNothingIsSent() {
        val identity = TestTls.selfSigned("localhost", "127.0.0.1")
        val stub = stub(identity)

        val failure = assertIs<ClientResult.Failure>(client("127.0.0.1:${stub.port}").version())
        assertEquals(ClientError.UnknownCertificate(identity.fingerprint, "CN=Test Service"), failure.error)
        assertEquals(emptyList(), stub.requests)
    }

    @Test
    fun theRememberedFingerprintIsTheIdentityWhateverTheHostNameAndSpelling() {
        val identity = TestTls.selfSigned("other.example")
        val stub = stub(identity)
        val spellings = listOf(identity.fingerprint, identity.fingerprint.lowercase(), identity.fingerprint.replace(":", ""), identity.fingerprint.replace(":", " "))

        for (address in listOf("127.0.0.1:${stub.port}", "localhost:${stub.port}")) {
            for (fingerprint in spellings) {
                assertEquals(ClientResult.Success(VersionJson("1.2.3", 1)), client(address, fingerprint).version(), "$address $fingerprint")
            }
        }
    }

    @Test
    fun anotherCertificateThanTheRememberedOneIsRefusedAndNothingIsSent() {
        val before = TestTls.selfSigned("localhost")
        val now = TestTls.selfSigned("localhost")
        val stub = stub(now)

        val failure = assertIs<ClientResult.Failure>(client("localhost:${stub.port}", before.fingerprint).version())
        assertEquals(ClientError.CertificateChanged(before.fingerprint, now.fingerprint), failure.error)
        assertEquals(emptyList(), stub.requests)
    }
}
