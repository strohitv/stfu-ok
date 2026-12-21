package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.TokenStoreContract
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** PS3 P8: one OS store entry per channel, "channel/<id>" under the service name. */
class OsTokenStoreTest : TokenStoreContract() {

    private val entries = object : PasswordEntries {
        val values = mutableMapOf<Pair<String, String>, String>()

        override fun get(service: String, account: String): String? = values[service to account]

        override fun set(service: String, account: String, password: String) {
            values[service to account] = password
        }

        override fun delete(service: String, account: String) {
            values.remove(service to account)
        }
    }

    override fun createStore(): TokenStore = OsTokenStore(entries, "stfu-ok-playlistservice")

    @Test
    fun eachChannelHasItsOwnEntryUnderTheServiceName() {
        createStore().save(ChannelId(7), "token")

        assertEquals(mapOf(("stfu-ok-playlistservice" to "channel/7") to "token"), entries.values)
    }

    @Test
    fun anOperatingSystemWithoutASupportedStoreGivesTheReason() {
        val failure = assertFailsWith<SecretStoreException> { OsTokenStore.open("FreeBSD", "stfu-ok-playlistservice-test") }

        assertEquals("No secure storage of the operating system is supported on FreeBSD", failure.message)
    }
}
