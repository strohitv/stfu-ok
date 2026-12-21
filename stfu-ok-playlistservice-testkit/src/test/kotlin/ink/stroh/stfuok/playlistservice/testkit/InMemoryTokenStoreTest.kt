package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore

class InMemoryTokenStoreTest : TokenStoreContract() {
    override fun createStore(): TokenStore = InMemoryTokenStore()
}
