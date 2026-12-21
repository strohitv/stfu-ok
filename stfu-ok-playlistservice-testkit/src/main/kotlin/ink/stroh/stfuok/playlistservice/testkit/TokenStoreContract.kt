package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Contract every [TokenStore] implementation must fulfil (PS2 test 36; the real ones follow in PS3, DEC Q291). */
abstract class TokenStoreContract {

    protected abstract fun createStore(): TokenStore

    @Test
    fun aSavedCredentialIsLoadedPerChannelAndReplacedBySavingAgain() {
        val store = createStore()

        store.save(ChannelId(1), "{\"refresh\":\"one\"}")
        store.save(ChannelId(2), "two")
        store.save(ChannelId(1), "one again")

        assertEquals("one again", store.load(ChannelId(1)))
        assertEquals("two", store.load(ChannelId(2)))
        assertNull(store.load(ChannelId(3)))
    }

    @Test
    fun aDeletedCredentialIsGoneAndDeletingAMissingOneDoesNothing() {
        val store = createStore()
        store.save(ChannelId(1), "one")
        store.save(ChannelId(2), "two")

        store.delete(ChannelId(1))
        store.delete(ChannelId(3))

        assertNull(store.load(ChannelId(1)))
        assertEquals("two", store.load(ChannelId(2)))
    }
}
