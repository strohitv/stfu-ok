package ink.stroh.stfuok.playlistservice.client

import java.net.Socket
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLEngine
import javax.net.ssl.X509ExtendedTrustManager

/**
 * PS6 P5 (DEC Q277, Q307): trusts the service's certificate when [systemTrust] does (with its host-name check), or
 * when its fingerprint is the remembered one (then the host name is not checked: the pin is the identity); else it
 * refuses it and remembers why, so the client can tell the caller the fingerprint.
 */
internal class ServiceTrustManager(
    private val systemTrust: X509ExtendedTrustManager,
    rememberedFingerprint: String?,
) : X509ExtendedTrustManager() {
    private val remembered = rememberedFingerprint?.let(::normalized)

    /** The leaf certificate of the last refused handshake. */
    data class Refusal(val fingerprint: String, val subject: String)

    private val lastRefusal = AtomicReference<Refusal?>()
    private val lastTrust = AtomicReference<ServiceTrust?>()

    /** How the last accepted certificate was trusted. */
    fun lastTrust(): ServiceTrust? = lastTrust.get()

    /** The last refusal, cleared by reading it. */
    fun takeRefusal(): Refusal? = lastRefusal.getAndSet(null)

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine) =
        decide(chain) { systemTrust.checkServerTrusted(chain, authType, engine) }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket) =
        decide(chain) { systemTrust.checkServerTrusted(chain, authType, socket) }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) =
        decide(chain) { systemTrust.checkServerTrusted(chain, authType) }

    private fun decide(chain: Array<X509Certificate>, bySystem: () -> Unit) {
        try {
            bySystem()
            lastTrust.set(ServiceTrust.System)
        } catch (refused: Exception) {
            // A CertificateException, or a RuntimeException of a system trust without any certificate.
            val leaf = chain.first()
            val fingerprint = fingerprintOf(leaf)
            if (remembered != null && normalized(fingerprint) == remembered) {
                lastTrust.set(ServiceTrust.Fingerprint(fingerprint))
                return
            }
            lastRefusal.set(Refusal(fingerprint, leaf.subjectX500Principal.name))
            throw refused as? CertificateException ?: CertificateException("The system does not trust the certificate", refused)
        }
    }

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket) = refuseClients()

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine) = refuseClients()

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = refuseClients()

    private fun refuseClients(): Nothing = throw CertificateException("The client trusts servers only")

    override fun getAcceptedIssuers(): Array<X509Certificate> = systemTrust.acceptedIssuers

    companion object {
        /** A fingerprint as the user may paste it: any case, with or without ":" or spaces. */
        private fun normalized(fingerprint: String) = fingerprint.filterNot { it == ':' || it.isWhitespace() }.uppercase()

        /** SHA-256 of the certificate as hex pairs with ":", exactly as the service logs it (PS5 P6). */
        fun fingerprintOf(certificate: X509Certificate): String =
            MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }
    }
}
