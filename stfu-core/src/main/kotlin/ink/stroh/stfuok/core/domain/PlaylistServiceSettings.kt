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
)
