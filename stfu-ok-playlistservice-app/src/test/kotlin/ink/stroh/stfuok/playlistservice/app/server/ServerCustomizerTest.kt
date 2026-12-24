package ink.stroh.stfuok.playlistservice.app.server

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory
import ink.stroh.stfuok.playlistservice.app.tls.SelfSignedCertificate
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.api.io.TempDir
import java.net.InetAddress
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** PS5 test 4 (P4, DEC Q308): only this computer by default, all interfaces when reachable from other computers. */
class ServerCustomizerTest {
    @TempDir
    lateinit var folder: Path

    private val tls by lazy { SelfSignedCertificate.ensure(folder, MutableClock(), "server-1") }

    private fun customized(vararg values: Pair<String, String>): TomcatServletWebServerFactory {
        val settings = ServiceSettings.from(mapOf(*values)::get)
        return TomcatServletWebServerFactory().also { ServerCustomizer(settings, tls).customize(it) }
    }

    /** PS5 tests 13-15 (P6): HTTPS only, with the loaded certificate. */
    @Test
    fun `the server speaks only https with the loaded certificate`() {
        val factory = customized()

        assertEquals(true, factory.ssl?.isEnabled)
        val keyStore = factory.sslBundles!!.getBundle(factory.ssl!!.bundle!!).stores.keyStore!!
        assertEquals(tls.certificate, keyStore.getCertificate(keyStore.aliases().nextElement()))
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
