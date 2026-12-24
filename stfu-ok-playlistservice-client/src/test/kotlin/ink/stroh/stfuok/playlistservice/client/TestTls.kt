package ink.stroh.stfuok.playlistservice.client

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Date
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager

/** A server's certificate chain (leaf first) and the leaf's key. */
class TlsIdentity(val chain: List<X509Certificate>, val key: PrivateKey) {
    val certificate: X509Certificate get() = chain.first()

    /** As the service logs it (PS5 P6): SHA-256 hex pairs with ":". */
    val fingerprint: String
        get() = MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }
}

/** Test certificates: a CA that plays the system's trust (PS6 P5 (1)) and self-signed ones (trust on first use). */
object TestTls {
    private fun keys(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun sanOf(names: List<String>) = GeneralNames(
        names.map { if (it.first().isDigit() || ':' in it) GeneralName(GeneralName.iPAddress, it) else GeneralName(GeneralName.dNSName, it) }
            .toTypedArray(),
    )

    private fun certificate(subject: String, issuer: String, publicKeys: KeyPair, signer: PrivateKey, names: List<String>, ca: Boolean): X509Certificate {
        val now = Instant.now()
        val builder = JcaX509v3CertificateBuilder(
            X500Name(issuer), BigInteger(64, SecureRandom()), Date.from(now.minus(Duration.ofHours(1))), Date.from(now.plus(Duration.ofDays(2))),
            X500Name(subject), publicKeys.public,
        )
        if (ca) builder.addExtension(Extension.basicConstraints, true, BasicConstraints(true))
        if (names.isNotEmpty()) builder.addExtension(Extension.subjectAlternativeName, false, sanOf(names))
        return JcaX509CertificateConverter().getCertificate(builder.build(JcaContentSignerBuilder("SHA256withECDSA").build(signer)))
    }

    fun selfSigned(vararg names: String): TlsIdentity {
        val keys = keys()
        return TlsIdentity(listOf(certificate("CN=Test Service", "CN=Test Service", keys, keys.private, names.toList(), ca = false)), keys.private)
    }

    class Ca {
        private val keys = keys()
        val certificate = certificate("CN=Test CA", "CN=Test CA", keys, keys.private, emptyList(), ca = true)

        fun issue(vararg names: String): TlsIdentity {
            val leafKeys = keys()
            return TlsIdentity(listOf(certificate("CN=Issued Service", "CN=Test CA", leafKeys, keys.private, names.toList(), ca = false), certificate), leafKeys.private)
        }

        /** The "system trust" of a test: exactly this CA. */
        fun trust(): X509ExtendedTrustManager {
            val store = KeyStore.getInstance("PKCS12").apply { load(null, null); setCertificateEntry("ca", certificate) }
            return TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
                .trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()
        }
    }
}
