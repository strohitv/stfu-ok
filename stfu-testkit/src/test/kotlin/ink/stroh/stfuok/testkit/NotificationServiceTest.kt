package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 7, analysis/07 1.2, SC15, DEC Q49: which notifications go out. */
class NotificationServiceTest {

    private val desktop = FakeDesktopNotificationPort()
    private val mail = FakeMailNotificationPort()
    private val log = RecordingLogger()
    private val service = NotificationService(desktop, mail, log)

    /** analysis/07 1.3: the desktop shows the events the video's settings choose. */
    @Test
    fun theDesktopShowsTheChosenEventsOnly() {
        val entry = entry(NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND)))

        service.notify(NotificationEvent.VIDEO_FOUND, entry)
        service.notify(NotificationEvent.UPLOAD_STARTED, entry)

        assertEquals(listOf(VideoNotification(NotificationEvent.VIDEO_FOUND, TestAccounts.A.id, "/videos/a.mp4", entry.details)), desktop.shown)
    }

    private fun entry(settings: NotificationSettings) =
        QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/a.mp4", details = VideoDetails(title = "Folge 1"), notifications = settings)
}
