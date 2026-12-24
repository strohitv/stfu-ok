package ink.stroh.stfuok.playlistservice.client

import java.security.KeyStore
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager

/** PS6 P5 (1), DEC Q307: what "the system trusts" means for the client. */
object SystemTrust {
    /** The Java runtime's trust store (cacerts): the public CAs, Let's Encrypt among them. */
    fun runtime(): X509ExtendedTrustManager =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(null as KeyStore?) }
            .trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()
}
