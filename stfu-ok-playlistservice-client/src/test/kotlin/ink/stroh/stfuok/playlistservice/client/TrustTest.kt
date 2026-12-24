package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.VersionJson
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyStore
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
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

    @Test
    fun aRedirectIsNotFollowed() {
        val identity = TestTls.selfSigned("localhost")
        val target = stub(identity)
        val stub = stub(identity)
        stub.answer("GET", "/api/v1/version", 302, headers = mapOf("Location" to "https://localhost:${target.port}/api/v1/version"))

        val failure = assertIs<ClientResult.Failure>(client("localhost:${stub.port}", identity.fingerprint).version())
        assertEquals(302, assertIs<ClientError.UnexpectedAnswer>(failure.error).status)
        assertEquals(emptyList(), target.requests)
    }

    @Test
    fun aPlainHttpServerIsUnreachableAndGetsNoRequestInClearText() {
        val received = CopyOnWriteArrayList<String>()
        val plain = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
            createContext("/") { exchange ->
                received += exchange.requestURI.toString()
                exchange.sendResponseHeaders(200, -1)
                exchange.close()
            }
            start()
        }
        try {
            val failure = assertIs<ClientResult.Failure>(client("localhost:${plain.address.port}", "00:11").version())
            assertIs<ClientError.Unreachable>(failure.error)
            assertEquals(emptyList(), received)
        } finally {
            plain.stop(0)
        }
    }

    @Test
    fun aSystemTrustWithoutAnyCertificateStillLeavesTheFingerprint() {
        val identity = TestTls.selfSigned("localhost")
        val stub = stub(identity)
        val empty = KeyStore.getInstance("PKCS12").apply { load(null, null) }
        val nothing = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(empty) }
            .trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()

        val client = HttpPlaylistServiceClient(PlaylistServiceConnection("localhost:${stub.port}", "key", identity.fingerprint), systemTrust = nothing)

        assertEquals(ClientResult.Success(VersionJson("1.2.3", 1)), client.version())
    }
}
