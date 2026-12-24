package ink.stroh.stfuok.playlistservice.client

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS6 item 2, P3. */
class PlaylistServiceConnectionTest {
    @Test
    fun toStringShowsAddressAndFingerprintButNeverTheKey() {
        val text = PlaylistServiceConnection("server.example:8443", "the-secret-key", "AB:CD").toString()

        assertTrue("server.example:8443" in text, text)
        assertTrue("AB:CD" in text, text)
        assertFalse("the-secret-key" in text, text)
    }
}
