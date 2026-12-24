package ink.stroh.stfuok.playlistservice.client

import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS6 P7: the client names itself and asks the system's proxy selection like the Updater (DEC Q126). */
class NetworkTest {
    private val identity = TestTls.selfSigned("localhost")

    @Test
    fun theClientNamesItselfAndAsksTheProxySelector() {
        val asked = CopyOnWriteArrayList<URI>()
        val direct = object : ProxySelector() {
            override fun select(uri: URI): List<Proxy> = listOf(Proxy.NO_PROXY).also { asked += uri }

            override fun connectFailed(uri: URI, address: SocketAddress, failure: IOException) {}
        }
        HttpsStub(identity).use { stub ->
            val client = HttpPlaylistServiceClient(
                PlaylistServiceConnection("localhost:${stub.port}", "key", identity.fingerprint),
                systemTrust = TestTls.Ca().trust(),
                proxy = direct,
            )

            client.version()

            assertEquals("stfu-ok-playlistservice-client", stub.requests.single().userAgent)
            assertTrue(asked.any { it.host == "localhost" && it.port == stub.port }, "$asked")
        }
    }
}
