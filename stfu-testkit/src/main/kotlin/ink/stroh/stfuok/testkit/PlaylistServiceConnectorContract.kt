package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Contract every [PlaylistServiceConnector] fulfils (PS7b P3): the fake and the adapter on the PS6 client. */
abstract class PlaylistServiceConnectorContract {

    protected abstract fun connector(): PlaylistServiceConnector

    /** A reachable service's address, its access key and its version. */
    protected abstract val address: String
    protected abstract val accessKey: String
    protected abstract val version: String

    @Test
    fun hostPortAndHttpsAddressesAreValidOtherSchemesBadPortsAndBlanksAreNot() {
        val connector = connector()
        val addresses = listOf("playlists.example.org", "playlists.example.org:8443", "https://playlists.example.org/service", "http://x", "x:0", "")

        assertEquals(listOf(true, true, true, false, false, false), addresses.map(connector::isValidAddress))
    }

    @Test
    fun aReachableServiceWithTheRightKeyIsConnectedWithItsVersion() {
        val connected = assertIs<ConnectionTestResult.Connected>(connector().test(address, accessKey, null))

        assertEquals(version, connected.version)
    }

    @Test
    fun aWrongKeyIsRefused() {
        val refused = assertIs<ConnectionTestResult.Failed>(connector().test(address, "wrong-$accessKey", null))

        assertEquals(ConnectionFailure.ACCESS_DENIED, refused.kind)
    }
}
