package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS6 item 21: the switches of the fake for the tests of the window, stfu-ok and the control program. */
class FakePlaylistServiceClientTest {
    private val fake = FakePlaylistServiceClient()
    private val unreachable = ClientError.Unreachable("switched off")

    @Test
    fun failNextFailsOneCallAndFailAllEveryCallUntilHealed() {
        fake.failNext(unreachable)
        assertEquals(ClientResult.Failure(unreachable), fake.channels())
        assertIs<ClientResult.Success<*>>(fake.channels())

        fake.failAll(ClientError.UnknownCertificate("AB:CD", "CN=x"))
        assertEquals(ClientResult.Failure(ClientError.UnknownCertificate("AB:CD", "CN=x")), fake.version())
        assertEquals(ClientResult.Failure(ClientError.UnknownCertificate("AB:CD", "CN=x")), fake.testConnection())
        fake.heal()
        assertIs<ClientResult.Success<*>>(fake.testConnection())
    }
}
