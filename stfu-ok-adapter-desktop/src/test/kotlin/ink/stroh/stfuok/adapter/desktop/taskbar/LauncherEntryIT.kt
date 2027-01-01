package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
import ink.stroh.stfuok.testkit.TaskbarProgressContract
import org.freedesktop.dbus.bin.EmbeddedDBusDaemon
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.connections.transports.TransportBuilder
import org.freedesktop.dbus.interfaces.DBusSigHandler
import org.junit.jupiter.api.AfterEach
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Unity LauncherEntry signal on a real bus (DEC G4): a private embedded daemon and a listener like KDE Plasma's
 * task manager (any sender, interface com.canonical.Unity.LauncherEntry, member Update), so nothing reaches the
 * desktop that runs the tests.
 */
class LauncherEntryIT : TaskbarProgressContract() {
    private val listenAddress = TransportBuilder.createDynamicSession("UNIX", true)
    private val address = listenAddress.replace(",listen=true", "")
    private val daemon = EmbeddedDBusDaemon(listenAddress).also { it.startInBackgroundAndWait(10_000) }
    private val listener = DBusConnectionBuilder.forAddress(address).withShared(false).build()
    private val received = LinkedBlockingQueue<String>()
    private val session = LauncherSession.open(address).getOrThrow()
    private val executor = Executors.newSingleThreadExecutor()

    override val port = UnityTaskbarProgress(session.signals, "stfu-ok.desktop", executor)

    init {
        listener.addSigHandler(LauncherEntry.Update::class.java, DBusSigHandler { signal ->
            val properties = signal.properties.entries.sortedBy { it.key }.joinToString { "${it.key}=${it.value.value}" }
            received += "${signal.path} ${signal.appUri} $properties"
        })
    }

    override fun breakTheFeature() = session.close()

    override fun settle() {
        executor.submit {}.get(10, TimeUnit.SECONDS)
    }

    @AfterEach
    fun close() {
        executor.shutdownNow()
        session.close()
        listener.close()
        daemon.close()
    }

    @Test
    fun theUpdateSignalArrivesWithTheApplicationUriAndTheProgress() {
        port.setState(TaskbarState.ERROR)
        port.setProgress(0.25)

        val signals = listOf(received.poll(10, TimeUnit.SECONDS), received.poll(10, TimeUnit.SECONDS))

        assertEquals(
            listOf(
                "/ink/stroh/stfuok/launcher application://stfu-ok.desktop progress=0.0, progress-visible=true, urgent=true",
                "/ink/stroh/stfuok/launcher application://stfu-ok.desktop progress=0.25, progress-visible=true, urgent=true",
            ),
            signals,
        )
    }
}
