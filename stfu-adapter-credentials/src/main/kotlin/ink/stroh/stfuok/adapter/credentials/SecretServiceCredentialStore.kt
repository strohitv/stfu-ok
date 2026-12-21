package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.ossecrets.SecretServiceItems

/**
 * The OS store on Linux: the freedesktop Secret Service (DEC Q88) through [SecretServiceItems]. Items carry the
 * attributes service, account ("<account id or global>/<name>", DEC Q89) and owner (for deleteAll).
 */
class SecretServiceCredentialStore private constructor(
    private val items: SecretServiceItems,
    private val service: String,
) : CredentialStore, AutoCloseable {

    override fun save(key: CredentialKey, secret: String) = asCredentialStoreError {
        items.save("$service ${KeyringCredentialStore.entryName(key)}", attributes(key), secret)
    }

    override fun load(key: CredentialKey): String? = asCredentialStoreError { items.load(attributes(key)) }

    override fun delete(key: CredentialKey) = asCredentialStoreError { items.delete(attributes(key)) }

    override fun deleteAll(account: AccountId) = asCredentialStoreError {
        items.delete(mapOf(SERVICE to service, OWNER to account.value))
    }

    override fun close() = items.close()

    private fun attributes(key: CredentialKey) =
        mapOf(SERVICE to service, ACCOUNT to KeyringCredentialStore.entryName(key), OWNER to (key.account?.value ?: "global"))

    companion object {
        private const val SERVICE = "service"
        private const val ACCOUNT = "account"
        private const val OWNER = "owner"

        /** Connects and searches (no write, no prompt, DEC Q91); throws CredentialStoreException when unavailable. */
        fun open(service: String): SecretServiceCredentialStore =
            SecretServiceCredentialStore(asCredentialStoreError { SecretServiceItems.open(mapOf(SERVICE to service)) }, service)
    }
}
