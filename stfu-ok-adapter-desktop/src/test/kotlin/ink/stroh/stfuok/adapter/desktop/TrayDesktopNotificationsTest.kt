package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.notifications.Tray
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tray icon notifications of Windows and macOS on a fake tray (DEC E1, E3, E5). */
class TrayDesktopNotificationsTest {

    /** Records what the adapter does with the tray; [refusing] makes adding the icon fail. */
    class FakeTray : Tray {
        val calls = mutableListOf<String>()
        var refusing: RuntimeException? = null

        override fun addIcon(tooltip: String) {
            refusing?.let { throw it }
            calls += "add $tooltip"
        }

        override fun display(title: String, text: String) {
            calls += "display $title | $text"
        }
    }

    private val tray = FakeTray()
    private val dispatched = ArrayDeque<Runnable>()
    private val log = RecordingLogger()
    private val port = TrayDesktopNotifications(tray, { dispatched += it }, log)

    private fun runDispatched() {
        while (dispatched.isNotEmpty()) dispatched.removeFirst().run()
    }

    private fun notification(event: NotificationEvent) =
        VideoNotification(event, AccountId("UC-1"), "/videos/folge1.mp4", VideoDetails(title = "Folge 1"))

    /** DEC E3: the icon comes with the first notification and stays; DEC E5: the work runs on the event thread. */
    @Test
    fun theIconIsAddedOnceAndEveryNotificationIsShown() {
        val results = listOf(port.show(notification(NotificationEvent.UPLOAD_STARTED)), port.show(notification(NotificationEvent.UPLOAD_FINISHED)))
        val callsBeforeDispatch = tray.calls.size

        runDispatched()

        assertEquals(listOf(NotificationResult.Done, NotificationResult.Done), results)
        assertEquals(0, callsBeforeDispatch)
        assertEquals(
            listOf(
                "add stfu-ok",
                "display Upload wurde gestartet | Das Video 'Folge 1' wird nun hochgeladen.",
                "display Upload abgeschlossen! | Das Video 'Folge 1' wurde erfolgreich hochgeladen.",
            ),
            tray.calls,
        )
    }

    /** DEC E5: a refused icon is logged with event and file; the next notification tries again. */
    @Test
    fun aRefusedIconIsLoggedAndTriedAgain() {
        tray.refusing = IllegalStateException("the system tray is gone")
        port.show(notification(NotificationEvent.VIDEO_FOUND))
        runDispatched()
        tray.refusing = null

        port.show(notification(NotificationEvent.UPLOAD_STARTED))
        runDispatched()

        assertEquals(
            listOf("WARNING Desktop notification VIDEO_FOUND for /videos/folge1.mp4 failed: IllegalStateException: the system tray is gone"),
            log.entries,
        )
        assertEquals(listOf("add stfu-ok", "display Upload wurde gestartet | Das Video 'Folge 1' wird nun hochgeladen."), tray.calls)
    }
}
