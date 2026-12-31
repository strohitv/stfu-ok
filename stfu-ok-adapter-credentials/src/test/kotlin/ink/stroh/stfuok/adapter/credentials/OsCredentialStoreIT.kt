package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.testkit.CredentialStoreContract
import org.junit.jupiter.api.AfterEach

/**
 * DEC Q93: the contract against the real secure storage of this OS (Secret Service on Linux, Credential Manager on
 * Windows, Keychain on macOS) under the service "stfu-ok-test"; every entry the tests made is removed afterwards.
 */
class OsCredentialStoreIT : CredentialStoreContract() {

    private val opened = mutableListOf<CredentialStore>()

    override fun createStore(): CredentialStore = OsCredentialStores.open(System.getProperty("os.name"), SERVICE).also { opened += it }

    @AfterEach
    fun removeTheTestEntries() {
        val store = createStore()
        store.deleteAll(accountA)
        store.deleteAll(accountB)
        store.delete(globalPassword)
        opened.forEach { (it as? AutoCloseable)?.close() }
    }

    private companion object {
        const val SERVICE = "stfu-ok-test"
    }
}
