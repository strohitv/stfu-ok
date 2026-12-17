package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.RunControlService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ChangeEndAction
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 8, analysis/05 1.1, 3.1, 3.2, DEC Q47: run control. */
class RunControlServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val monday = listOf(PublishTime(DayOfWeek.MONDAY, LocalTime.parse("18:00"), 0))
    private val publishing = Template(
        TemplateId(3), TestAccounts.A.id, name = "LP", shouldPublishAt = true, publishTimes = monday,
        nextUploadSuggestion = LocalDateTime.parse("2026-01-05T18:00"),
    )
    private val templates = InMemoryTemplateRepository(
        Template(TemplateId(1), TestAccounts.A.id, name = "A"), Template(TemplateId(2), TestAccounts.B.id, name = "B"), publishing,
    )
    private val watchPaths = InMemoryWatchPathRepository()
    private val videos = testVideoQueuing(queue, events, templates, watchPaths = watchPaths)
    private val archiveService = ArchiveService(queue, archive, events, clock, FakeTransactions(), videos)
    private val routine = UploadRoutine(queue, uploads, fs, scheduler, clock, FixedRandom(17), events, archiveService, testPostUploadActions(fs, events), testNotifications())
    private val changes = FakeDirectoryChangeSource()
    private val autoUploader = AutoUploaderService(
        fs, queue, archive, templates, events, PathRules.LINUX, watchPaths, archiveService, scheduler, clock,
        changes, videos, InMemoryAutoUploaderSettingsRepository(AutoUploaderSettings(safetyRescanInterval = null)),
    )
    private val endActions = FakeEndActionPort()
    private val endActionSettings = InMemoryEndActionSettingsRepository()
    private val log = RecordingLogger()
    private val processes = FakeProcessWatcher()
    private val control = RunControlService(autoUploader, routine, watchPaths, events, queue, endActions, scheduler, clock, processes, templates, endActionSettings, fs, log)

    @Test
    fun startingTheQueueRunsTheFirstJob() {
        queued("/videos/a.mp4")

        val status = control.startQueue(caller, StartQueue()).orFail()

        assertEquals(RunStatus(RunState.QUEUE_ONLY), status)
        assertEquals(listOf("/videos/a.mp4"), uploads.requests.map { it.videoFile })
    }

    /** analysis/05 1.1: stop cancels the upload; the job resumes when the run starts again (spec/05). */
    @Test
    fun stoppingInterruptsTheRunningJob() {
        val entry = queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue()).orFail()

        val status = control.stop(caller).orFail()

        assertEquals(RunStatus(RunState.STOPPED), status)
        assertEquals(JobState.INTERRUPTED, queue.find(entry.id)?.state)
    }

    /** DEC Q47k, analysis/05 1.1: active directories of every account, without those ignored this time. */
    @Test
    fun startingTheAutoUploaderWatchesTheActiveDirectoriesOfAllAccountsThenUploads() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        directory("/b", TestAccounts.B.id, TemplateId(2))
        directory("/inactive", TestAccounts.A.id, TemplateId(1), inactive = true)
        val ignored = directory("/ignored", TestAccounts.A.id, TemplateId(1))

        val status = control.startAutoUploader(caller, StartAutoUploader(ignoredThisTime = setOf(ignored.id))).orFail()

        assertEquals(RunStatus(RunState.AUTO_UPLOADER), status)
        assertEquals(listOf("/a/v.mp4", "/b/v.mp4"), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
        assertEquals(listOf("/a/v.mp4"), uploads.requests.map { it.videoFile })
    }

    /** DEC U1, U2: started without the queue, the AutoUploader only watches; found videos are queued, none uploads. */
    @Test
    fun theAutoUploaderCanWatchWithoutTheQueue() {
        directory("/a", TestAccounts.A.id, TemplateId(1))

        val status = control.startAutoUploader(caller, StartAutoUploader(startQueue = false)).orFail()

        assertEquals(RunStatus(RunState.WATCHING), status)
        assertEquals(listOf("/a/v.mp4"), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
        assertEquals(emptyList(), uploads.requests)
    }

    /** DEC U2: started without the queue while the queue already runs, both run. */
    @Test
    fun theAutoUploaderJoinsARunningQueue() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        val status = control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM, startQueue = false)).orFail()

        assertEquals(RunStatus(RunState.AUTO_UPLOADER, EndAction.CLOSE_PROGRAM), status)
    }

    /** DEC U2: starting the queue while the AutoUploader only watches makes both run. */
    @Test
    fun theQueueJoinsAWatchingAutoUploader() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader(startQueue = false)).orFail()

        val status = control.startQueue(caller, StartQueue()).orFail()

        assertEquals(RunStatus(RunState.AUTO_UPLOADER), status)
        assertEquals(listOf("/a/v.mp4"), uploads.requests.map { it.videoFile })
    }

    /** analysis/05 1.1: the AutoUploader needs at least one active directory; nothing starts without one. */
    @Test
    fun withoutAnActiveDirectoryTheAutoUploaderDoesNotStart() {
        queued("/videos/a.mp4")
        directory("/inactive", TestAccounts.A.id, TemplateId(1), inactive = true)

        val result = control.startAutoUploader(caller, StartAutoUploader())

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.NO_ACTIVE_DIRECTORY)), result)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
        assertEquals(emptyList(), uploads.requests)
    }

    /** analysis/05 1.1: stop ends the watching too. */
    @Test
    fun stoppingEndsTheWatchingOfTheAutoUploader() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader()).orFail()
        val watchedWhileRunning = changes.watched

        control.stop(caller).orFail()

        assertEquals(listOf(setOf("/a"), emptySet()), listOf(watchedWhileRunning, changes.watched))
    }

    /** DEC U3: stopping the AutoUploader ends the watching; the queue goes on with its end action. */
    @Test
    fun stoppingTheAutoUploaderLeavesTheQueueRunning() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM)).orFail()
        val running = queue.query(QueueFilter(), PageRequest(0, 10)).items.single()

        val status = control.stopAutoUploader(caller).orFail()

        assertEquals(RunStatus(RunState.QUEUE_ONLY, EndAction.CLOSE_PROGRAM), status)
        assertEquals(emptySet(), changes.watched)
        assertEquals(JobState.RUNNING, queue.find(running.id)?.state)
    }

    /** DEC U3: a watching-only AutoUploader stops the run; with nothing to stop nothing changes. */
    @Test
    fun stoppingAWatchingAutoUploaderStopsTheRun() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        val idle = control.stopAutoUploader(caller).orFail()
        control.startAutoUploader(caller, StartAutoUploader(startQueue = false)).orFail()

        val status = control.stopAutoUploader(caller).orFail()

        assertEquals(listOf(RunStatus(RunState.STOPPED), RunStatus(RunState.STOPPED)), listOf(idle, status))
        assertEquals(emptySet(), changes.watched)
    }

    /** DEC U3: stopping the queue interrupts the running job; the AutoUploader goes on watching. */
    @Test
    fun stoppingTheQueueLeavesTheAutoUploaderWatching() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader()).orFail()
        val running = queue.query(QueueFilter(), PageRequest(0, 10)).items.single()

        val status = control.stopQueue(caller).orFail()

        assertEquals(RunStatus(RunState.WATCHING), status)
        assertEquals(setOf("/a"), changes.watched)
        assertEquals(JobState.INTERRUPTED, queue.find(running.id)?.state)
    }

    /** DEC U3: a queue without the AutoUploader, also one finishing its job, stops the run; nothing else changes. */
    @Test
    fun stoppingTheQueueAloneStopsTheRun() {
        val idle = control.stopQueue(caller).orFail()
        val first = queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue()).orFail()
        val queueOnly = control.stopQueue(caller).orFail()
        control.startQueue(caller, StartQueue()).orFail()
        control.finishThenStop(caller).orFail()

        val finishing = control.stopQueue(caller).orFail()

        assertEquals(List(3) { RunStatus(RunState.STOPPED) }, listOf(idle, queueOnly, finishing))
        assertEquals(JobState.INTERRUPTED, queue.find(first.id)?.state)
    }

    /** DEC U1: while only the AutoUploader watches, nothing uploads, so the run never ends by itself. */
    @Test
    fun aWatchingAutoUploaderNeverEndsTheRun() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        queue.update(queued("/videos/done.mp4").copy(state = JobState.SUCCESSFUL))

        val status = control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM, startQueue = false)).orFail()
        queue.query(QueueFilter(), PageRequest(0, 10)).items.forEach { queue.update(it.copy(state = JobState.SUCCESSFUL)) }
        events.publish(EventType.QUEUE_ENTRY_COMPLETED, "queueEntry:1", null, emptyMap())

        assertEquals(RunStatus(RunState.WATCHING, EndAction.CLOSE_PROGRAM), status)
        assertEquals(RunStatus(RunState.WATCHING, EndAction.CLOSE_PROGRAM), control.status(caller).orFail())
        assertEquals(emptyList(), endActions.performed)
    }

    /** DEC Q47: the UI follows the run through its events. */
    @Test
    fun everyStateChangeIsPublished() {
        queued("/videos/a.mp4")
        val seen = mutableListOf<String>()
        events.subscribe(caller) { if (it.type == EventType.RUN_STATE_CHANGED) seen += "${it.entityId} ${it.data["state"]} ${it.data["endAction"]}" }

        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()
        control.stop(caller).orFail()

        assertEquals(listOf("run QUEUE_ONLY CLOSE_PROGRAM", "run STOPPED NOTHING"), seen)
    }

    /** SC18, analysis/05 3.1: when no job waits or runs, the run stops and its end action runs. */
    @Test
    fun theEndActionRunsWhenTheLastJobIsDone() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
        assertEquals(listOf("/videos/a.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
    }

    /** DEC Q47c: a skipped job does not hold back the end. */
    @Test
    fun aSkippedJobDoesNotHoldBackTheEnd() {
        queued("/videos/a.mp4")
        val skipped = queued("/videos/b.mp4")
        queue.update(skipped.copy(skipped = true))
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** SC18, DEC Q47c: failed, cancelled and paused jobs do not hold back the end (as in the old app). */
    @Test
    fun failedCancelledAndPausedJobsDoNotHoldBackTheEnd() {
        queued("/videos/a.mp4")
        listOf(JobState.ERROR, JobState.CANCELED, JobState.PAUSED).forEach { state ->
            val entry = queued("/videos/${state.name}.mp4")
            queue.update(entry.copy(state = state))
        }
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** SC18: a job waiting for the quota or for its retry still counts as running. */
    @Test
    fun aJobWaitingForTheQuotaOrARetryHoldsBackTheEnd() {
        queued("/videos/a.mp4")
        queued("/videos/b.mp4", TestAccounts.B.id)
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        uploads.finish(StepOutcome.QuotaExceeded)
        uploads.finish(StepOutcome.Failed("network"))

        assertEquals(listOf(JobState.QUOTA_REACHED, JobState.BROKE), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.state })
        assertEquals(emptyList(), endActions.performed)
    }

    /** analysis/05 3.1: with "Nichts tun" the run never ends by itself; the AutoUploader keeps watching. */
    @Test
    fun withoutAnEndActionTheAutoUploaderKeepsWatching() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader()).orFail()

        uploadTheRunningJob()

        assertEquals(RunStatus(RunState.AUTO_UPLOADER), control.status(caller).orFail())
        assertEquals(setOf("/a"), changes.watched)
    }

    /** SC18, analysis/05 3.1: an AutoUploader run ends like a queue run, and stops watching. */
    @Test
    fun anAutoUploaderRunEndsAfterItsLastJobAndStopsWatching() {
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM)).orFail()

        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
        assertEquals(emptySet(), changes.watched)
    }

    /** analysis/05 3.1 (EndIfShouldEnd): the run cannot end before the initial scan has finished. */
    @Test
    fun theRunDoesNotEndDuringTheInitialScan() {
        val failed = queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/old/failed.mp4", state = JobState.ERROR))
        directory("/a", TestAccounts.A.id, TemplateId(1))
        fs.onList = { events.publish(EventType.QUEUE_ENTRY_CHANGED, "queueEntry:${failed.id.value}", failed.accountId, mapOf("state" to "ERROR")) }

        control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM)).orFail()

        assertEquals(emptyList(), endActions.performed)
        assertEquals(listOf("/a/v.mp4"), uploads.requests.map { it.videoFile })
    }

    /** SC18: once the initial scan has found nothing to upload, the run ends at once. */
    @Test
    fun aRunWithNothingToUploadEndsRightAfterItsStart() {
        fs.directory("/empty")
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/empty", TemplateId(1)))

        control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM)).orFail()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** SC18: one rule for both kinds of run; an empty queue ends a queue run at once. */
    @Test
    fun aQueueRunWithAnEmptyQueueEndsRightAfterItsStart() {
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** analysis/05 3.1 ("canceled"): stopping by hand runs no end action. */
    @Test
    fun stoppingByHandRunsNoEndAction() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        control.stop(caller).orFail()

        assertEquals(emptyList(), endActions.performed)
    }

    /** DEC Q47d: the end action belongs to one run; the next run starts with "nothing" unless chosen again. */
    @Test
    fun theEndActionIsChosenPerRun() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()
        control.stop(caller).orFail()

        control.startQueue(caller, StartQueue()).orFail()
        uploadTheRunningJob()

        assertEquals(RunStatus(RunState.QUEUE_ONLY), control.status(caller).orFail())
        assertEquals(emptyList(), endActions.performed)
    }

    /** DEC Q208, U6: the end action can be chosen after the start, like in the old app; it runs at the end. */
    @Test
    fun theEndActionCanBeChangedWhileTheQueueUploads() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue()).orFail()

        val status = control.changeEndAction(caller, ChangeEndAction(EndAction.CLOSE_PROGRAM)).orFail()
        uploadTheRunningJob()

        assertEquals(RunStatus(RunState.QUEUE_ONLY, EndAction.CLOSE_PROGRAM), status)
        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** DEC U6: only while the queue uploads; stopped, watching or finishing it is refused. */
    @Test
    fun theEndActionCannotBeChangedWhileTheQueueDoesNotUpload() {
        val result = control.changeEndAction(caller, ChangeEndAction(EndAction.SHUT_DOWN))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.COMMAND_NOT_ALLOWED, listOf("CHANGE_END_ACTION", "STOPPED"))), result)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** DEC U6: the same checks as at the start; a changed command runs with the settings read at the change. */
    @Test
    fun aChangedEndCommandIsCheckedAndRunsAtTheEnd() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue()).orFail()
        val missing = control.changeEndAction(caller, ChangeEndAction(EndAction.RUN_COMMAND))
        endActionSettings.save(EndActionSettings(commandLine = "echo fertig"))

        control.changeEndAction(caller, ChangeEndAction(EndAction.RUN_COMMAND)).orFail()
        uploadTheRunningJob()

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.END_COMMAND_MISSING)), missing)
        assertEquals(listOf("command echo fertig close=false"), endActions.commands)
    }

    /** DEC Q47b: the shutdown waits 60 s, announced with its due time, like the old "shutdown -s -t 60". */
    @Test
    fun theShutdownWaitsSixtySecondsAnnouncedWithItsDueTime() {
        queued("/videos/a.mp4")
        val announced = mutableListOf<String>()
        events.subscribe(caller) { if (it.type == EventType.END_ACTION_PENDING) announced += "${it.data["endAction"]} ${it.data["dueAt"]}" }
        control.startQueue(caller, StartQueue(EndAction.SHUT_DOWN)).orFail()
        val dueAt = clock.instant().plusSeconds(60)

        uploadTheRunningJob()
        val waiting = listOf(control.status(caller).orFail(), endActions.performed.toList())
        scheduler.advance(Duration.ofSeconds(60))

        assertEquals(listOf(RunStatus(RunState.STOPPED, EndAction.SHUT_DOWN, dueAt), emptyList<EndAction>()), waiting)
        assertEquals(listOf("SHUT_DOWN $dueAt"), announced)
        assertEquals(listOf(EndAction.SHUT_DOWN), endActions.performed)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** DEC Q47b: the waiting shutdown can be cancelled; then nothing happens. */
    @Test
    fun aWaitingShutdownCanBeCancelled() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.SHUT_DOWN)).orFail()
        uploadTheRunningJob()

        val status = control.cancelEndAction(caller).orFail()
        scheduler.advance(Duration.ofSeconds(60))

        assertEquals(RunStatus(RunState.STOPPED), status)
        assertEquals(emptyList(), endActions.performed)
    }

    /** ADD 8: a failing end action is logged; the run has ended anyway. */
    @Test
    fun aFailingEndActionIsLogged() {
        endActions.failing = "not allowed"
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        uploadTheRunningJob()

        assertEquals(listOf("WARNING End action CLOSE_PROGRAM failed: not allowed"), log.entries)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** DEC Q120, I4: a command line end action needs a command line; nothing starts without one. */
    @Test
    fun aRunCommandWithoutACommandLineDoesNotStart() {
        queued("/videos/a.mp4")
        fs.directory("/empty")
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/empty", TemplateId(1)))
        endActionSettings.save(EndActionSettings(commandLine = "   "))

        val results = listOf(control.startQueue(caller, StartQueue(EndAction.RUN_COMMAND)), control.startAutoUploader(caller, StartAutoUploader(EndAction.RUN_COMMAND)))

        assertEquals(List(2) { UseCaseResult.Failure(UseCaseError(ErrorCode.END_COMMAND_MISSING)) }, results)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
        assertEquals(emptyList(), uploads.requests)
    }

    /** DEC Q120, I4: the script must be an existing file; a missing one or a folder refuses the start. */
    @Test
    fun aScriptThatIsNoFileDoesNotStart() {
        fs.directory("/scripts")
        val results = listOf("", "/scripts/missing.sh", "/scripts").map { path ->
            endActionSettings.save(EndActionSettings(scriptPath = path))
            control.startQueue(caller, StartQueue(EndAction.RUN_SCRIPT))
        }

        assertEquals(List(3) { UseCaseResult.Failure(UseCaseError(ErrorCode.END_SCRIPT_MISSING)) }, results)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** DEC Q117, I3: the command line runs when the run ends, with the settings of its start. */
    @Test
    fun theCommandLineRunsAtTheEndWithTheSettingsOfTheStart() {
        endActionSettings.save(EndActionSettings(commandLine = "backup.sh --all", closeAppWhenCommandStarts = true))
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.RUN_COMMAND)).orFail()
        endActionSettings.save(EndActionSettings(commandLine = "changed during the run"))

        uploadTheRunningJob()

        assertEquals(listOf("command backup.sh --all close=true"), endActions.commands)
        assertEquals(emptyList(), endActions.performed)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    @Test
    fun theScriptRunsAtTheEndOfAnAutoUploaderRun() {
        fs.file("/scripts/after.sh")
        fs.directory("/empty")
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/empty", TemplateId(1)))
        endActionSettings.save(EndActionSettings(scriptPath = "/scripts/after.sh"))

        control.startAutoUploader(caller, StartAutoUploader(EndAction.RUN_SCRIPT)).orFail()

        assertEquals(listOf("script /scripts/after.sh close=false"), endActions.commands)
    }

    /** DEC I6: a command that cannot start is logged; the run has ended anyway. */
    @Test
    fun aFailingCommandIsLogged() {
        endActions.failing = "cannot start"
        endActionSettings.save(EndActionSettings(commandLine = "backup.sh"))

        control.startQueue(caller, StartQueue(EndAction.RUN_COMMAND)).orFail()

        assertEquals(listOf("WARNING End action RUN_COMMAND failed: cannot start"), log.entries)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** analysis/05 3.2: the dialog lists the programs sorted by name, with their description. */
    @Test
    fun theProgramsAreListedByName() {
        processes.start(3, "zoom", "Zoom Meetings")
        processes.start(1, "Audacity", "Audio editor")
        processes.start(2, "obs", "OBS Studio")

        val programs = control.programs(caller).orFail()

        assertEquals(listOf("1 Audacity Audio editor", "2 obs OBS Studio", "3 zoom Zoom Meetings"), programs.map { "${it.pid} ${it.name} ${it.description}" })
    }

    /** SC18, analysis/05 3.2: the end action waits until the chosen programs have ended. */
    @Test
    fun theEndActionWaitsForTheChosenPrograms() {
        processes.start(7, "obs")
        processes.start(8, "zoom")
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(7, 8))).orFail()

        uploadTheRunningJob()
        val afterTheUpload = endActions.performed.toList()
        processes.end(7)
        val afterTheFirstProgram = endActions.performed.toList()
        processes.end(8)

        assertEquals(listOf(emptyList(), emptyList(), listOf(EndAction.CLOSE_PROGRAM)), listOf(afterTheUpload, afterTheFirstProgram, endActions.performed))
    }

    /** DEC Q208, U6: a change replaces the programs; dropped ones are no longer watched, new ones are. */
    @Test
    fun aChangeReplacesTheProgramsToWaitFor() {
        processes.start(7, "obs")
        processes.start(8, "zoom")
        processes.start(9, "vlc")
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(7, 8))).orFail()

        control.changeEndAction(caller, ChangeEndAction(EndAction.CLOSE_PROGRAM, programs = setOf(8, 9))).orFail()
        val watched = processes.watched
        uploadTheRunningJob()
        processes.end(8)
        val afterZoom = endActions.performed.toList()
        processes.end(9)

        assertEquals(setOf(8L, 9L), watched)
        assertEquals(listOf(emptyList(), listOf(EndAction.CLOSE_PROGRAM)), listOf(afterZoom, endActions.performed))
    }

    /** DEC U6: a change checks the end again: dropping the last program the run waits for ends it. */
    @Test
    fun droppingTheLastProgramEndsAFinishedRun() {
        processes.start(7, "obs")
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(7))).orFail()
        uploadTheRunningJob()

        control.changeEndAction(caller, ChangeEndAction(EndAction.CLOSE_PROGRAM)).orFail()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** analysis/05 3.2 (AllProcessesCompleted): a chosen program that has ended already does not hold the end. */
    @Test
    fun aProgramThatHasEndedAlreadyDoesNotHoldTheEnd() {
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(9))).orFail()

        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** DEC Q14, analysis/05 3.2: by process id, so a program that restarts has a new id and is not waited for. */
    @Test
    fun aRestartedProgramIsNotWaitedFor() {
        processes.start(7, "obs")
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(7))).orFail()

        processes.end(7)
        processes.start(17, "obs")
        uploadTheRunningJob()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** A stopped run watches no program any more. */
    @Test
    fun stoppingEndsTheWatchingOfThePrograms() {
        processes.start(7, "obs")
        queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM, programs = setOf(7))).orFail()

        control.stop(caller).orFail()

        assertEquals(emptySet(), processes.watched)
    }

    /** DEC Q47e: the running job finishes, the next one does not start, and no end action runs. */
    @Test
    fun finishThenStopLetsTheRunningJobFinishAndStartsNoOther() {
        queued("/videos/a.mp4")
        val next = queued("/videos/b.mp4")
        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        val finishing = control.finishThenStop(caller).orFail()
        uploadTheRunningJob()

        assertEquals(RunStatus(RunState.FINISHING), finishing)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
        assertEquals(listOf("/videos/a.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
        assertEquals(setOf("/videos/a.mp4"), uploads.requests.map { it.videoFile }.toSet())
        assertEquals(JobState.NOT_STARTED, queue.find(next.id)?.state)
        assertEquals(emptyList(), endActions.performed)
    }

    /** DEC Q47e: while the job finishes, the AutoUploader no longer watches and no program is waited for. */
    @Test
    fun finishThenStopEndsTheWatchingAtOnce() {
        processes.start(7, "obs")
        directory("/a", TestAccounts.A.id, TemplateId(1))
        control.startAutoUploader(caller, StartAutoUploader(EndAction.CLOSE_PROGRAM, programs = setOf(7))).orFail()

        control.finishThenStop(caller).orFail()

        assertEquals(emptySet(), changes.watched)
        assertEquals(emptySet(), processes.watched)
        assertEquals(RunStatus(RunState.FINISHING), control.status(caller).orFail())
    }

    /** DEC Q47e, spec/05: a job waiting for the quota does not run; it is interrupted and resumes in the next run. */
    @Test
    fun finishThenStopInterruptsAJobWaitingForTheQuota() {
        val waiting = queued("/videos/a.mp4")
        queued("/videos/b.mp4", TestAccounts.B.id)
        control.startQueue(caller, StartQueue()).orFail()
        uploads.finish(StepOutcome.QuotaExceeded)

        control.finishThenStop(caller).orFail()
        uploadTheRunningJob()

        assertEquals(JobState.INTERRUPTED, queue.find(waiting.id)?.state)
        assertEquals(RunStatus(RunState.STOPPED), control.status(caller).orFail())
    }

    /** analysis/05 3.3, DEC Q47g: an active directory whose template schedules, with its suggestion in the future. */
    @Test
    fun theStartTimesOfAScheduledDirectoryPrefillItsFutureSuggestion() {
        val lp = directory("/lp", TestAccounts.A.id, publishing.id)
        directory("/inactive", TestAccounts.A.id, publishing.id, inactive = true)

        val startTimes = control.startTimes(caller).orFail()

        assertEquals(listOf(DirectoryStartTimes(lp.id, "/lp", true, monday, LocalDateTime.parse("2026-01-05T18:00"), TestAccounts.A.id)), startTimes)
    }

    /** DEC Q164, Q176: a directory with the empty default template or a binned one is listed without publish times. */
    @Test
    fun directoriesWithoutAUsableTemplateAreListedWithoutPublishTimes() {
        val binned = Template(TemplateId(4), TestAccounts.A.id, name = "Weg", shouldPublishAt = true, publishTimes = monday, removedAt = java.time.Instant.EPOCH)
        val empty = directory("/empty", TestAccounts.A.id, Template.EMPTY_ID)
        val inBin = directory("/bin", TestAccounts.A.id, binned.id)
        val control = RunControlService(
            autoUploader, routine, watchPaths, events, queue, endActions, scheduler, clock, processes, InMemoryTemplateRepository(binned),
            endActionSettings, fs, log,
        )

        val startTimes = control.startTimes(caller).orFail()

        val nextHour = LocalDateTime.parse("2026-01-01T11:00")
        assertEquals(
            listOf(DirectoryStartTimes(empty.id, "/empty", false, emptyList(), nextHour, TestAccounts.A.id), DirectoryStartTimes(inBin.id, "/bin", false, emptyList(), nextHour, TestAccounts.A.id)),
            startTimes,
        )
    }

    /** analysis/05 3.3: a suggestion in the past or never set prefills the next full hour (clock 10:00); DEC Q187: rows carry their account. */
    @Test
    fun aPastOrMissingSuggestionPrefillsTheNextFullHour() {
        val past = Template(TemplateId(4), TestAccounts.A.id, name = "Old", shouldPublishAt = true, publishTimes = monday, nextUploadSuggestion = LocalDateTime.parse("2025-12-01T18:00"))
        val templates = InMemoryTemplateRepository(Template(TemplateId(1), TestAccounts.A.id, name = "A"), past)
        val plain = directory("/plain", TestAccounts.A.id, TemplateId(1))
        val old = directory("/old", TestAccounts.B.id, past.id)
        val control = RunControlService(autoUploader, routine, watchPaths, events, queue, endActions, scheduler, clock, processes, templates, endActionSettings, fs, log)

        val startTimes = control.startTimes(caller).orFail()

        val nextHour = LocalDateTime.parse("2026-01-01T11:00")
        assertEquals(
            listOf(DirectoryStartTimes(plain.id, "/plain", false, emptyList(), nextHour, TestAccounts.A.id), DirectoryStartTimes(old.id, "/old", true, monday, nextHour, TestAccounts.B.id)),
            startTimes,
        )
    }

    /** DEC Q48: a job whose file is missing fails at its turn and so does not hold back the end. */
    @Test
    fun aJobWhoseFileIsMissingDoesNotHoldBackTheEnd() {
        queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/gone.mp4"))

        control.startQueue(caller, StartQueue(EndAction.CLOSE_PROGRAM)).orFail()

        assertEquals(listOf(EndAction.CLOSE_PROGRAM), endActions.performed)
    }

    /** Lets every step of the running job succeed. */
    private fun uploadTheRunningJob() {
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        while (uploads.running != null) uploads.finish(StepOutcome.Succeeded())
    }

    /** A watched directory holding one video "v.mp4". */
    private fun directory(path: String, account: AccountId, template: TemplateId, inactive: Boolean = false): WatchPath {
        fs.directory(path)
        fs.file("$path/v.mp4")
        return watchPaths.add(WatchPath.newWithDefaults(account, path, template).copy(inactive = inactive))
    }









































    private fun queued(path: String, account: AccountId = TestAccounts.A.id): QueueEntry {
        fs.directory(path.substringBeforeLast('/'))
        fs.file(path)
        return queue.add(QueueEntry(account, TemplateId(1), path))
    }
}
