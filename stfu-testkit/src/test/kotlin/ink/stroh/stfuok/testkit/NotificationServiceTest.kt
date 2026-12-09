package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.domain.JobError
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

    /** analysis/07 1.4: a mail for each chosen event goes to the receiver; without a receiver nothing is sent. */
    @Test
    fun aMailGoesToTheReceiverForTheChosenEventsOnly() {
        val withReceiver = entry(NotificationSettings(desktop = emptySet(), mail = setOf(NotificationEvent.UPLOAD_FINISHED), mailReceiver = "me@example.org"))
        val withoutReceiver = entry(NotificationSettings(desktop = emptySet(), mail = setOf(NotificationEvent.UPLOAD_FINISHED), mailReceiver = " "))

        service.notify(NotificationEvent.UPLOAD_FINISHED, withReceiver)
        service.notify(NotificationEvent.UPLOAD_FAILED, withReceiver)
        service.notify(NotificationEvent.UPLOAD_FINISHED, withoutReceiver)

        assertEquals(listOf("me@example.org UPLOAD_FINISHED"), mail.sent.map { (to, it) -> "$to ${it.event}" })
        assertEquals(emptyList(), desktop.shown)
    }

    /** ADD 7: a failure to notify is logged (without the receiver) and never reaches the caller. */
    @Test
    fun failuresToNotifyAreLoggedAndSwallowed() {
        desktop.failing = "no tray"
        mail.throwing = IllegalStateException("gmail down")
        val entry = entry(NotificationSettings(desktop = setOf(NotificationEvent.UPLOAD_FAILED), mail = setOf(NotificationEvent.UPLOAD_FAILED), mailReceiver = "me@example.org"))

        service.notify(NotificationEvent.UPLOAD_FAILED, entry)

        assertEquals(
            listOf(
                "WARNING Desktop notification UPLOAD_FAILED for /videos/a.mp4 failed: no tray",
                "WARNING Mail notification UPLOAD_FAILED for /videos/a.mp4 failed: gmail down",
            ),
            log.entries,
        )
    }

    /** SC15: only "failed" carries a reason; a job retried after an earlier error does not pass it on. */
    @Test
    fun onlyAFailureCarriesTheErrorOfTheJob() {
        val retried = entry(NotificationSettings(desktop = setOf(NotificationEvent.UPLOAD_STARTED))).copy(error = JobError.UPLOAD_FAILED)

        service.notify(NotificationEvent.UPLOAD_STARTED, retried)

        assertEquals(listOf(null), desktop.shown.map { it.error })
    }

    private fun entry(settings: NotificationSettings) =
        QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/a.mp4", details = VideoDetails(title = "Folge 1"), notifications = settings)
}
