package ink.stroh.stfuok.core.domain

/**
 * The connection to the playlist service (DEC Q289, PS7b P2), edited in the settings dialog. The access key lives in
 * the credential store (DEC Q278), never here.
 */
data class PlaylistServiceSettings(
    val enabled: Boolean = false,
    /** PS7b P1, P2: the service's address as the user enters it; the client adds https and the default port. */
    val address: String = "localhost",
    /** PS7b P2, DEC Q277: the fingerprint of the certificate trusted on first use, or null. */
    val trustedFingerprint: String? = null,
)
