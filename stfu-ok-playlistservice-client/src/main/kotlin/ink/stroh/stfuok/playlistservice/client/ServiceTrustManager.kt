package ink.stroh.stfuok.playlistservice.client

import java.net.Socket
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLEngine
import javax.net.ssl.X509ExtendedTrustManager

/**
 * PS6 P5 (DEC Q277, Q307): trusts the service's certificate when [systemTrust] does (with its host-name check), else
 * refuses it and remembers why, so the client can tell the caller the fingerprint.
 */
internal class ServiceTrustManager(private val systemTrust: X509ExtendedTrustManager) : X509ExtendedTrustManager() {

    /** The leaf certificate of the last refused handshake. */
    data class Refusal(val fingerprint: String, val subject: String)

    private val lastRefusal = AtomicReference<Refusal?>()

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
        } catch (refused: CertificateException) {
            val leaf = chain.first()
            lastRefusal.set(Refusal(fingerprintOf(leaf), leaf.subjectX500Principal.name))
            throw refused
        }
    }

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket) = refuseClients()

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine) = refuseClients()

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = refuseClients()

    private fun refuseClients(): Nothing = throw CertificateException("The client trusts servers only")

    override fun getAcceptedIssuers(): Array<X509Certificate> = systemTrust.acceptedIssuers

    companion object {
        /** SHA-256 of the certificate as hex pairs with ":", exactly as the service logs it (PS5 P6). */
        fun fingerprintOf(certificate: X509Certificate): String =
            MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }
    }
}
