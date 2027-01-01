package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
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
import kotlin.test.assertTrue

/** The app's taskbar progress on the Linux path (DEC G4, G5): the configured desktop file, and close ends it all. */
class SystemTaskbarProgressIT {
    private val listenAddress = TransportBuilder.createDynamicSession("UNIX", true)
    private val address = listenAddress.replace(",listen=true", "")
    private val daemon = EmbeddedDBusDaemon(listenAddress).also { it.startInBackgroundAndWait(10_000) }
    private val listener = DBusConnectionBuilder.forAddress(address).withShared(false).build()
    private val received = LinkedBlockingQueue<String>()
    private val executor = Executors.newSingleThreadExecutor()
    private val taskbar = SystemTaskbarProgress(TaskbarChoice.Launcher(LauncherSession.open(address).getOrThrow()), "my-stfu.desktop", executor)

    init {
        listener.addSigHandler(LauncherEntry.Update::class.java, DBusSigHandler { received += it.appUri })
    }

    @AfterEach
    fun close() {
        taskbar.close()
        listener.close()
        daemon.close()
    }

    @Test
    fun theLauncherSignalNamesTheConfiguredDesktopFile() {
        taskbar.setState(TaskbarState.NORMAL)

        assertEquals("application://my-stfu.desktop", received.poll(10, TimeUnit.SECONDS))
    }

    @Test
    fun closeEndsTheExecutorAndLaterCallsDoNotThrow() {
        taskbar.close()

        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "the executor still runs")
        taskbar.setProgress(0.5)
    }
}
