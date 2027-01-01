package ink.stroh.stfuok.playlistservice.app.client

import ink.stroh.stfuok.playlistservice.app.PlaylistService
import ink.stroh.stfuok.playlistservice.app.tls.Pem
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.Connected
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.ServiceTrust
import ink.stroh.stfuok.playlistservice.testapp.FullAppTestConfiguration
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import org.springframework.context.ConfigurableApplicationContext
import java.math.BigInteger
import java.net.ServerSocket
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Date
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS6 items 27, 28, P5 (DEC Q277, Q307): trust on first use and a system-trusted certificate on the real service. */
class ClientTrustIT {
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

    private fun accessKey(): String = Files.readString(folder.resolve("access-key")).trim()

    private fun client(fingerprint: String?, trust: X509ExtendedTrustManager = trusting(), address: String = "127.0.0.1:$port") =
        HttpPlaylistServiceClient(PlaylistServiceConnection(address, accessKey(), fingerprint), systemTrust = trust)

    /** A system trust of exactly [certificates] (none: only fingerprints count). */
    private fun trusting(vararg certificates: X509Certificate): X509ExtendedTrustManager {
        val store = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            certificates.forEachIndexed { index, certificate -> setCertificateEntry("ca-$index", certificate) }
        }
        return TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
            .trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()
    }

    /** The fingerprints the service logged at its starts, in order (PS5 P6). */
    private fun loggedFingerprints(): List<String> =
        Regex("SHA-256 fingerprint ([0-9A-F:]+)").findAll(Files.readString(folder.resolve("logs").resolve("playlistservice.log")))
            .map { it.groupValues[1] }.toList()

    @OptIn(ExperimentalPathApi::class)
    @Test
    fun `the first connection shows the logged fingerprint, which then works, and a new certificate is refused`() {
        start()
        val logged = loggedFingerprints().single()

        assertEquals(ClientResult.Failure(ClientError.UnknownCertificate(logged, "CN=STFU-OK Playlistservice")), client(null).testConnection())
        assertEquals(ServiceTrust.Fingerprint(logged), assertIs<ClientResult.Success<Connected>>(client(logged).testConnection()).value.trust)

        contexts.removeLast().close()
        folder.resolve("tls").deleteRecursively()
        start()
        val renewed = loggedFingerprints().last()

        assertEquals(ClientResult.Failure(ClientError.CertificateChanged(logged, renewed)), client(logged).testConnection())
    }

    @Test
    fun `a given certificate from a ca the system trusts works without a fingerprint`() {
        val caKeys = keys()
        val ca = certificate("CN=IT CA", "CN=IT CA", caKeys.public, caKeys.private, null, ca = true)
        val serviceKeys = keys()
        val names = GeneralNames(arrayOf(GeneralName(GeneralName.dNSName, "localhost"), GeneralName(GeneralName.iPAddress, "127.0.0.1")))
        val given = certificate("CN=IT Service", "CN=IT CA", serviceKeys.public, caKeys.private, names, ca = false)
        val certificateFile = folder.resolve("cert.pem").also { Files.writeString(it, Pem.text(given)) }
        val keyFile = folder.resolve("key.pem").also { Files.writeString(it, Pem.text(serviceKeys.private)) }
        start("--stfuok.playlistservice.tls.certificate=$certificateFile", "--stfuok.playlistservice.tls.private-key=$keyFile")

        val connected = assertIs<ClientResult.Success<Connected>>(client(null, trusting(ca), "localhost:$port").testConnection())
        assertEquals(ServiceTrust.System, connected.value.trust)
    }

    private fun keys() = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun certificate(
        subject: String,
        issuer: String,
        publicKey: java.security.PublicKey,
        signer: java.security.PrivateKey,
        names: GeneralNames?,
        ca: Boolean,
    ): X509Certificate {
        val now = Instant.now()
        val builder = JcaX509v3CertificateBuilder(
            X500Name(issuer), BigInteger(64, SecureRandom()), Date.from(now.minus(Duration.ofHours(1))), Date.from(now.plus(Duration.ofDays(2))),
            X500Name(subject), publicKey,
        )
        if (ca) builder.addExtension(Extension.basicConstraints, true, BasicConstraints(true))
        names?.let { builder.addExtension(Extension.subjectAlternativeName, false, it) }
        return JcaX509CertificateConverter().getCertificate(builder.build(JcaContentSignerBuilder("SHA256withECDSA").build(signer)))
    }
}
