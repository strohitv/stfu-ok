package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.notifications.NotificationsBus
import ink.stroh.stfuok.notifications.NotificationsSession
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.DesktopNotificationContract
import org.freedesktop.dbus.bin.EmbeddedDBusDaemon
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.connections.transports.TransportBuilder
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import org.junit.jupiter.api.AfterEach
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The D-Bus adapter on a real bus (DEC E1, E4): a private embedded daemon with a recording notification server, so
 * no notification ever pops up on the desktop that runs the tests.
 */
class DBusNotificationsIT : DesktopNotificationContract() {

    /** The notification server of the test bus; [announced] is what it says it can do. */
    class RecordingServer(private val announced: List<String>) : NotificationsBus {
        val received = LinkedBlockingQueue<String>()

        override fun sendNotification(
            appName: String, replacesId: UInt32, appIcon: String, summary: String, body: String,
            actions: List<String>, hints: Map<String, Variant<*>>, expireTimeout: Int,
        ): UInt32 {
            received += "$appName|$summary|$body|$expireTimeout"
            return UInt32(received.size.toLong())
        }

        override fun getCapabilities(): List<String> = announced

        override fun getObjectPath() = NotificationsBus.OBJECT_PATH

        override fun isRemote() = false
    }

    private val listenAddress = TransportBuilder.createDynamicSession("UNIX", true)
    private val address = listenAddress.replace(",listen=true", "")
    private val daemon = EmbeddedDBusDaemon(listenAddress).also { it.startInBackgroundAndWait(10_000) }
    private var server: DBusConnection? = null
    private val recording = serve(listOf("body"))
    private val session = NotificationsSession.open(address).getOrThrow()
    private val executor = Executors.newSingleThreadExecutor()

    override val port = DBusDesktopNotifications(session.bus, executor)

    private fun serve(capabilities: List<String>): RecordingServer {
        server?.close()
        val connection = DBusConnectionBuilder.forAddress(address).withShared(false).build()
        connection.requestBusName(NotificationsBus.BUS_NAME)
        return RecordingServer(capabilities).also { connection.exportObject(NotificationsBus.OBJECT_PATH, it); server = connection }
    }

    override fun breakTheSystem() {
        server?.close()
    }

    @AfterEach
    fun close() {
        executor.shutdownNow()
        session.close()
        server?.close()
        daemon.close()
    }

    @Test
    fun aNotificationArrivesAtTheServerAsPlainText() {
        port.show(VideoNotification(NotificationEvent.VIDEO_FOUND, AccountId("UC-1"), "/v/a.mp4", VideoDetails(title = "Tom & Jerry")))

        assertEquals(
            "stfu-ok|Neues Video in der Warteschlange|Das Video 'Tom & Jerry' wurde in die Warteschlange aufgenommen.|10000",
            recording.received.poll(10, TimeUnit.SECONDS),
        )
    }

    /** DEC E1: the app's adapter for a D-Bus choice delivers, and its end closes the session. */
    @Test
    fun theAppAdapterDeliversAndClosesTheSession() {
        val app = SystemDesktopNotifications(DesktopChoice.DBus(session), Executors.newSingleThreadExecutor())

        app.show(VideoNotification(NotificationEvent.UPLOAD_STARTED, AccountId("UC-1"), "/v/a.mp4", VideoDetails(title = "A")))
        app.close()

        assertEquals("stfu-ok|Upload wurde gestartet|Das Video 'A' wird nun hochgeladen.|10000", recording.received.poll(10, TimeUnit.SECONDS))
        assertFailsWith<RuntimeException> { session.bus.getCapabilities() }
    }
}
