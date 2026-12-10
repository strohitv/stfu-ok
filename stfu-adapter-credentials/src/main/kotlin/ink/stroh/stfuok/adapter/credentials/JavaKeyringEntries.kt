package ink.stroh.stfuok.adapter.credentials

import com.github.javakeyring.Keyring
import com.github.javakeyring.KeyringStorageType
import com.github.javakeyring.PasswordAccessException
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException

/**
 * Password entries in the Windows Credential Manager or the macOS Keychain through java-keyring (DEC Q88).
 * java-keyring tells a missing entry from other read failures only by message, so any failed read counts as
 * missing; a failed write is an error.
 */
class JavaKeyringEntries private constructor(private val keyring: Keyring) : PasswordEntries, AutoCloseable {

    override fun get(service: String, account: String): String? = try {
        keyring.getPassword(service, account)
    } catch (_: PasswordAccessException) {
        null
    }

    override fun set(service: String, account: String, password: String) = try {
        keyring.setPassword(service, account, password)
    } catch (failure: PasswordAccessException) {
        throw CredentialStoreException("The secure storage refused to store an entry: ${failure.message}", failure)
    }

    override fun delete(service: String, account: String) {
        if (get(service, account) == null) return
        try {
            keyring.deletePassword(service, account)
        } catch (failure: PasswordAccessException) {
            throw CredentialStoreException("The secure storage refused to delete an entry: ${failure.message}", failure)
        }
    }

    override fun close() = keyring.close()

    companion object {
        /** Loads the backend of [type]; throws CredentialStoreException naming [storeName] when it cannot be used. */
        fun open(type: KeyringStorageType, storeName: String): JavaKeyringEntries = try {
            JavaKeyringEntries(Keyring.create(type))
        } catch (failure: Exception) {
            throw CredentialStoreException("The $storeName is unavailable: ${failure.message}", failure)
        } catch (failure: LinkageError) {
            throw CredentialStoreException("The $storeName is unavailable: ${failure.message}", failure)
        }
    }
}
