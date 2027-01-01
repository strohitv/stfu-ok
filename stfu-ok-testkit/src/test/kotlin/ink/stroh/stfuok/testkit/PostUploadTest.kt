package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.MoveAfterUpload
import ink.stroh.stfuok.core.application.PostUploadActions
import ink.stroh.stfuok.core.application.ScriptSessions
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.application.VideoQueuing
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveBackToQueue
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 3, analysis/05 2.5, DEC Q43-Q46: what runs after a successful upload, before the archive. */
class PostUploadTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val uploads = FakeUploadPort()
    private val log = RecordingLogger()
    private val scripts = FakeScriptPort()
    private val template = Template(TemplateId(1), TestAccounts.A.id, name = "LP", cleanupScript = "clean")
    private val templates = InMemoryTemplateRepository(template)
    private val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
    private val sessions = ScriptSessions(evaluator, templates, events)
    private val videos = VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, PathRules.LINUX), InMemoryWatchPathRepository(), templates, testNotifications())
    private val routine = UploadRoutine(
        queue, uploads, fs, ManualScheduler(clock), clock, FixedRandom(17), events,
        ArchiveService(queue, archive, events, clock, FakeTransactions(), videos), PostUploadActions(sessions, MoveAfterUpload(fs, PathRules.LINUX, log)), testNotifications(),
    )

    /** analysis/05 2.5 step 4, DEC Q45: the video is moved and the archive holds its new path. */
    @Test
    fun aSuccessfulVideoIsMovedAndArchivedWithItsNewPath() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        queue.add(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4", moveTarget = "/done"))

        upload()

        assertEquals(listOf("/done/a.mp4"), archived())
        assertEquals(true, fs.stat("/done/a.mp4") != null)
    }

    /** ADD 3, DEC Q46: a failing move is logged; the job stays successful and is archived with its old path. */
    @Test
    fun aFailingMoveDoesNotFailTheJob() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.failingMoves = "disk full"
        queue.add(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4", moveTarget = "/done"))

        upload()

        assertEquals(listOf("/videos/a.mp4"), archived())
        assertEquals(listOf("WARNING Move after upload of /videos/a.mp4 to /done failed: disk full"), log.entries)
    }

    /** ADD 3, DEC Q39e, Q45: the cleanup script runs once, on the session kept since the video was queued. */
    @Test
    fun theCleanupScriptRunsOnTheSessionOfTheQueuedVideo() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        videos.add(template, "/videos/a.mp4")

        upload()

        assertEquals(listOf(listOf("clean")), scripts.sessions.map { it.ran })
        assertEquals(true, scripts.sessions.single().closed)
    }

    /** analysis/05 2.5: the cleanup script runs first and still finds the video where it was; then it is moved. */
    @Test
    fun theCleanupScriptRunsBeforeTheMove() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        val seen = mutableListOf<Boolean>()
        scripts.onRun = { if (it == "clean") seen += fs.stat("/videos/a.mp4") != null }
        val watched = InMemoryWatchPathRepository()
        watched.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", template.id).copy(moveAfterUpload = true, moveTarget = "/done"))
        VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, PathRules.LINUX), watched, templates, testNotifications()).add(template, "/videos/a.mp4")

        upload()

        assertEquals(listOf(true), seen)
        assertEquals(listOf("/done/a.mp4"), archived())
    }

    /** DEC Q44, analysis/05 3.4: an entry moved back from the archive with its template runs no script at all. */
    @Test
    fun anEntryMovedBackWithItsTemplateRunsNoCleanupScript() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        videos.addWithoutTemplate(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4"))

        upload()

        assertEquals(emptyList(), scripts.sessions)
        assertEquals(listOf("/videos/a.mp4"), archived())
    }

    /** DEC Q44, Q40: a manual archive entry moved back gets its template by path and is treated like a new one. */
    @Test
    fun aManualArchiveEntryMovedBackRunsTheCleanupScriptAndTheMove() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        val watched = InMemoryWatchPathRepository()
        watched.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", template.id).copy(moveAfterUpload = true, moveTarget = "/done"))
        val byPath = VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, PathRules.LINUX), watched, templates, testNotifications())
        val manual = archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/a.mp4", null, clock.instant()))
        ArchiveService(queue, archive, events, clock, FakeTransactions(), byPath).moveBack(CallerContext.LOCAL_DESKTOP, MoveBackToQueue(manual.id)).orFail()

        upload()

        assertEquals(listOf(listOf("clean")), scripts.sessions.map { it.ran })
        assertEquals(listOf("/done/a.mp4"), archived())
    }

    /** DEC Q45: one completed event per job, after the archive, with the final path. */
    @Test
    fun oneCompletedEventFollowsTheArchiveWithTheFinalPath() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        queue.add(QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4", moveTarget = "/done"))
        val seen = mutableListOf<String>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) {
            seen += if (it.type == EventType.QUEUE_ENTRY_COMPLETED) "${it.type} ${it.data["videoFile"]}" else it.type.name
        }

        upload()

        assertEquals(listOf("ARCHIVE_ENTRY_ADDED", "QUEUE_ENTRY_COMPLETED /done/a.mp4"), seen.takeLast(2))
        assertEquals(1, seen.count { it.startsWith("QUEUE_ENTRY_COMPLETED") })
    }

    /** DEC Q46: a failing cleanup script is logged; the job stays successful and the move still happens. */
    @Test
    fun aFailingCleanupScriptDoesNotFailTheJob() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        scripts.outcomes["clean"] = ScriptOutcome.RuntimeError("boom")
        val entry = videos.add(template, "/videos/a.mp4")
        queue.update(queue.find(entry.id)!!.copy(moveTarget = "/done"))

        upload()

        assertEquals(listOf("/done/a.mp4"), archived())
        assertEquals(listOf("WARNING Template LP, cleanup script: runtime error: boom"), log.entries)
    }

    /** Starts the routine and lets every step of the one job succeed. */
    private fun upload() {
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        while (uploads.running != null) uploads.finish(StepOutcome.Succeeded())
    }

    private fun archived() = archive.query(null, PageRequest(0, 100)).items.map { it.videoFile }
}
