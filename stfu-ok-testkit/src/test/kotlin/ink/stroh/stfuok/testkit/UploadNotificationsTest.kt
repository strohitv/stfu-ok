package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 7, analysis/07 1.2, SC15: the upload routine tells about started, finished and failed uploads. */
class UploadNotificationsTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val desktop = FakeDesktopNotificationPort()
    private val routine = UploadRoutine(
        queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
        NotificationService(desktop, FakeMailNotificationPort(), RecordingLogger()),
    )
    private val everything = NotificationSettings(desktop = NotificationEvent.entries.toSet())

    /** analysis/07 1.2: "started" when the routine starts the job. */
    @Test
    fun startingAJobNotifiesThatItsUploadStarted() {
        queued("/videos/a.mp4")

        routine.start()

        assertEquals(listOf("UPLOAD_STARTED /videos/a.mp4"), shown())
    }

    /** SC15: once per job; the old mail went out again on every restart of the job. */
    @Test
    fun aResumedJobDoesNotNotifyAgainThatItStarted() {
        queued("/videos/a.mp4")
        routine.start()

        routine.stop()
        routine.start()

        assertEquals(listOf("UPLOAD_STARTED /videos/a.mp4"), shown())
    }

    /** analysis/07 1.2, DEC Q45: "finished" once the job is done, after the move, with its final path. */
    @Test
    fun aFinishedJobNotifiesWithItsFinalPath() {
        val entry = queued("/videos/a.mp4")
        queue.update(entry.copy(moveTarget = "/done"))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        while (uploads.running != null) uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("UPLOAD_STARTED /videos/a.mp4", "UPLOAD_FINISHED /done/a.mp4"), shown())
    }

    /** The completed event may end the run and close the program (C13), so "finished" has gone out before it. */
    @Test
    fun theFinishedNotificationGoesOutBeforeTheCompletedEvent() {
        queued("/videos/a.mp4")
        val shownAtCompletion = mutableListOf<List<String>>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { if (it.type == EventType.QUEUE_ENTRY_COMPLETED) shownAtCompletion += shown() }
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        while (uploads.running != null) uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf(listOf("UPLOAD_STARTED /videos/a.mp4", "UPLOAD_FINISHED /videos/a.mp4")), shownAtCompletion)
    }

    /** analysis/07 1.2, SC15: "failed" with the reason when the job becomes ERROR, before that change may end the run. */
    @Test
    fun aFailedJobNotifiesWithItsErrorBeforeTheRunMayEnd() {
        queued("/videos/a.mp4")
        val shownAtError = mutableListOf<List<String>>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { if (it.data["state"] == "ERROR") shownAtError += desktop.shown.map { "${it.event} ${it.error}" } }
        routine.start()

        uploads.finish(StepOutcome.AuthorizationFailed("revoked"))

        assertEquals(listOf(listOf("UPLOAD_STARTED null", "UPLOAD_FAILED AUTHORIZATION_FAILED")), shownAtError)
    }

    /** ADD 7: a notification that fails never affects the upload. */
    @Test
    fun aFailingMailDoesNotAffectTheUpload() {
        val mail = FakeMailNotificationPort().apply { throwing = IllegalStateException("gmail down") }
        val log = RecordingLogger()
        val routine = UploadRoutine(
            queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
            NotificationService(desktop, mail, log),
        )
        val entry = queued("/videos/a.mp4")
        queue.update(entry.copy(notifications = NotificationSettings(mail = NotificationEvent.entries.toSet(), mailReceiver = "me@example.org")))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        while (uploads.running != null) uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("/videos/a.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
        assertEquals(2, log.entries.size)
    }

    private fun shown() = desktop.shown.map { "${it.event} ${it.videoFile}" }

    private fun queued(path: String): QueueEntry {
        fs.directory(path.substringBeforeLast('/'))
        fs.file(path)
        return queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), path, notifications = everything))
    }
}
