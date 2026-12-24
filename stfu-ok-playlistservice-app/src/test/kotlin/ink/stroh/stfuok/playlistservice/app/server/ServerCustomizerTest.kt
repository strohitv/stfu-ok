package ink.stroh.stfuok.playlistservice.app.server

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** PS5 test 4 (P4, DEC Q308): only this computer by default, all interfaces when reachable from other computers. */
class ServerCustomizerTest {
    private fun customized(vararg values: Pair<String, String>): TomcatServletWebServerFactory {
        val settings = ServiceSettings.from(mapOf(*values)::get)
        return TomcatServletWebServerFactory().also { ServerCustomizer(settings).customize(it) }
    }

    @Test
    fun `by default the service listens on 127_0_0_1 and the default port`() {
        val factory = customized()

        assertEquals(InetAddress.getByName("127.0.0.1"), factory.address)
        assertEquals(45892, factory.port)
    }

    @Test
    fun `reachable from other computers listens on all interfaces`() {
        val factory = customized(ServiceSettings.REACHABLE to "true", ServiceSettings.PORT to "4000")

        assertNull(factory.address)
        assertEquals(4000, factory.port)
    }
}
