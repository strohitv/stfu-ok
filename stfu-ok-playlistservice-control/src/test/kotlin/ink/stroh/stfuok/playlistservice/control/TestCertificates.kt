package ink.stroh.stfuok.playlistservice.control

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date

/** A self-signed test certificate as PEM and its fingerprint as the service logs it (SHA-256 hex pairs with ":"). */
object TestCertificates {
    class Pem(val text: String, val fingerprint: String)

    fun selfSigned(): Pem {
        val keys = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val now = Instant.now()
        val builder = JcaX509v3CertificateBuilder(
            X500Name("CN=STFU-OK Playlistservice"), BigInteger(64, SecureRandom()), Date.from(now.minus(Duration.ofHours(1))),
            Date.from(now.plus(Duration.ofDays(2))), X500Name("CN=STFU-OK Playlistservice"), keys.public,
        )
        val certificate: X509Certificate = JcaX509CertificateConverter().getCertificate(builder.build(JcaContentSignerBuilder("SHA256withECDSA").build(keys.private)))
        val pem = "-----BEGIN CERTIFICATE-----\n" + Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(certificate.encoded) + "\n-----END CERTIFICATE-----\n"
        return Pem(pem, MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) })
    }
}
