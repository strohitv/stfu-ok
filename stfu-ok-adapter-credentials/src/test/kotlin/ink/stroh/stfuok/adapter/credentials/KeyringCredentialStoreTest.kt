package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.testkit.CredentialStoreContract
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class KeyringCredentialStoreTest : CredentialStoreContract() {

    private val entries = InMemoryPasswordEntries()

    override fun createStore() = KeyringCredentialStore(entries, "stfu-ok")

    /** DEC Q89: service "stfu-ok", account "<account id or global>/<name>", plus the list of an account's names. */
    @Test
    fun entriesAreNamedByOwnerAndNameAndAnAccountListsItsNames() {
        val store = createStore()

        store.save(oauthOfA, "token-of-a")
        store.save(CredentialKey(accountA, "mail"), "mail-of-a")
        store.save(globalPassword, "global")

        assertEquals(
            mapOf(
                "stfu-ok|contract-account-a" to "google-oauth\nmail",
                "stfu-ok|contract-account-a/google-oauth" to "token-of-a",
                "stfu-ok|contract-account-a/mail" to "mail-of-a",
                "stfu-ok|global/contract-password" to "global",
            ),
            entries.entries,
        )
        store.delete(oauthOfA)
        assertEquals("mail", entries.entries["stfu-ok|contract-account-a"])
        store.delete(CredentialKey(accountA, "mail"))
        assertEquals(mapOf("stfu-ok|global/contract-password" to "global"), entries.entries)
    }

    @Test
    fun closingClosesTheKeyring() {
        KeyringCredentialStore(entries, "stfu-ok").close()

        assertEquals(true, entries.closed)
    }
}

/** Password entries in a map, keyed "service|account"; [closed] after close. */
class InMemoryPasswordEntries : PasswordEntries, AutoCloseable {
    val entries = sortedMapOf<String, String>()
    var closed = false

    override fun close() {
        closed = true
    }

    override fun get(service: String, account: String) = entries["$service|$account"]

    override fun set(service: String, account: String, password: String) {
        entries["$service|$account"] = password
    }

    override fun delete(service: String, account: String) {
        entries.remove("$service|$account")
    }
}
