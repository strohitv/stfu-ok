package ink.stroh.stfuok.ossecrets

import com.github.javakeyring.KeyringStorageType

/** The secure storage of the operating system for both programs (DEC Q91, PS3 P3): Secret Service, Credential Manager, Keychain. */
object OsPasswordEntries {
    /** Opens the store of [osName] and probes it for [service] without writing; throws SecretStoreException with the reason. */
    fun open(osName: String, service: String): PasswordEntries = when {
        osName.startsWith("Linux") -> SecretServiceEntries.open(service)
        osName.startsWith("Windows") -> keyring(KeyringStorageType.WINDOWS_CREDENTIAL_STORE, "Windows Credential Manager", service)
        osName.startsWith("Mac") -> keyring(KeyringStorageType.OSX_KEYCHAIN, "macOS Keychain", service)
        else -> throw SecretStoreException("No secure storage of the operating system is supported on $osName")
    }

    private fun keyring(type: KeyringStorageType, storeName: String, service: String): PasswordEntries {
        val entries = JavaKeyringEntries.open(type, storeName)
        entries.get(service, "probe")
        return entries
    }
}
