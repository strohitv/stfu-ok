package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ScanResult
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.MarkAllAsUploaded
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class AutoUploaderServiceTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val watchPaths = InMemoryWatchPathRepository()
    private val gaming = Template(TemplateId(1), TestAccounts.A.id, name = "Gaming")
    private val series = Template(TemplateId(2), TestAccounts.B.id, name = "Series")
    private val service = service(PathRules.LINUX, gaming, series)

    @Test
    fun theInitialScanQueuesTheFoundFilesWithTheClosestTemplateAndItsAccount() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.directory("/videos/series")
        fs.file("/videos/series/s1.mp4")
        val videos = directory(1, "/videos", gaming.id, recursive = true)
        val seriesDirectory = directory(2, "/videos/series", series.id)

        val result = service.initialScan(AutoUploaderRun(listOf(videos, seriesDirectory)))

        assertEquals(
            listOf("/videos/a.mp4 1 account-a", "/videos/series/s1.mp4 2 account-b"),
            queued().map { "${it.videoFile} ${it.templateId?.value} ${it.accountId.value}" },
        )
        assertEquals(2, result.queued)
    }

    @Test
    fun inactiveDirectoriesAreNotScanned() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")

        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id).copy(inactive = true))))

        assertEquals(emptyList(), queued())
    }

    /** analysis/05 1.1: a directory ignored this time is neither scanned nor a template candidate. */
    @Test
    fun aDirectoryIgnoredThisTimeIsNotScannedAndGivesNoTemplate() {
        fs.directory("/videos")
        fs.directory("/videos/series")
        fs.file("/videos/series/s1.mp4")
        fs.directory("/other")
        fs.file("/other/o.mp4")
        val videos = directory(1, "/videos", gaming.id, recursive = true)
        val seriesDirectory = directory(2, "/videos/series", series.id)
        val other = directory(3, "/other", series.id)

        service.initialScan(AutoUploaderRun(listOf(videos, seriesDirectory, other), ignoredThisTime = setOf(WatchPathId(2), WatchPathId(3))))

        assertEquals(listOf("/videos/series/s1.mp4 1"), queued().map { "${it.videoFile} ${it.templateId?.value}" })
    }

    /** QL12 and DEC Q26: a path in the queue or the archive is not queued again, compared with the OS case rule. */
    @Test
    fun aPathInTheQueueOrTheArchiveIsNotQueuedAgain() {
        fs.directory("/videos")
        listOf("a.mp4", "B.mp4", "c.mp4").forEach { fs.file("/videos/$it") }
        queue.add(QueueEntry(TestAccounts.A.id, gaming.id, "/videos/A.mp4"))
        archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/b.mp4", null, Instant.EPOCH))
        val run = AutoUploaderRun(listOf(directory(1, "/videos", gaming.id)))
        val macos = service(PathRules.MACOS, gaming)

        val result = macos.initialScan(run)

        assertEquals(listOf("/videos/A.mp4", "/videos/c.mp4"), queued().map { it.videoFile })
        assertEquals(ScanResult(found = 3, queued = 1), result)
    }

    @Test
    fun onLinuxPathsThatDifferInCaseAreDifferentFiles() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        queue.add(QueueEntry(TestAccounts.A.id, gaming.id, "/videos/A.mp4"))

        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        assertEquals(listOf("/videos/A.mp4", "/videos/a.mp4"), queued().map { it.videoFile })
    }

    @Test
    fun eachQueuedVideoIsAnnounced() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.file("/videos/b.mp4")
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }

        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        assertEquals(
            listOf("QUEUE_ENTRY_ADDED /videos/a.mp4", "QUEUE_ENTRY_ADDED /videos/b.mp4"),
            received.map { "${it.type} ${it.data["videoFile"]}" },
        )
    }

    /** analysis/05 1.1: a directory missing at the start is skipped for this run; coming back is C6. */
    @Test
    fun aMissingDirectoryIsSkippedAndTheOthersAreScanned() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")

        val result = service.initialScan(AutoUploaderRun(listOf(directory(1, "/gone", gaming.id), directory(2, "/videos", gaming.id))))

        assertEquals(listOf("/videos/a.mp4"), queued().map { it.videoFile })
        assertEquals(ScanResult(found = 1, queued = 1), result)
    }

    /** DEC Q28d, Q29f: the template is gone, so the empty template applies for the directory's account. */
    @Test
    fun aVideoWhoseTemplateIsGoneIsQueuedWithoutTemplateForTheDirectorysAccount() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        val orphan = directory(1, "/videos", TemplateId(99)).copy(accountId = TestAccounts.B.id)

        service.initialScan(AutoUploaderRun(listOf(orphan)))

        assertEquals(listOf("/videos/a.mp4 null account-b"), queued().map { "${it.videoFile} ${it.templateId} ${it.accountId.value}" })
    }

    @Test
    fun aVideoInNestedWatchedDirectoriesIsQueuedOnce() {
        fs.directory("/videos")
        fs.directory("/videos/series")
        fs.file("/videos/series/s1.mp4")
        val run = AutoUploaderRun(listOf(directory(1, "/videos", gaming.id, recursive = true), directory(2, "/videos/series", series.id)))

        val result = service.initialScan(run)

        assertEquals(listOf("/videos/series/s1.mp4"), queued().map { it.videoFile })
        assertEquals(ScanResult(found = 2, queued = 1), result)
    }

    @Test
    fun markingAllAsUploadedArchivesTheVideosOfTheDirectoryThatAreNotQueued() {
        fs.directory("/videos")
        listOf("a.mp4", "b.mp4", "c.mp4").forEach { fs.file("/videos/$it") }
        queue.add(QueueEntry(TestAccounts.A.id, gaming.id, "/videos/b.mp4"))
        val inactive = watchPaths.add(directory(0, "/videos", gaming.id).copy(accountId = TestAccounts.B.id, inactive = true))

        val archived = service.markAllAsUploaded(CallerContext.LOCAL_DESKTOP, MarkAllAsUploaded(inactive.id)).orFail()

        assertEquals(listOf("/videos/a.mp4 account-b", "/videos/c.mp4 account-b"), archived.map { "${it.videoFile} ${it.accountId.value}" })
        assertEquals(listOf("/videos/b.mp4"), queued().map { it.videoFile })
    }

    /** spec/07: a file is ready once size and modification time stayed the same for the stability period (5 s). */
    @Test
    fun aNewFileIsQueuedOnlyAfterItStayedUnchangedForTheStabilityPeriod() {
        fs.directory("/videos")
        fs.file("/videos/new.mp4", lastModified = clock.instant())
        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        scheduler.advance(Duration.ofSeconds(4))
        val early = queued().map { it.videoFile }
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(emptyList(), listOf("/videos/new.mp4")), listOf(early, queued().map { it.videoFile }))
    }

    private fun service(rules: PathRules, vararg templates: Template, scripts: FakeScriptPort = FakeScriptPort()) = AutoUploaderService(
        fs, queue, archive, InMemoryTemplateRepository(*templates), events, rules, watchPaths, ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)),
        scheduler, clock, FakeDirectoryChangeSource(), testVideoQueuing(queue, events, scripts = scripts), InMemoryAutoUploaderSettingsRepository(NO_RESCAN),
    )

    @Test
    fun markingAnUnknownDirectoryIsNotFound() {
        val result = service.markAllAsUploaded(CallerContext.LOCAL_DESKTOP, MarkAllAsUploaded(WatchPathId(99)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_NOT_FOUND, listOf("99"))), result)
    }

    @Test
    fun aReaderMayNotMarkVideosAsUploaded() {
        val port = PermissionEnforcement.protect(AutoUploaderPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val result = port.markAllAsUploaded(reader, MarkAllAsUploaded(WatchPathId(1)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CONTROL_QUEUE"))), result)
    }

    @Test
    fun aChangeDuringTheWaitRestartsIt() {
        fs.directory("/videos")
        fs.file("/videos/new.mp4", size = 100, lastModified = clock.instant())
        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        scheduler.advance(Duration.ofSeconds(3))
        fs.file("/videos/new.mp4", size = 200, lastModified = clock.instant())

        scheduler.advance(Duration.ofSeconds(6))
        val early = queued().map { it.videoFile }
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(emptyList(), listOf("/videos/new.mp4")), listOf(early, queued().map { it.videoFile }))
    }

    @Test
    fun aFileThatDisappearsWhileWaitingIsNeverQueued() {
        fs.directory("/videos")
        fs.file("/videos/gone.mp4", lastModified = clock.instant())
        fs.file("/videos/stays.mp4", lastModified = clock.instant())
        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.delete("/videos/gone.mp4")

        scheduler.advance(Duration.ofSeconds(30))

        assertEquals(listOf("/videos/stays.mp4"), queued().map { it.videoFile })
    }

    /** spec/07 and DEC Q30c: a file still held by another program is checked again every stability period. */
    @Test
    fun aFileThatCannotBeOpenedForWritingWaitsUntilItCan() {
        fs.directory("/videos")
        fs.file("/videos/busy.mp4")
        fs.locked("/videos/busy.mp4")
        val result = service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        scheduler.advance(Duration.ofSeconds(10))
        val whileLocked = queued().map { it.videoFile }
        fs.locked("/videos/busy.mp4", isLocked = false)
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf(emptyList(), listOf("/videos/busy.mp4")), listOf(whileLocked, queued().map { it.videoFile }))
        assertEquals(ScanResult(found = 1, queued = 0), result)
    }

    @Test
    fun aWaitingFileThatWasQueuedOrArchivedMeanwhileIsNotQueuedAgain() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4", lastModified = clock.instant())
        fs.file("/videos/b.mp4", lastModified = clock.instant())
        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/a.mp4"))
        archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/b.mp4", null, Instant.EPOCH))

        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf("/videos/a.mp4 null"), queued().map { "${it.videoFile} ${it.templateId}" })
    }

    /** DEC Q30b: a file unchanged for the whole stability period when first seen is ready at once. */
    @Test
    fun aFileUnchangedForTheStabilityPeriodWhenFoundIsQueuedAtOnce() {
        fs.directory("/videos")
        fs.file("/videos/old.mp4", lastModified = clock.instant().minusSeconds(5))
        fs.file("/videos/recent.mp4", lastModified = clock.instant().minusSeconds(4))

        val result = service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        assertEquals(listOf("/videos/old.mp4"), queued().map { it.videoFile })
        assertEquals(ScanResult(found = 2, queued = 1), result)
    }

    @Test
    fun aFileCreatedInAWatchedDirectoryIsQueuedWhenReady() {
        fs.directory("/videos")
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.file("/videos/new.mp4", lastModified = clock.instant())

        service.fileChanged(FileChange.Created("/videos/new.mp4"))
        scheduler.advance(Duration.ofSeconds(4))
        val early = queued().map { it.videoFile }
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(emptyList(), listOf("/videos/new.mp4 1")), listOf(early, queued().map { "${it.videoFile} ${it.templateId?.value}" }))
    }

    /** Events follow the rules of the scan: video types, filter, "_" names, hidden files, recursion, the ignore list. */
    @Test
    fun aCreatedFileTheScanWouldSkipIsIgnored() {
        fs.directory("/videos")
        fs.directory("/videos/sub")
        fs.directory("/elsewhere")
        val skipped = listOf("/videos/notes.txt", "/videos/_draft.mp4", "/videos/.hidden.mp4", "/videos/sub/deep.mp4", "/elsewhere/x.mp4", "/videos/x.tmp.mp4")
        skipped.forEach { fs.file(it, hidden = it.contains("/.")) }
        fs.file("/videos/ok.mp4")
        val custom = AutoUploaderService(
            fs, queue, archive, InMemoryTemplateRepository(gaming), events, PathRules.LINUX, watchPaths,
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), scheduler, clock, FakeDirectoryChangeSource(),
            testVideoQueuing(queue, events), InMemoryAutoUploaderSettingsRepository(NO_RESCAN.copy(ignoredFiles = "*.tmp.mp4")),
        )
        custom.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        val scanned = queued().map { it.videoFile }

        (skipped + "/videos/ok.mp4").forEach { custom.fileChanged(FileChange.Created(it)) }
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf("/videos/ok.mp4"), scanned)
        assertEquals(listOf("/videos/ok.mp4"), queued().map { it.videoFile })
    }

    /** DEC Q30e: the old watcher took events from hidden subdirectories; now only with "search hidden". */
    @Test
    fun aFileCreatedInAHiddenSubdirectoryCountsOnlyWhenHiddenDirectoriesAreSearched() {
        fs.directory("/videos")
        fs.directory("/videos/.cache", hidden = true)
        fs.directory("/hidden-ok")
        fs.directory("/hidden-ok/.cache", hidden = true)
        val videos = directory(1, "/videos", gaming.id, recursive = true)
        val hiddenOk = directory(2, "/hidden-ok", gaming.id, recursive = true).withIncludeHidden(true)
        service.start(AutoUploaderRun(listOf(videos, hiddenOk)))
        listOf("/videos/.cache/x.mp4", "/hidden-ok/.cache/y.mp4").forEach {
            fs.file(it)
            service.fileChanged(FileChange.Created(it))
        }

        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf("/hidden-ok/.cache/y.mp4"), queued().map { it.videoFile })
    }

    @Test
    fun aBurstOfEventsForOneFileLeavesOneCheckAndQueuesItOnce() {
        fs.directory("/videos")
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.file("/videos/new.mp4", lastModified = clock.instant())

        listOf(FileChange.Created("/videos/new.mp4"), FileChange.Modified("/videos/new.mp4"), FileChange.Created("/videos/new.mp4"))
            .forEach { service.fileChanged(it) }
        val pending = scheduler.pendingTasks
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(1, pending)
        assertEquals(listOf("/videos/new.mp4"), queued().map { it.videoFile })
    }

    @Test
    fun aFileAScanFindsWhileItWaitsIsTrackedOnce() {
        fs.directory("/videos")
        val run = AutoUploaderRun(listOf(directory(1, "/videos", gaming.id)))
        service.start(run)
        fs.file("/videos/new.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Created("/videos/new.mp4"))

        service.initialScan(run)

        assertEquals(1, scheduler.pendingTasks)
    }

    @Test
    fun aDeletedWaitingFileIsDropped() {
        fs.directory("/videos")
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.file("/videos/new.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Created("/videos/new.mp4"))

        fs.delete("/videos/new.mp4")
        service.fileChanged(FileChange.Deleted("/videos/new.mp4"))

        assertEquals(0, scheduler.pendingTasks)
    }

    @Test
    fun aMovedFileIsDroppedAtItsOldPathAndWaitsAtItsNewOne() {
        fs.directory("/videos")
        fs.directory("/downloads")
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.file("/videos/renamed.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Created("/videos/renamed.mp4"))

        fs.delete("/videos/renamed.mp4")
        fs.file("/videos/final.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Moved("/videos/renamed.mp4", "/videos/final.mp4"))
        fs.file("/videos/arrived.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Moved("/downloads/arrived.mp4", "/videos/arrived.mp4"))
        val pending = scheduler.pendingTasks
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(2, pending)
        assertEquals(setOf("/videos/final.mp4", "/videos/arrived.mp4"), queued().map { it.videoFile }.toSet())
    }

    /** DEC Q30g and QL12: the path alone counts, so a change after queueing or archiving causes nothing. */
    @Test
    fun aChangeToAQueuedOrArchivedFileCausesNothing() {
        fs.directory("/videos")
        fs.file("/videos/queued.mp4", lastModified = clock.instant())
        fs.file("/videos/archived.mp4", lastModified = clock.instant())
        queue.add(QueueEntry(TestAccounts.A.id, gaming.id, "/videos/queued.mp4"))
        archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/archived.mp4", null, Instant.EPOCH))
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        listOf("/videos/queued.mp4", "/videos/archived.mp4").forEach { service.fileChanged(FileChange.Modified(it)) }
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(0, scheduler.pendingTasks)
        assertEquals(listOf("/videos/queued.mp4"), queued().map { it.videoFile })
    }

    @Test
    fun stoppingTheRunCancelsTheChecksAndIgnoresLaterEvents() {
        fs.directory("/videos")
        service.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))
        fs.file("/videos/a.mp4", lastModified = clock.instant())
        fs.file("/videos/b.mp4", lastModified = clock.instant())
        service.fileChanged(FileChange.Created("/videos/a.mp4"))

        service.stop()
        service.fileChanged(FileChange.Created("/videos/b.mp4"))
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(emptyList(), queued())
    }

    /** DEC Q30f: changes count only during a run. */
    @Test
    fun aChangeBeforeTheRunStartsIsIgnored() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4", lastModified = clock.instant())

        service.fileChanged(FileChange.Created("/videos/a.mp4"))

        assertEquals(0, scheduler.pendingTasks)
    }

    /** DEC Q33c: a video the scan queues carries the details of its template. */
    @Test
    fun aScannedVideoCarriesTheDetailsOfItsTemplate() {
        fs.directory("/videos")
        fs.file("/videos/clip.mp4")
        val titled = service(PathRules.LINUX, gaming.copy(title = "Clip from <<<foldername>>>"))

        titled.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        assertEquals(listOf("Clip from foldername!"), queued().map { it.details.title })
    }

    /** DEC QL14, spec/07: a broken script empties the field but never stops the scan; every video is queued. */
    @Test
    fun aBrokenScriptNeverStopsTheScan() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.file("/videos/b.mp4")
        val scripts = FakeScriptPort().apply { throwing["boom"] = IllegalStateException("engine crashed") }
        val broken = service(PathRules.LINUX, gaming.copy(title = "<<<boom>>>"), scripts = scripts)

        broken.start(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id))))

        assertEquals(listOf("/videos/a.mp4 ", "/videos/b.mp4 "), queued().map { "${it.videoFile} ${it.details.title}" })
    }

    /** DEC Q43, analysis/05 2.5: the directory that found the video gives its move target, decided when queued. */
    @Test
    fun aQueuedVideoKeepsTheMoveTargetOfTheDirectoryThatFoundIt() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        val moving = directory(1, "/videos", gaming.id).copy(moveAfterUpload = true, moveTarget = "/done")

        service.initialScan(AutoUploaderRun(listOf(moving)))

        assertEquals(listOf("/done"), queued().map { it.moveTarget })
    }

    /** DEC Q159, T2: the directory that found a queued file stores it with the time and announces the change; a file not queued stores nothing. */
    @Test
    fun aQueuedFileBecomesTheLastDetectedFileOfItsDirectory() {
        fs.directory("/videos")
        listOf("a.mp4", "b.mp4").forEach { fs.file("/videos/$it") }
        fs.directory("/done")
        fs.file("/done/old.mp4")
        queue.add(QueueEntry(TestAccounts.A.id, gaming.id, "/done/old.mp4"))
        val videos = watchPaths.add(directory(0, "/videos", gaming.id))
        val done = watchPaths.add(directory(0, "/done", gaming.id))
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }

        service.initialScan(AutoUploaderRun(listOf(videos, done)))

        assertEquals(DetectedFile("/videos/b.mp4", clock.instant()), watchPaths.find(videos.id)?.lastDetected)
        assertEquals(null, watchPaths.find(done.id)?.lastDetected)
        assertEquals(
            List(2) { "WATCH_PATH_CHANGED watchPath:${videos.id.value}" },
            received.filter { it.type == EventType.WATCH_PATH_CHANGED }.map { "${it.type} ${it.entityId}" },
        )
    }

    /** DEC Q158, Q159: a directory removed during the run still queues its files, but nothing is stored or announced for it. */
    @Test
    fun aDirectoryRemovedDuringTheRunKeepsNoLastDetectedFile() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        val videos = watchPaths.add(directory(0, "/videos", gaming.id))
        watchPaths.remove(videos.id)
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }

        service.initialScan(AutoUploaderRun(listOf(videos)))

        assertEquals(listOf("/videos/a.mp4"), queued().map { it.videoFile })
        assertEquals(emptyList(), received.filter { it.type == EventType.WATCH_PATH_CHANGED })
        assertEquals(emptyList(), watchPaths.findAll())
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 100)).items

    private fun directory(id: Long, path: String, templateId: TemplateId, recursive: Boolean = false) =
        WatchPath.newWithDefaults(TestAccounts.A.id, path, templateId).copy(id = WatchPathId(id), recursive = recursive)

    private companion object {
        /** These tests count pending readiness checks; the safety rescan has its own tests. */
        val NO_RESCAN = AutoUploaderSettings(safetyRescanInterval = null)
    }
}
