package ink.stroh.stfuok.core.domain

/**
 * Placeholder for the connection to the external playlist service (ADD 6, analysis/07 3.2, DEC Q52); stored and
 * edited later, no UI in version 1. The password will live in the credential store (DEC Q11), never here.
 */
data class PlaylistServiceSettings(
    val enabled: Boolean = false,
    val host: String = "",
    val port: Int? = null,
    val user: String = "",
    /** PS7b P1, P2: the service's address as the user enters it; the client adds https and the default port. */
    val address: String = "localhost",
    /** PS7b P2, DEC Q277: the fingerprint of the certificate trusted on first use, or null. */
    val trustedFingerprint: String? = null,
)
