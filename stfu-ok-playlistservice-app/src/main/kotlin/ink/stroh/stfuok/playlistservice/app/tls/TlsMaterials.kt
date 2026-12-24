package ink.stroh.stfuok.playlistservice.app.tls

import ink.stroh.stfuok.playlistservice.app.settings.TlsSource
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings.Companion.TLS_CERTIFICATE
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings.Companion.TLS_KEYSTORE
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings.Companion.TLS_PRIVATE_KEY
import ink.stroh.stfuok.playlistservice.app.start.ServiceStartException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.time.Clock

/** PS5 P6, DEC Q307: the certificate the service serves: the given one as it is, else the self-signed one. */
object TlsMaterials {
    fun load(source: TlsSource, folder: Path, clock: Clock, hostName: String): TlsMaterial = when (source) {
        TlsSource.SelfSigned -> SelfSignedCertificate.ensure(folder, clock, hostName)
        is TlsSource.Pem -> pem(source)
        is TlsSource.Keystore -> keystore(source)
    }

    private fun pem(source: TlsSource.Pem): TlsMaterial = try {
        Pem.read(source.certificate, source.privateKey)
    } catch (failure: Exception) {
        if (failure !is IOException && failure !is IllegalArgumentException) throw failure
        throw ServiceStartException(
            "The certificate ${source.certificate} ($TLS_CERTIFICATE) and its key ${source.privateKey} ($TLS_PRIVATE_KEY) " +
                "cannot be used: ${failure.javaClass.simpleName}: ${failure.message}",
        )
    }

    /** The first key entry of a PKCS12 keystore; the key has the keystore's password. */
    private fun keystore(source: TlsSource.Keystore): TlsMaterial {
        val password = source.password.toCharArray()
        val store = try {
            KeyStore.getInstance("PKCS12").apply { Files.newInputStream(source.file).use { load(it, password) } }
        } catch (_: Exception) {
            // The reason is not shown: it is either a missing file or a wrong password, and never names the password.
            throw ServiceStartException(
                "The keystore ${source.file} ($TLS_KEYSTORE) cannot be opened: missing, damaged, not PKCS12 or a wrong password",
            )
        }
        val alias = store.aliases().toList().firstOrNull { store.isKeyEntry(it) }
            ?: throw ServiceStartException("The keystore ${source.file} ($TLS_KEYSTORE) holds no private key")
        return TlsMaterial(store.getCertificate(alias) as X509Certificate, store.getKey(alias, password) as PrivateKey)
    }
}
