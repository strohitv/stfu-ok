package ink.stroh.stfuok.adapter.credentials

import com.github.javakeyring.KeyringStorageType
import ink.stroh.stfuok.ossecrets.JavaKeyringEntries
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException

/** Opens the secure storage of the operating system (DEC Q88). */
object OsCredentialStores {
    /** Connects and searches, never writes (DEC Q91); throws CredentialStoreException with the reason when unavailable. */
    fun open(osName: String, service: String): CredentialStore = when {
        osName.startsWith("Linux") -> SecretServiceCredentialStore.open(service)
        osName.startsWith("Windows") -> keyring(KeyringStorageType.WINDOWS_CREDENTIAL_STORE, "Windows Credential Manager", service)
        osName.startsWith("Mac") -> keyring(KeyringStorageType.OSX_KEYCHAIN, "macOS Keychain", service)
        else -> throw CredentialStoreException("No secure storage of the operating system is supported on $osName")
    }

    /** The probe reads an entry that does not exist (DEC Q91: no write). */
    private fun keyring(type: KeyringStorageType, storeName: String, service: String): CredentialStore {
        val entries = asCredentialStoreError { JavaKeyringEntries.open(type, storeName) }
        asCredentialStoreError { entries.get(service, "probe") }
        return KeyringCredentialStore(entries, service)
    }
}
