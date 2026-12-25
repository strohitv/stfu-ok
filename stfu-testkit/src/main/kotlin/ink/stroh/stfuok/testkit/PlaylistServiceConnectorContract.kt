package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [PlaylistServiceConnector] fulfils (PS7b P3): the fake and the adapter on the PS6 client. */
abstract class PlaylistServiceConnectorContract {

    protected abstract fun connector(): PlaylistServiceConnector

    @Test
    fun hostPortAndHttpsAddressesAreValidOtherSchemesBadPortsAndBlanksAreNot() {
        val connector = connector()
        val addresses = listOf("playlists.example.org", "playlists.example.org:8443", "https://playlists.example.org/service", "http://x", "x:0", "")

        assertEquals(listOf(true, true, true, false, false, false), addresses.map(connector::isValidAddress))
    }
}
