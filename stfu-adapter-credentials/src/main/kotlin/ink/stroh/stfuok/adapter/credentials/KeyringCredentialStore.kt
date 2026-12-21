package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.ossecrets.PasswordEntries

/**
 * The OS store on Windows and macOS through java-keyring (DEC Q88, Q89): one entry per secret under [service] and
 * the account name "<account id or global>/<name>". These stores cannot list entries, so the names of an account's
 * secrets are kept in one more entry named by the account id alone, for [deleteAll].
 */
class KeyringCredentialStore(private val entries: PasswordEntries, private val service: String) : CredentialStore, AutoCloseable {

    @Synchronized
    override fun save(key: CredentialKey, secret: String): Unit = asCredentialStoreError {
        entries.set(service, entryName(key), secret)
        key.account?.let { account -> names(account).let { if (key.name !in it) writeNames(account, it + key.name) } }
    }

    @Synchronized
    override fun load(key: CredentialKey): String? = asCredentialStoreError { entries.get(service, entryName(key)) }

    @Synchronized
    override fun delete(key: CredentialKey): Unit = asCredentialStoreError {
        entries.delete(service, entryName(key))
        key.account?.let { account -> names(account).let { if (key.name in it) writeNames(account, it - key.name) } }
    }

    @Synchronized
    override fun deleteAll(account: AccountId) = asCredentialStoreError {
        names(account).forEach { entries.delete(service, entryName(CredentialKey(account, it))) }
        entries.delete(service, account.value)
    }

    override fun close() {
        (entries as? AutoCloseable)?.close()
    }

    private fun names(account: AccountId): List<String> =
        entries.get(service, account.value)?.split('\n')?.filter(String::isNotEmpty).orEmpty()

    private fun writeNames(account: AccountId, names: List<String>) =
        if (names.isEmpty()) entries.delete(service, account.value) else entries.set(service, account.value, names.joinToString("\n"))

    companion object {
        /** DEC Q89: the account name of a secret's entry in an OS store. */
        fun entryName(key: CredentialKey): String = "${key.account?.value ?: "global"}/${key.name}"
    }
}
