package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.ManualUploadService
import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.ApplyTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.DraftDuplicate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.PreparedVideos
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** The add-videos dialog (analysis/02 U11-U14, DEC Q1, Q56-Q59). */
class ManualUploadServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val fs = InMemoryFileSystem()
    private val scripts = FakeScriptPort()
    /** Publishes Mondays and Wednesdays at 18:00; the clock starts on Thursday 2026-01-01 10:00 UTC. */
    private val letsPlay = Template(
        TemplateId(1), TestAccounts.A.id, name = "LP", title = "Folge <<<episode>>>", preparationScript = "prepare",
        shouldPublishAt = true, publishTimes = listOf(PublishTime(MONDAY, LocalTime.parse("18:00"), 0), PublishTime(WEDNESDAY, LocalTime.parse("18:00"), 0)),
    )
    private val shortsSettings = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND))
    private val shorts = Template(TemplateId(2), TestAccounts.A.id, name = "Shorts", title = "Short <<<clip>>>", notifications = shortsSettings)
    private val templates = InMemoryTemplateRepository(letsPlay, shorts)
    private val watchPaths = InMemoryWatchPathRepository()
    private val log = RecordingLogger()
    private val clock = MutableClock()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val events = EventBus(clock)
    private val desktop = FakeDesktopNotificationPort()
    private val videos = testVideoQueuing(
        queue, events, templates, scripts, log, watchPaths, NotificationService(desktop, FakeMailNotificationPort(), RecordingLogger()),
    )
    private val service = ManualUploadService(
        watchPaths, TemplateSelector(templates, PathRules.LINUX), TemplateEvaluator(scripts, PathRules.LINUX, log), fs, queue, archive, templates, clock,
        videos,
    )

    /** analysis/02 W3, QL13: each file gets the template of its nearest directory, evaluated with its scripts. */
    @Test
    fun aPreparedFileIsEvaluatedWithTheTemplateOfItsNearestDirectory() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos/shorts", shorts.id))

        val drafts = prepare("/videos/shorts/a.mp4").drafts

        assertEquals(listOf("/videos/shorts/a.mp4 2 Short clip!"), drafts.map { "${it.videoFile} ${it.templateId?.value} ${it.details.title}" })
    }

    /** DEC Q57, QL13: a file without a nearest directory gets the empty default template of the given account. */
    @Test
    fun aFileWithoutADirectoryGetsTheEmptyDefaultTemplate() {
        val draft = prepare("/elsewhere/a.mp4").drafts.single()

        assertEquals(TestAccounts.A.id to null, draft.accountId to draft.templateId)
    }

    /**
     * analysis/02 W3 (AddVideosForm.AddVideos): files are grouped by nearest directory in order of first appearance,
     * each group in its directory's search order; a file without a directory stays alone where it was given.
     */
    @Test
    fun preparedFilesAreGroupedByDirectoryInItsSearchOrder() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id).copy(searchOrder = SearchOrder.NAME_DESCENDING))
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/shorts", shorts.id))

        val drafts = prepare("/videos/a.mp4", "/shorts/z.mp4", "/videos/c.mp4", "/elsewhere/x.mp4", "/shorts/b.mp4", "/videos/b.mp4").drafts

        assertEquals(
            listOf("/videos/c.mp4", "/videos/b.mp4", "/videos/a.mp4", "/shorts/b.mp4", "/shorts/z.mp4", "/elsewhere/x.mp4"),
            drafts.map { it.videoFile },
        )
    }

    /** C17 test list: a file that does not exist is not prepared but reported as missing. */
    @Test
    fun aMissingFileIsReportedInsteadOfPrepared() {
        fs.file("/videos/a.mp4")

        val prepared = service.prepare(caller, PrepareVideos(TestAccounts.A.id, listOf("/videos/gone.mp4", "/videos/a.mp4"))).orFail()

        assertEquals(listOf("/videos/a.mp4") to listOf("/videos/gone.mp4"), prepared.drafts.map { it.videoFile } to prepared.missing)
    }

    /** DEC Q43, Q49: a draft carries its template's notification settings and its nearest directory's move target. */
    @Test
    fun aDraftCarriesTheNotificationSettingsAndTheMoveTarget() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/shorts", shorts.id).copy(moveAfterUpload = true, moveTarget = "/done"))

        val draft = prepare("/shorts/a.mp4").drafts.single()

        assertEquals(shortsSettings to "/done", draft.notifications to draft.moveTarget)
    }

    /** DEC Q59: files already queued or archived are prepared with a mark; the user decides. */
    @Test
    fun filesAlreadyQueuedOrArchivedAreMarked() {
        queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/queued.mp4"))
        archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/uploaded.mp4", null, Instant.EPOCH))

        val drafts = prepare("/videos/queued.mp4", "/videos/uploaded.mp4", "/videos/new.mp4").drafts

        assertEquals(listOf(DraftDuplicate.QUEUED, DraftDuplicate.ARCHIVED, null), drafts.map { it.duplicate })
    }



    /** DEC Q58, Q42g: a publishing template gives consecutive slots, starting at the next full hour without a suggestion. */
    @Test
    fun draftsOfAPublishingTemplateGetConsecutiveSlots() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))

        val drafts = prepare("/videos/a.mp4", "/videos/b.mp4").drafts

        assertEquals(listOf("2026-01-05T18:00:00Z", "2026-01-07T18:00:00Z"), drafts.map { it.details.publishAt.toString() })
    }



    /** DEC Q58: the schedule lasts the whole dialog session, so a second "+" round continues it (the old one restarted). */
    @Test
    fun aSecondRoundContinuesTheSchedule() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        prepare("/videos/a.mp4")

        val second = prepare("/videos/b.mp4").drafts.single()

        assertEquals("2026-01-07T18:00:00Z", second.details.publishAt.toString())
    }

    /** DEC Q56: confirm queues the drafts in the order given, with the values the user edited. */
    @Test
    fun confirmQueuesTheDraftsInTheGivenOrderWithTheEditedValues() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        val (a, b) = prepare("/videos/a.mp4", "/videos/b.mp4").drafts
        val settings = NotificationSettings(mail = setOf(NotificationEvent.UPLOAD_FAILED), mailReceiver = "me@example.org")

        service.confirm(caller, listOf(ConfirmDraft(b.id, b.details.copy(title = "Zweites"), settings), ConfirmDraft(a.id, a.details, a.notifications))).orFail()

        assertEquals(
            listOf("/videos/b.mp4 Zweites ${settings.mailReceiver}", "/videos/a.mp4 Folge episode! "),
            queue.query(QueueFilter(), PageRequest(0, 10)).items.map { "${it.videoFile} ${it.details.title} ${it.notifications.mailReceiver}" },
        )
    }



    /** DEC Q39e, SC15: a confirmed draft keeps its session for the cleanup and is announced as found with its settings. */
    @Test
    fun aConfirmedDraftKeepsItsSessionAndIsAnnouncedAsFound() {
        val draft = prepare("/videos/a.mp4").drafts.single()
        val added = mutableListOf<String>()
        events.subscribe(caller) { if (it.type == EventType.QUEUE_ENTRY_ADDED) added += it.data.getValue("videoFile") }

        service.confirm(caller, listOf(ConfirmDraft(draft.id, draft.details, NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND))))).orFail()

        assertEquals(false, scripts.sessions.single().closed)
        assertEquals(listOf("/videos/a.mp4"), added)
        assertEquals(listOf("VIDEO_FOUND /videos/a.mp4"), desktop.shown.map { "${it.event} ${it.videoFile}" })
    }

    /** C17 test list: an unknown draft refuses the whole confirm, so nothing is queued; a confirmed draft is gone. */
    @Test
    fun anUnknownDraftRefusesTheWholeConfirm() {
        val (a, b) = prepare("/videos/a.mp4", "/videos/b.mp4").drafts
        service.confirm(caller, listOf(ConfirmDraft(a.id, a.details, a.notifications))).orFail()

        val result = service.confirm(caller, listOf(ConfirmDraft(b.id, b.details, b.notifications), ConfirmDraft(a.id, a.details, a.notifications)))

        assertEquals(ErrorCode.DRAFT_NOT_FOUND, (result as UseCaseResult.Failure).error.code)
        assertEquals(listOf("/videos/a.mp4"), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
    }

    /** DEC Q58: confirm saves the suggestion of a template that gave a confirmed draft a slot; slots are not given back. */
    @Test
    fun confirmSavesTheSuggestionAfterAllSlotsGiven() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        val (a, _) = prepare("/videos/a.mp4", "/videos/b.mp4").drafts

        service.confirm(caller, listOf(ConfirmDraft(a.id, a.details, a.notifications))).orFail()

        assertEquals(LocalDateTime.parse("2026-01-12T18:00"), templates.find(letsPlay.id)!!.nextUploadSuggestion)
    }

    /** DEC Q59: a marked draft is queued anyway when the user confirms it. */
    @Test
    fun aDraftMarkedAsAlreadyQueuedIsQueuedAnyway() {
        queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/a.mp4"))
        val draft = prepare("/videos/a.mp4").drafts.single()

        service.confirm(caller, listOf(ConfirmDraft(draft.id, draft.details, draft.notifications))).orFail()

        assertEquals(2, queue.query(QueueFilter(), PageRequest(0, 10)).items.count { it.videoFile == "/videos/a.mp4" })
    }

    /** analysis/02 W3 "Abbrechen", DEC Q56, Q58: discard closes the sessions without a cleanup script and saves nothing. */
    @Test
    fun discardDropsTheDraftsWithoutCleanupOrSuggestion() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        val draft = prepare("/videos/a.mp4").drafts.single()

        service.discard(caller, listOf(draft.id, DraftId(999))).orFail()

        val session = scripts.sessions.single()
        assertEquals(true to listOf("prepare"), session.closed to session.ran.filter { it == "prepare" || it == "clean" })
        assertEquals(null, templates.find(letsPlay.id)!!.nextUploadSuggestion)
        assertEquals(ErrorCode.DRAFT_NOT_FOUND, (service.confirm(caller, listOf(ConfirmDraft(draft.id, draft.details, draft.notifications))) as UseCaseResult.Failure).error.code)
    }

    /** C17 test list: without drafts the dialog session ends; the next one starts from the stored suggestion again. */
    @Test
    fun aNewSessionStartsFromTheStoredSuggestion() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        val (a, b) = prepare("/videos/a.mp4", "/videos/b.mp4").drafts
        service.discard(caller, listOf(b.id))
        service.confirm(caller, listOf(ConfirmDraft(a.id, a.details, a.notifications))).orFail()
        templates.saveNextUploadSuggestion(letsPlay.id, LocalDateTime.parse("2026-02-02T18:00"))

        val next = prepare("/videos/c.mp4").drafts.single()

        assertEquals("2026-02-02T18:00:00Z", next.details.publishAt.toString())
    }

    /** DEC Q58: a template that does not publish gives no publish time. */
    @Test
    fun aTemplateThatDoesNotPublishGivesNoTime() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/shorts", shorts.id))

        assertEquals(null, prepare("/shorts/a.mp4").drafts.single().details.publishAt)
    }

    /** analysis/02 W4 "T", DEC Q58: another template re-evaluates the draft, gives it the next slot and closes the old session. */
    @Test
    fun applyingATemplateReEvaluatesTheDraft() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/shorts", shorts.id))
        val draft = prepare("/shorts/a.mp4").drafts.single()

        val changed = service.applyTemplate(caller, ApplyTemplate(listOf(draft.id), letsPlay.id)).orFail().single()
        service.confirm(caller, listOf(ConfirmDraft(changed.id, changed.details, changed.notifications))).orFail()

        assertEquals(
            listOf("1", "Folge episode!", "2026-01-05T18:00:00Z", letsPlay.notifications.toString()),
            listOf(changed.templateId?.value.toString(), changed.details.title, changed.details.publishAt.toString(), changed.notifications.toString()),
        )
        assertEquals(listOf(true, false), scripts.sessions.map { it.closed })
        assertEquals(letsPlay.id, queue.query(QueueFilter(), PageRequest(0, 10)).items.single().templateId)
    }

    /** DEC Q176, Q178: a template in the recycle bin cannot be applied; the draft stays as it is. */
    @Test
    fun aTemplateInTheRecycleBinCannotBeApplied() {
        val draft = prepare("/videos/a.mp4").drafts.single()
        templates.saveRemovedAt(shorts.id, java.time.Instant.EPOCH)

        val result = service.applyTemplate(caller, ApplyTemplate(listOf(draft.id), shorts.id))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("${shorts.id.value}"))), result)
        assertEquals(listOf(false), scripts.sessions.map { it.closed })
    }

    /** C17 test list: an unknown template or draft changes nothing. */
    @Test
    fun applyingAnUnknownTemplateOrToAnUnknownDraftChangesNothing() {
        val draft = prepare("/videos/a.mp4").drafts.single()

        val codes = listOf(
            service.applyTemplate(caller, ApplyTemplate(listOf(draft.id), TemplateId(99))),
            service.applyTemplate(caller, ApplyTemplate(listOf(draft.id, DraftId(99)), letsPlay.id)),
        ).map { (it as UseCaseResult.Failure).error.code }

        assertEquals(listOf(ErrorCode.TEMPLATE_NOT_FOUND, ErrorCode.DRAFT_NOT_FOUND), codes)
        assertEquals(listOf(false), scripts.sessions.map { it.closed })
    }

    private fun prepare(vararg files: String): PreparedVideos {
        files.forEach { fs.file(it) }
        return service.prepare(caller, PrepareVideos(TestAccounts.A.id, files.toList())).orFail()
    }
}
