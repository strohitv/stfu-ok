package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import org.freedesktop.dbus.bin.EmbeddedDBusDaemon
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.connections.transports.TransportBuilder
import org.junit.jupiter.api.AfterEach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Linux shutdown through logind (DEC H5) on a private embedded bus with a fake login manager, so nothing shuts down:
 * only "yes" from CanPowerOff leads to PowerOff, never interactive.
 */
class LogindShutdownIT {
    private val listenAddress = TransportBuilder.createDynamicSession("UNIX", true)
    private val address = listenAddress.replace(",listen=true", "")
    private val daemon = EmbeddedDBusDaemon(listenAddress).also { it.startInBackgroundAndWait(10_000) }
    private var server: DBusConnection? = null

    class FakeLoginManager(private val answer: String) : LoginManager {
        val powerOffs = mutableListOf<Boolean>()

        override fun canPowerOff() = answer

        override fun powerOff(interactive: Boolean) {
            powerOffs += interactive
        }

        override fun getObjectPath() = LoginManager.OBJECT_PATH
    }

    private fun serve(answer: String) = FakeLoginManager(answer).also { manager ->
        val connection = DBusConnectionBuilder.forAddress(address).withShared(false).build()
        connection.requestBusName(LoginManager.BUS_NAME)
        connection.exportObject(LoginManager.OBJECT_PATH, manager)
        server = connection
    }

    @AfterEach
    fun close() {
        server?.close()
        daemon.close()
    }

    @Test
    fun yesPowersOffWithoutAPrompt() {
        val manager = serve("yes")

        val result = LogindShutdown(address).shutDown()

        assertEquals(EndActionResult.Done, result)
        assertEquals(listOf(false), manager.powerOffs)
    }

    @Test
    fun everyOtherAnswerFailsWithoutPoweringOff() {
        listOf("challenge", "no", "na").forEach { answer ->
            val manager = serve(answer)

            val result = LogindShutdown(address).shutDown()

            assertEquals(EndActionResult.Failed("logind does not allow powering off: $answer"), result)
            assertEquals(emptyList(), manager.powerOffs)
            server?.close()
        }
    }

    @Test
    fun withoutLogindItFails() {
        val result = LogindShutdown(address).shutDown()

        assertTrue(result is EndActionResult.Failed, "$result")
    }

    @Test
    fun theProbeGivesTheAnswerOfCanPowerOff() {
        serve("challenge")

        assertEquals("challenge", LogindShutdown.probe(address).getOrThrow())
    }
}
