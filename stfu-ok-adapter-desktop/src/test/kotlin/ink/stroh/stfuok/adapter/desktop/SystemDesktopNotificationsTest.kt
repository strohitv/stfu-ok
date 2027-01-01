package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.notifications.Tray
import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.ManualExecutorService
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The adapter the app holds: the one chosen at startup (DEC E1), closed with the app. */
class SystemDesktopNotificationsTest {

    private val tray = TrayDesktopNotificationsTest.FakeTray()
    private val executor = ManualExecutorService()

    private fun notification() =
        VideoNotification(NotificationEvent.UPLOAD_FINISHED, AccountId("UC-1"), "/videos/folge1.mp4", VideoDetails(title = "Folge 1"))

    @Test
    fun theTrayChoiceShowsFromTheTrayIcon() {
        val port = SystemDesktopNotifications(DesktopChoice.Tray, executor, { tray }, { it.run() })

        port.show(notification())

        assertEquals(listOf("add stfu-ok", "display Upload abgeschlossen! | Das Video 'Folge 1' wurde erfolgreich hochgeladen."), tray.calls)
    }

    @Test
    fun withoutAChoiceNothingIsShown() {
        val port = SystemDesktopNotifications(DesktopChoice.None("headless JVM"), executor, { tray }, { it.run() })

        assertEquals(NotificationResult.Done, port.show(notification()))
        assertEquals(emptyList(), tray.calls)
    }

    /** At the end, notifications still on their way get up to 5 s (an upload that ends the app is still announced). */
    @Test
    fun theEndWaitsBrieflyForPendingNotifications() {
        val port = SystemDesktopNotifications(DesktopChoice.None("headless JVM"), executor, { tray }, { it.run() })

        port.close()

        assertTrue(executor.isShutdown)
        assertEquals(listOf(5L to TimeUnit.SECONDS), executor.waits)
    }
}
