package ink.stroh.stfuok.playlistservice.client

import kotlin.test.Test
import kotlin.test.assertEquals

/** PS6 item 5, P4: an address the client may not use gives InvalidAddress before any request. */
class InvalidAddressTest {
    @Test
    fun aClientOnAnInvalidAddressAnswersInvalidAddress() {
        val client = HttpPlaylistServiceClient(PlaylistServiceConnection("http://pi.local", "key"), systemTrust = TestTls.Ca().trust())

        assertEquals(ClientResult.Failure(ClientError.InvalidAddress("http://pi.local")), client.version())
    }
}
