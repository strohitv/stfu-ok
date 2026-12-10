package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import java.nio.file.Path

/** The fallback when the OS secure storage is unavailable (DEC Q90). */
class EncryptedFileCredentialStore(private val file: Path) : CredentialStore {
    private val secrets = mutableMapOf<CredentialKey, String>()

    @Synchronized
    override fun save(key: CredentialKey, secret: String) {
        secrets[key] = secret
    }

    @Synchronized
    override fun load(key: CredentialKey): String? = secrets[key]

    @Synchronized
    override fun delete(key: CredentialKey) {
        secrets.remove(key)
    }

    @Synchronized
    override fun deleteAll(account: AccountId) {
        secrets.keys.removeIf { it.account == account }
    }
}
