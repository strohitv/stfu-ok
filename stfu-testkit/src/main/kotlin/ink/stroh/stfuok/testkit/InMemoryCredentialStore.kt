package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore

/** The credential store fake: secrets in a map. */
class InMemoryCredentialStore : CredentialStore {
    private val secrets = mutableMapOf<CredentialKey, String>()

    override fun save(key: CredentialKey, secret: String) {
        secrets[key] = secret
    }

    override fun load(key: CredentialKey): String? = secrets[key]

    override fun delete(key: CredentialKey) {
        secrets.remove(key)
    }

    override fun deleteAll(account: AccountId) {
        secrets.keys.removeIf { it.account == account }
    }
}
