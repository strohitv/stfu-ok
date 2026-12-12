package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** What every DesktopNotificationPort does (ADD 7, DEC E1, E5): it takes every event at once and never throws. */
abstract class DesktopNotificationContract {
    protected abstract val port: DesktopNotificationPort

    /** Makes the operating system part fail from now on; adapters without one do nothing. */
    protected open fun breakTheSystem() {}

    private fun notification(event: NotificationEvent) =
        VideoNotification(event, AccountId("UC-contract"), "/videos/folge1.mp4", VideoDetails(title = "Folge 1"))

    @Test
    fun everyEventIsTakenAtOnce() {
        val results = NotificationEvent.entries.map { port.show(notification(it)) }

        assertEquals(List(NotificationEvent.entries.size) { NotificationResult.Done }, results)
    }

    /** ADD 7: a failure to notify never reaches the upload as an exception. */
    @Test
    fun aFailingSystemNeverThrows() {
        breakTheSystem()

        NotificationEvent.entries.forEach { port.show(notification(it)) }
    }
}
