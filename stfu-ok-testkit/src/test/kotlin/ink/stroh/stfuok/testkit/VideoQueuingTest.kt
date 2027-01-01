package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.EventType
import kotlin.test.Test
import kotlin.test.assertEquals

class VideoQueuingTest {

    private val queue = InMemoryQueueRepository()
    private val events = EventBus(MutableClock())
    private val scripts = FakeScriptPort()
    private val template = Template(TemplateId(1), TestAccounts.A.id, name = "LP", title = "Folge <<<episode>>>", cleanupScript = "clean")
    private val templates = InMemoryTemplateRepository(template)
    private val watchPaths = InMemoryWatchPathRepository()
    private val desktop = FakeDesktopNotificationPort()
    private val videos = testVideoQueuing(
        queue, events, templates, scripts, watchPaths = watchPaths,
        notifications = NotificationService(desktop, FakeMailNotificationPort(), RecordingLogger()),
    )

    /** DEC Q33c: a queued video carries the details its template gives it. */
    @Test
    fun aQueuedVideoCarriesTheDetailsOfItsTemplate() {
        val added = videos.add(template, "/videos/a.mp4")

        assertEquals("Folge episode!", queue.find(added.id)!!.details.title)
    }

    /** DEC Q39e: the session of the evaluation is kept for the video until it leaves the queue. */
    @Test
    fun theSessionOfTheEvaluationIsKeptUntilTheVideoLeavesTheQueue() {
        val added = videos.add(template, "/videos/a.mp4")
        val keptOpen = !scripts.sessions.single().closed

        events.publish(EventType.QUEUE_ENTRY_REMOVED, "queueEntry:${added.id.value}", added.accountId)

        assertEquals(listOf(true, true), listOf(keptOpen, scripts.sessions.single().closed))
    }

    /** DEC Q43, analysis/05 2.5: the nearest directory's "move after upload" target is stored when queued. */
    @Test
    fun aQueuedVideoKeepsTheMoveTargetOfItsNearestDirectory() {
        watchPaths.add(directory("/videos", moveTarget = null))
        watchPaths.add(directory("/videos/lp", moveTarget = "/done/lp"))

        val added = videos.add(template, "/videos/lp/a.mp4")

        assertEquals("/done/lp", queue.find(added.id)!!.moveTarget)
    }

    /** DEC Q49, analysis/07 1.1: the template's notification settings are copied; later changes do not reach it. */
    @Test
    fun aQueuedVideoKeepsACopyOfTheNotificationSettingsOfItsTemplate() {
        val settings = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND), mail = setOf(NotificationEvent.UPLOAD_FAILED), mailReceiver = "me@example.org")

        val added = videos.add(template.copy(notifications = settings), "/videos/a.mp4")

        assertEquals(settings, queue.find(added.id)!!.notifications)
    }

    /** DEC Q49: a video moved back with its template (no template applied, Q44) gets the template's current settings. */
    @Test
    fun aVideoQueuedWithoutApplyingItsTemplateGetsTheCurrentNotificationSettingsOfIt() {
        val settings = NotificationSettings(mail = setOf(NotificationEvent.UPLOAD_FINISHED), mailReceiver = "me@example.org")
        val videos = testVideoQueuing(queue, events, InMemoryTemplateRepository(template.copy(notifications = settings)))

        val added = videos.addWithoutTemplate(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4"))

        assertEquals(settings, queue.find(added.id)!!.notifications)
    }

    /** SC15, analysis/07 1.2: "found" for every queued video (AutoUploader or by hand), by its copied settings. */
    @Test
    fun queuingAVideoNotifiesThatItWasFound() {
        val found = template.copy(notifications = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND)))

        videos.add(found, "/videos/a.mp4")

        assertEquals(listOf("VIDEO_FOUND /videos/a.mp4 Folge episode!"), desktop.shown.map { "${it.event} ${it.videoFile} ${it.details.title}" })
    }

    /** SC15, analysis/07 1.2: a video moved back from the archive is queued by hand too, so it is "found". */
    @Test
    fun queuingAVideoWithoutApplyingItsTemplateNotifiesThatItWasFound() {
        val settings = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND))
        val desktop = FakeDesktopNotificationPort()
        val videos = testVideoQueuing(
            queue, events, InMemoryTemplateRepository(template.copy(notifications = settings)),
            notifications = NotificationService(desktop, FakeMailNotificationPort(), RecordingLogger()),
        )

        videos.addWithoutTemplate(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4"))

        assertEquals(listOf("VIDEO_FOUND /videos/a.mp4"), desktop.shown.map { "${it.event} ${it.videoFile}" })
    }

    private fun directory(path: String, moveTarget: String?) = WatchPath.newWithDefaults(TestAccounts.A.id, path, template.id)
        .copy(moveAfterUpload = moveTarget != null, moveTarget = moveTarget)
}
