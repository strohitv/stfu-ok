package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ChangeEndAction
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.core.port.outbound.EndCommand
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import ink.stroh.stfuok.core.port.outbound.ProcessWatch
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.Subscription
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Run control (ADD 8, analysis/05 1.1, 3.1, 3.2, DEC Q47): start, stop, finish-then-stop, end actions. */
class RunControlService(
    private val autoUploader: AutoUploaderService,
    private val routine: UploadRoutine,
    private val watchPaths: WatchPathRepository,
    private val events: EventBus,
    private val queue: QueueRepository,
    private val endActions: EndActionPort,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
    private val processes: ProcessWatcherPort,
    private val templates: TemplateRepository,
    private val endActionSettings: EndActionSettingsRepository,
    private val fs: FileSystemPort,
    private val log: System.Logger = System.getLogger(RunControlService::class.java.name),
) : RunControlPort {
    private var status = RunStatus(RunState.STOPPED)

    private var pendingShutdown: ScheduledTask? = null

    /** The command line or script of this run's end action with its close option, read at the start (DEC I3). */
    private var endCommand: Pair<EndCommand, Boolean>? = null

    /** The chosen programs that still run (analysis/05 3.2). */
    private val programWatches = mutableMapOf<Long, Subscription>()

    /** While the initial scan runs, the run cannot end (analysis/05 3.1). */
    private var starting = false

    init {
        events.subscribe(CallerContext.LOCAL_DESKTOP) { if (it.mayEndTheRun()) checkEnd() }
    }

    override fun startAutoUploader(caller: CallerContext, command: StartAutoUploader): UseCaseResult<RunStatus> {
        val directories = watchPaths.findAll()
        if (directories.none { !it.inactive && it.id !in command.ignoredThisTime }) return failure(ErrorCode.NO_ACTIVE_DIRECTORY)
        endCommand = when (val checked = endCommandFor(command.endAction)) {
            is EndCommandCheck.Missing -> return failure(checked.code)
            is EndCommandCheck.Ready -> checked.command
        }
        val withQueue = command.startQueue || status.state == RunState.QUEUE_ONLY
        change(RunStatus(if (withQueue) RunState.AUTO_UPLOADER else RunState.WATCHING, command.endAction))
        waitFor(command.programs)
        starting = true
        try {
            autoUploader.start(AutoUploaderRun(directories, command.ignoredThisTime, command.startOptions, command.defaultStartOptions))
            if (withQueue) routine.start()
        } finally {
            starting = false
        }
        checkEnd()
        return UseCaseResult.Success(status)
    }

    override fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus> {
        endCommand = when (val checked = endCommandFor(command.endAction)) {
            is EndCommandCheck.Missing -> return failure(checked.code)
            is EndCommandCheck.Ready -> checked.command
        }
        val watching = status.state == RunState.WATCHING
        change(RunStatus(if (watching) RunState.AUTO_UPLOADER else RunState.QUEUE_ONLY, command.endAction))
        waitFor(command.programs)
        routine.start()
        checkEnd()
        return UseCaseResult.Success(status)
    }

    override fun stop(caller: CallerContext): UseCaseResult<RunStatus> {
        stopEverything()
        return UseCaseResult.Success(status)
    }

    /** By process id (DEC Q14): a program that has ended already counts as ended; each end checks the run again. */
    private fun waitFor(programs: Set<Long>) {
        for (pid in programs) {
            val watch = processes.watch(pid) {
                programWatches.remove(pid)
                checkEnd()
            }
            if (watch is ProcessWatch.Watching) programWatches[pid] = watch.subscription
        }
    }

    override fun stopAutoUploader(caller: CallerContext): UseCaseResult<RunStatus> {
        when (status.state) {
            RunState.AUTO_UPLOADER -> {
                change(status.copy(state = RunState.QUEUE_ONLY))
                autoUploader.stop()
            }
            RunState.WATCHING -> stopEverything()
            else -> {}
        }
        return UseCaseResult.Success(status)
    }

    override fun stopQueue(caller: CallerContext): UseCaseResult<RunStatus> {
        when (status.state) {
            RunState.AUTO_UPLOADER -> {
                change(RunStatus(RunState.WATCHING))
                stopWatching(autoUploaderWatches = false)
                routine.stop()
            }
            RunState.QUEUE_ONLY, RunState.FINISHING -> stopEverything()
            else -> {}
        }
        return UseCaseResult.Success(status)
    }

    /** Stopped first, so the events of the stopping jobs cannot end the run a second time. */
    private fun stopEverything() {
        val watching = status.state in WATCHES
        change(RunStatus(RunState.STOPPED))
        stopWatching(watching)
        routine.stop()
    }

    /** No more programs are waited for; the AutoUploader, if it watched, stops. */
    private fun stopWatching(autoUploaderWatches: Boolean) {
        programWatches.values.forEach { it.cancel() }
        programWatches.clear()
        if (autoUploaderWatches) autoUploader.stop()
    }

    /** SC18: the run ends by itself when no job waits or runs; then its end action runs (analysis/05 3.1). */
    private fun checkEnd() {
        if (starting || status.state !in RUNNING || status.endAction == EndAction.NOTHING || programWatches.isNotEmpty()) return
        if (queue.query(QueueFilter(states = HOLDING), PageRequest(0, Int.MAX_VALUE)).items.any { it.holdsTheEnd() }) return
        val action = status.endAction
        stopEverything()
        val command = endCommand
        when {
            action == EndAction.SHUT_DOWN -> announceShutdown()
            command != null -> report(action, endActions.run(command.first, command.second))
            else -> perform(action)
        }
    }

    private sealed interface EndCommandCheck {
        data class Ready(val command: Pair<EndCommand, Boolean>?) : EndCommandCheck
        data class Missing(val code: ErrorCode) : EndCommandCheck
    }

    /** DEC Q120, I3, I4: the stored command line or script, checked at the start; null for the other actions. */
    private fun endCommandFor(action: EndAction): EndCommandCheck {
        val settings = endActionSettings.load()
        return when (action) {
            EndAction.RUN_COMMAND ->
                if (settings.commandLine.isBlank()) EndCommandCheck.Missing(ErrorCode.END_COMMAND_MISSING)
                else EndCommandCheck.Ready(EndCommand.CommandLine(settings.commandLine) to settings.closeAppWhenCommandStarts)
            EndAction.RUN_SCRIPT ->
                if (settings.scriptPath.isBlank() || fs.stat(settings.scriptPath)?.isDirectory != false) EndCommandCheck.Missing(ErrorCode.END_SCRIPT_MISSING)
                else EndCommandCheck.Ready(EndCommand.Script(settings.scriptPath) to settings.closeAppWhenScriptStarts)
            else -> EndCommandCheck.Ready(null)
        }
    }

    /** A failure is logged; the run has ended anyway (ADD 8). */
    private fun perform(action: EndAction) = report(action, endActions.perform(action))

    private fun report(action: EndAction, result: EndActionResult) {
        if (result is EndActionResult.Failed) log.log(System.Logger.Level.WARNING, "End action {0} failed: {1}", action, result.reason)
    }

    /** DEC Q47b: like the old "shutdown -s -t 60", but the wait is the app's, announced and cancellable. */
    private fun announceShutdown() {
        val dueAt = clock.instant().plus(SHUTDOWN_DELAY)
        change(RunStatus(RunState.STOPPED, EndAction.SHUT_DOWN, dueAt))
        events.publish(EventType.END_ACTION_PENDING, "run", null, mapOf("endAction" to EndAction.SHUT_DOWN.name, "dueAt" to dueAt.toString()))
        pendingShutdown = scheduler.schedule(SHUTDOWN_DELAY) {
            pendingShutdown = null
            change(RunStatus(RunState.STOPPED))
            perform(EndAction.SHUT_DOWN)
        }
    }

    /** A skipped job that has not started does not hold the end (DEC Q47c). */
    private fun QueueEntry.holdsTheEnd() = !(skipped && state in WAITING)

    /**
     * Queue changes may end the run, except those of a job that has just succeeded: it is archived first and
     * ends the run only with its completed event, after its post-upload actions (DEC Q45).
     */
    private fun Event.mayEndTheRun() = type == EventType.QUEUE_ENTRY_COMPLETED ||
        (type in QUEUE_CHANGES && data["state"] != JobState.SUCCESSFUL.name)

    override fun finishThenStop(caller: CallerContext): UseCaseResult<RunStatus> {
        if (status.state !in RUNNING) return UseCaseResult.Success(status)
        val watching = status.state == RunState.AUTO_UPLOADER
        change(RunStatus(RunState.FINISHING))
        stopWatching(watching)
        routine.finishThenStop { change(RunStatus(RunState.STOPPED)) }
        return UseCaseResult.Success(status)
    }

    override fun changeEndAction(caller: CallerContext, command: ChangeEndAction): UseCaseResult<RunStatus> {
        if (status.state !in RUNNING) return failure(ErrorCode.COMMAND_NOT_ALLOWED, "CHANGE_END_ACTION", status.state)
        endCommand = when (val checked = endCommandFor(command.endAction)) {
            is EndCommandCheck.Missing -> return failure(checked.code)
            is EndCommandCheck.Ready -> checked.command
        }
        change(status.copy(endAction = command.endAction))
        (programWatches.keys - command.programs).forEach { programWatches.remove(it)?.cancel() }
        waitFor(command.programs - programWatches.keys)
        checkEnd()
        return UseCaseResult.Success(status)
    }

    override fun cancelEndAction(caller: CallerContext): UseCaseResult<RunStatus> {
        pendingShutdown?.let {
            it.cancel()
            pendingShutdown = null
            change(RunStatus(RunState.STOPPED))
        }
        return UseCaseResult.Success(status)
    }

    override fun programs(caller: CallerContext): UseCaseResult<List<ProcessInfo>> =
        UseCaseResult.Success(processes.list().sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }))

    override fun startTimes(caller: CallerContext): UseCaseResult<List<DirectoryStartTimes>> {
        val now = LocalDateTime.now(clock)
        val nextFullHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        return UseCaseResult.Success(
            watchPaths.findAll().filter { !it.inactive }.map { directory ->
                // DEC Q164, Q176: the empty default template, a missing or a binned one schedules nothing.
                val template = templates.find(directory.templateId)?.takeIf { it.removedAt == null } ?: Template.empty(directory.accountId)
                val prefilled = template.nextUploadSuggestion?.takeIf { it.isAfter(now) } ?: nextFullHour
                DirectoryStartTimes(directory.id, directory.directory, template.publishes, template.publishTimes, prefilled, directory.accountId)
            },
        )
    }

    override fun status(caller: CallerContext): UseCaseResult<RunStatus> = UseCaseResult.Success(status)

    private companion object {
        val SHUTDOWN_DELAY: Duration = Duration.ofSeconds(60)
        val RUNNING = setOf(RunState.QUEUE_ONLY, RunState.AUTO_UPLOADER)
        val WATCHES = setOf(RunState.AUTO_UPLOADER, RunState.WATCHING)
        val QUEUE_CHANGES = setOf(EventType.QUEUE_ENTRY_ADDED, EventType.QUEUE_ENTRY_CHANGED, EventType.QUEUE_ENTRY_REMOVED)

        val WAITING = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)

        /** Jobs that wait or run (SC18); errors, cancelled and paused jobs do not hold the end (DEC Q47c). */
        val HOLDING = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED, JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)
    }

    private fun change(new: RunStatus) {
        status = new
        val data = mapOf("state" to new.state.name, "endAction" to new.endAction.name)
        events.publish(EventType.RUN_STATE_CHANGED, "run", null, data)
    }
}
