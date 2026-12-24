package ink.stroh.stfuok.playlistservice.app.tls

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.math.BigInteger
import ink.stroh.stfuok.playlistservice.adapter.credentials.OwnerOnlyFiles
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.time.Clock
import java.time.Duration
import java.util.Date

/** The certificate the service serves and its private key. */
class TlsMaterial(val certificate: X509Certificate, val privateKey: PrivateKey) {
    /** The SHA-256 fingerprint as hex pairs: not secret, the user compares it on first use (PS6). */
    val fingerprint: String
        get() = MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }

    override fun toString() = "TlsMaterial(${certificate.subjectX500Principal})"
}

/**
 * PS5 P6, DEC Q277: the self-signed certificate the service creates at its first start, used when no certificate is
 * given. The client trusts it on first use by its fingerprint (PS6), so the names only help other tools.
 */
object SelfSignedCertificate {
    private val VALIDITY: Duration = Duration.ofDays(3652)
    private const val SUBJECT = "CN=STFU-OK Playlistservice"

    const val FOLDER = "tls"
    const val CERTIFICATE_FILE = "self-signed-certificate.pem"
    const val KEY_FILE = "self-signed-key.pem"

    /** The pair in tls/ of [folder]; created there (the key owner-only) when it is not there yet. */
    fun ensure(folder: Path, clock: Clock, hostName: String): TlsMaterial {
        val tls = folder.resolve(FOLDER)
        val certificateFile = tls.resolve(CERTIFICATE_FILE)
        val keyFile = tls.resolve(KEY_FILE)
        if (Files.isRegularFile(certificateFile) && Files.isRegularFile(keyFile)) return Pem.read(certificateFile, keyFile)
        val material = create(clock, hostName)
        Files.createDirectories(tls)
        val temporary = OwnerOnlyFiles.createTemporary(tls, KEY_FILE)
        Files.writeString(temporary, Pem.text(material.privateKey))
        Files.move(temporary, keyFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        Files.writeString(certificateFile, Pem.text(material.certificate))
        return material
    }

    private fun create(clock: Clock, hostName: String): TlsMaterial {
        val keys = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val now = clock.instant()
        val names = GeneralNames(
            arrayOf(
                GeneralName(GeneralName.dNSName, "localhost"),
                GeneralName(GeneralName.dNSName, hostName),
                GeneralName(GeneralName.iPAddress, "127.0.0.1"),
                GeneralName(GeneralName.iPAddress, "::1"),
            ),
        )
        val builder = JcaX509v3CertificateBuilder(
            X500Name(SUBJECT),
            BigInteger(127, SecureRandom()),
            Date.from(now),
            Date.from(now.plus(VALIDITY)),
            X500Name(SUBJECT),
            keys.public,
        ).addExtension(Extension.subjectAlternativeName, false, names)
        val signer = JcaContentSignerBuilder("SHA256withECDSA").build(keys.private)
        val certificate = JcaX509CertificateConverter().getCertificate(builder.build(signer))
        return TlsMaterial(certificate, keys.private)
    }
}
