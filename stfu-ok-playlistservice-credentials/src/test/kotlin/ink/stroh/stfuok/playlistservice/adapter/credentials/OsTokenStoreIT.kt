package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.TokenStoreContract
import org.junit.jupiter.api.AfterEach

/**
 * PS3 test 19, like DEC Q93: the token store contract against the real secure storage of this OS (Secret Service on
 * Linux, Credential Manager on Windows, Keychain on macOS) under the service "stfu-ok-playlistservice-test"; every
 * entry the tests made is removed afterwards.
 */
class OsTokenStoreIT : TokenStoreContract() {

    private val opened = mutableListOf<OsTokenStore>()

    override fun createStore(): TokenStore = OsTokenStore.open(System.getProperty("os.name"), SERVICE).also { opened += it }

    @AfterEach
    fun removeTheTestEntries() {
        val store = createStore()
        (1L..3L).forEach { store.delete(ChannelId(it)) }
        opened.forEach(OsTokenStore::close)
    }

    private companion object {
        const val SERVICE = "stfu-ok-playlistservice-test"
    }
}
