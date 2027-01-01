package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Publish times of the videos the AutoUploader queues (ADD 2, SC8, SC11 a, DEC Q42). Clock: Mo 2026-12-07 10:00 Berlin. */
class PublishSchedulingTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock(Instant.parse("2026-12-07T09:00:00Z"), ZoneId.of("Europe/Berlin"))
    private val events = EventBus(clock)
    private val publishing = Template(
        TemplateId(1), TestAccounts.A.id, name = "LP", shouldPublishAt = true,
        publishTimes = listOf(PublishTime(MONDAY, LocalTime.parse("18:00"), 0), PublishTime(WEDNESDAY, LocalTime.parse("18:00"), 0)),
        nextUploadSuggestion = LocalDateTime.parse("2026-12-07T10:00"),
    )
    private val templates = InMemoryTemplateRepository(publishing)

    /** analysis/06 2.1: each video of a publishing directory takes the next publish time of its calculator. */
    @Test
    fun theVideosOfAPublishingDirectoryGetTheNextPublishTimes() {
        videos("/videos/a.mp4", "/videos/b.mp4")

        service().start(AutoUploaderRun(listOf(directory(1, "/videos"))))

        assertEquals(listOf("2026-12-07T17:00:00Z", "2026-12-09T17:00:00Z"), publishTimes())
    }

    /** analysis/06 2.1: a publish time only for a private template with "publish at" on and publish times. */
    @Test
    fun onlyAPrivateTemplateWithPublishAtOnAndPublishTimesSchedules() {
        val unpublishing = listOf(
            publishing.copy(id = TemplateId(2), privacy = Privacy.PUBLIC),
            publishing.copy(id = TemplateId(3), shouldPublishAt = false),
            publishing.copy(id = TemplateId(4), publishTimes = emptyList()),
        )
        unpublishing.forEach { videos("/t${it.id.value}/a.mp4") }
        val service = service(InMemoryTemplateRepository(*unpublishing.toTypedArray()))

        service.start(AutoUploaderRun(unpublishing.map { directory(it.id.value, "/t${it.id.value}", it.id) }))

        assertEquals(listOf(null, null, null), publishTimes())
    }

    /** DEC Q176: a publishing template in the recycle bin gives no publish times; the video gets the empty template. */
    @Test
    fun aTemplateInTheRecycleBinGivesNoPublishTimes() {
        val binned = publishing.copy(removedAt = java.time.Instant.EPOCH)
        videos("/lp/a.mp4")

        service(InMemoryTemplateRepository(binned)).start(AutoUploaderRun(listOf(directory(1, "/lp"))))

        assertEquals(listOf(null), publishTimes())
    }

    /** analysis/06 2.1: "Videos privat hochladen" for a directory: no publish time this run. */
    @Test
    fun uploadingADirectoryPrivateGivesNoPublishTime() {
        videos("/videos/a.mp4")
        val run = AutoUploaderRun(listOf(directory(1, "/videos")), startOptions = mapOf(WatchPathId(1) to StartOptions(uploadPrivate = true)))

        service().start(run)

        assertEquals(listOf(null), publishTimes())
    }

    /** analysis/06 1.1: the template privacy applies "unless the start-times option privat" is chosen. */
    @Test
    fun uploadingADirectoryPrivateMakesItsVideosPrivate() {
        videos("/videos/a.mp4")
        val run = AutoUploaderRun(listOf(directory(1, "/videos")), defaultStartOptions = StartOptions(uploadPrivate = true))

        service(InMemoryTemplateRepository(publishing.copy(privacy = Privacy.PUBLIC))).start(run)

        assertEquals(listOf(Privacy.PRIVATE), queue.query(QueueFilter(), PageRequest(0, 100)).items.map { it.details.privacy })
    }

    /** analysis/06 2.6: a custom start date of the run replaces the template suggestion. */
    @Test
    fun aCustomStartDateReplacesTheSuggestion() {
        videos("/videos/a.mp4")
        val options = StartOptions(startDate = LocalDateTime.parse("2026-12-08T10:00"))

        service().start(AutoUploaderRun(listOf(directory(1, "/videos")), startOptions = mapOf(WatchPathId(1) to options)))

        assertEquals(listOf("2026-12-09T17:00:00Z"), publishTimes())
    }

    /** analysis/06 2.1, DEC Q42g: a suggestion never set is the next full hour at the run start (18:00 here). */
    @Test
    fun aSuggestionNeverSetStartsAtTheNextFullHour() {
        clock.advance(Duration.ofMinutes(450))
        videos("/videos/a.mp4")
        val at1745 = publishing.copy(nextUploadSuggestion = null, publishTimes = listOf(PublishTime(MONDAY, LocalTime.parse("17:45"), 0)))

        service(InMemoryTemplateRepository(at1745)).start(AutoUploaderRun(listOf(directory(1, "/videos"))))

        assertEquals(listOf("2026-12-14T16:45:00Z"), publishTimes())
    }

    /** SC8: the chosen start slot of the run is used (the old app never applied it). */
    @Test
    fun theChosenStartSlotIsUsed() {
        videos("/videos/a.mp4")
        val options = StartOptions(startIndex = 1)

        service().start(AutoUploaderRun(listOf(directory(1, "/videos")), startOptions = mapOf(WatchPathId(1) to options)))

        assertEquals(listOf("2026-12-09T17:00:00Z"), publishTimes())
    }

    /** SC8, DEC Q42e: the global values apply to the directories the user did not set, not to the others. */
    @Test
    fun theGlobalValuesApplyToDirectoriesWithoutOwnOptions() {
        videos("/own/a.mp4", "/global/b.mp4")
        val run = AutoUploaderRun(
            listOf(directory(1, "/own"), directory(2, "/global")),
            startOptions = mapOf(WatchPathId(1) to StartOptions()),
            defaultStartOptions = StartOptions(startDate = LocalDateTime.parse("2026-12-08T10:00")),
        )

        service().start(run)

        assertEquals(listOf("2026-12-07T17:00:00Z", "2026-12-09T17:00:00Z"), publishTimes())
    }

    /** SC11 (a): each queued video advances the suggestion and saves it at once. */
    @Test
    fun eachQueuedVideoSavesTheAdvancedSuggestion() {
        videos("/videos/a.mp4", "/videos/b.mp4")

        service().start(AutoUploaderRun(listOf(directory(1, "/videos"))))

        assertEquals(LocalDateTime.parse("2026-12-14T18:00"), templates.find(publishing.id)?.nextUploadSuggestion)
    }

    /** analysis/06 2.1: a directory without publish times does not touch the suggestion. */
    @Test
    fun aDirectoryUploadedPrivateKeepsTheSuggestion() {
        videos("/videos/a.mp4")
        val run = AutoUploaderRun(listOf(directory(1, "/videos")), defaultStartOptions = StartOptions(uploadPrivate = true))

        service().start(run)

        assertEquals(LocalDateTime.parse("2026-12-07T10:00"), templates.find(publishing.id)?.nextUploadSuggestion)
    }

    /** analysis/06 2.2: one calculator per path and run, created at the start; the last save of the suggestion wins. */
    @Test
    fun twoDirectoriesWithTheSameTemplateEachStartFromTheSuggestionOfTheRunStart() {
        videos("/first/a.mp4", "/second/b.mp4")

        service().start(AutoUploaderRun(listOf(directory(1, "/first"), directory(2, "/second"))))

        assertEquals(listOf("2026-12-07T17:00:00Z", "2026-12-07T17:00:00Z"), publishTimes())
        assertEquals(LocalDateTime.parse("2026-12-09T18:00"), templates.find(publishing.id)?.nextUploadSuggestion)
    }

    private fun videos(vararg paths: String) {
        paths.forEach { fs.directory(it.substringBeforeLast('/')); fs.file(it) }
    }

    private fun publishTimes() = queue.query(QueueFilter(), PageRequest(0, 100)).items.map { it.details.publishAt?.toString() }

    private fun service(templates: InMemoryTemplateRepository = this.templates) = AutoUploaderService(
        fs, queue, archive, templates, events, PathRules.LINUX, InMemoryWatchPathRepository(),
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), ManualScheduler(clock), clock,
        FakeDirectoryChangeSource(), testVideoQueuing(queue, events, templates), InMemoryAutoUploaderSettingsRepository(AutoUploaderSettings(safetyRescanInterval = null)),
    )

    private fun directory(id: Long, path: String, template: TemplateId = publishing.id) =
        WatchPath.newWithDefaults(TestAccounts.A.id, path, template).copy(id = WatchPathId(id))
}
