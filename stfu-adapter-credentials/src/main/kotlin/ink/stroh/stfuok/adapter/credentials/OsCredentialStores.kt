package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException

/** Opens the secure storage of the operating system (DEC Q88). */
object OsCredentialStores {
    /** Connects and searches, never writes (DEC Q91); throws CredentialStoreException with the reason when unavailable. */
    fun open(osName: String, service: String): CredentialStore = when {
        osName.startsWith("Linux") -> SecretServiceCredentialStore.open(service)
        else -> throw CredentialStoreException("No secure storage of the operating system is supported on $osName")
    }
}
