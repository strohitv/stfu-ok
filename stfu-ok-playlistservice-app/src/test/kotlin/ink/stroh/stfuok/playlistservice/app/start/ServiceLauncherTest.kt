package ink.stroh.stfuok.playlistservice.app.start

import org.springframework.boot.web.server.PortInUseException
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS5 tests 7 and 8 (P8): a refused start ends with exit code 1 and one English line. */
class ServiceLauncherTest {
    private val err = ByteArrayOutputStream()

    @Test
    fun `a refused start ends with exit code 1 and its message`() {
        val code = ServiceLauncher.launch(PrintStream(err, true)) { throw IllegalStateException("context failed", ServiceStartException("Another STFU-OK Playlistservice already runs with the instance folder /x")) }

        assertEquals(1, code)
        assertEquals("Another STFU-OK Playlistservice already runs with the instance folder /x", err.toString().trim())
    }

    @Test
    fun `a taken port ends with exit code 1 naming the port and the key`() {
        val code = ServiceLauncher.launch(PrintStream(err, true)) { throw IllegalStateException("web server", PortInUseException(4000)) }

        assertEquals(1, code)
        assertTrue("4000" in err.toString() && "stfuok.playlistservice.server.port" in err.toString(), err.toString())
    }

    @Test
    fun `a started service gives exit code 0 and prints nothing`() {
        assertEquals(0, ServiceLauncher.launch(PrintStream(err, true)) {})
        assertEquals("", err.toString())
    }

    @Test
    fun `any other failure ends with exit code 1 and a short reason`() {
        val code = ServiceLauncher.launch(PrintStream(err, true)) { throw IllegalStateException("broken") }

        assertEquals(1, code)
        assertTrue("could not start" in err.toString() && "broken" in err.toString(), err.toString())
    }

}
