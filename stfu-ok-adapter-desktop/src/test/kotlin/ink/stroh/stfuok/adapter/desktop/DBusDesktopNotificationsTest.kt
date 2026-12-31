package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.notifications.NotificationsBus
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.ManualExecutorService
import ink.stroh.stfuok.testkit.RecordingLogger
import org.freedesktop.dbus.errors.ServiceUnknown
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import kotlin.test.Test
import kotlin.test.assertEquals

/** org.freedesktop.Notifications on a fake bus (DEC E1, E4, E5). */
class DBusDesktopNotificationsTest {

    /** Records every Notify call as text; [announced] is what the server announces. */
    class FakeNotificationsBus(var announced: List<String> = listOf("body")) : NotificationsBus {
        val calls = mutableListOf<String>()

        /** When set, every call fails like a vanished notification server. */
        var failing: RuntimeException? = null

        override fun sendNotification(
            appName: String, replacesId: UInt32, appIcon: String, summary: String, body: String,
            actions: List<String>, hints: Map<String, Variant<*>>, expireTimeout: Int,
        ): UInt32 {
            failing?.let { throw it }
            calls += "$appName|$replacesId|$appIcon|$summary|$body|$actions|${hints.mapValues { it.value.value }}|$expireTimeout"
            return UInt32(calls.size.toLong())
        }

        override fun getCapabilities(): List<String> = failing?.let { throw it } ?: announced

        override fun getObjectPath() = "/org/freedesktop/Notifications"

        override fun isRemote() = false
    }

    private val bus = FakeNotificationsBus()
    private val executor = ManualExecutorService()
    private val log = RecordingLogger()
    private val port = DBusDesktopNotifications(bus, executor, log)

    private fun notification(event: NotificationEvent, title: String = "Folge 1") =
        VideoNotification(event, AccountId("UC-1"), "/videos/folge1.mp4", VideoDetails(title = title))

    /** DEC E4: app name "stfu-ok", no replacement, no icon, no actions, urgency normal, 10 s; DEC E5: in the background. */
    @Test
    fun theNotificationGoesToTheBusInTheBackground() {
        val result = port.show(notification(NotificationEvent.UPLOAD_FINISHED))
        val callsBeforeRun = bus.calls.size

        executor.runAll()

        assertEquals(listOf(NotificationResult.Done, 0), listOf(result, callsBeforeRun))
        assertEquals(
            listOf("stfu-ok|0||Upload abgeschlossen!|Das Video 'Folge 1' wurde erfolgreich hochgeladen.|[]|{urgency=1}|10000"),
            bus.calls,
        )
    }

    /** DEC E4: a server that reads markup gets the text escaped; one that does not gets it as it is. */
    @Test
    fun theBodyIsEscapedOnlyForAServerThatReadsMarkup() {
        val title = "Tom & Jerry <3"
        port.show(notification(NotificationEvent.UPLOAD_STARTED, title))
        executor.runAll()
        bus.announced = listOf("body", "body-markup")
        val markupPort = DBusDesktopNotifications(bus, executor, log)
        markupPort.show(notification(NotificationEvent.UPLOAD_STARTED, title))
        executor.runAll()

        assertEquals(
            listOf("Das Video 'Tom & Jerry <3' wird nun hochgeladen.", "Das Video 'Tom &amp; Jerry &lt;3' wird nun hochgeladen."),
            bus.calls.map { it.split("|")[4] },
        )
    }

    /** DEC E5: a failing bus is logged with event and video file and never reaches the core. */
    @Test
    fun aFailingBusIsLogged() {
        bus.failing = ServiceUnknown("The name org.freedesktop.Notifications was not provided by any .service files")

        port.show(notification(NotificationEvent.UPLOAD_FAILED))
        executor.runAll()

        assertEquals(
            listOf(
                "WARNING Desktop notification UPLOAD_FAILED for /videos/folge1.mp4 failed: " +
                    "ServiceUnknown: The name org.freedesktop.Notifications was not provided by any .service files",
            ),
            log.entries,
        )
    }

    /** A notification asked for after the end is not shown; the core logs the failure (NotificationService). */
    @Test
    fun aNotificationAfterTheEndFails() {
        executor.shutdown()

        assertEquals(NotificationResult.Failed("the app is closing"), port.show(notification(NotificationEvent.UPLOAD_FINISHED)))
    }
}
