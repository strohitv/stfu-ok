package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.testkit.CredentialStoreContract

class KeyringCredentialStoreTest : CredentialStoreContract() {

    private val entries = InMemoryPasswordEntries()

    override fun createStore() = KeyringCredentialStore(entries, "stfu-ok")
}

/** Password entries in a map, keyed "service|account". */
class InMemoryPasswordEntries : PasswordEntries {
    val entries = sortedMapOf<String, String>()

    override fun get(service: String, account: String) = entries["$service|$account"]

    override fun set(service: String, account: String, password: String) {
        entries["$service|$account"] = password
    }

    override fun delete(service: String, account: String) {
        entries.remove("$service|$account")
    }
}
