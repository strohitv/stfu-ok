package ink.stroh.stfuok.playlistservice.app.tls

import org.bouncycastle.asn1.pkcs.PrivateKeyInfo
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.openssl.PEMKeyPair
import org.bouncycastle.openssl.PEMParser
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter
import org.bouncycastle.openssl.jcajce.JcaPEMWriter
import org.bouncycastle.openssl.jcajce.JcaPKCS8Generator
import java.io.StringWriter
import java.nio.file.Files
import java.nio.file.Path
import java.security.PrivateKey

/** PEM files of a certificate and its unencrypted private key (PS5 P6). */
object Pem {
    /** A certificate, or a private key as PKCS#8 ("PRIVATE KEY"), as PEM text. */
    fun text(item: Any): String {
        val pem = if (item is PrivateKey) JcaPKCS8Generator(item, null) else item
        return StringWriter().also { writer -> JcaPEMWriter(writer).use { it.writeObject(pem) } }.toString()
    }

    fun read(certificateFile: Path, keyFile: Path): TlsMaterial {
        val certificate = when (val item = parse(certificateFile)) {
            is X509CertificateHolder -> JcaX509CertificateConverter().getCertificate(item)
            else -> throw IllegalArgumentException("$certificateFile holds no certificate")
        }
        val key: PrivateKey = when (val item = parse(keyFile)) {
            is PrivateKeyInfo -> JcaPEMKeyConverter().getPrivateKey(item)
            is PEMKeyPair -> JcaPEMKeyConverter().getPrivateKey(item.privateKeyInfo)
            else -> throw IllegalArgumentException("$keyFile holds no unencrypted private key")
        }
        return TlsMaterial(certificate, key)
    }

    private fun parse(file: Path): Any? = Files.newBufferedReader(file).use { PEMParser(it).readObject() }
}
