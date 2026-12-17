package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.ScanResult
import ink.stroh.stfuok.core.domain.TemplateSelection
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MarkAllAsUploaded
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.Subscription
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** The AutoUploader use cases: scanning watched directories and queueing new videos (spec/07, analysis/05). */
class AutoUploaderService(
    private val fs: FileSystemPort,
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val templates: TemplateRepository,
    private val events: EventPublisher,
    private val rules: PathRules,
    private val watchPaths: WatchPathRepository,
    private val archiveService: ArchiveService,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
    private val changes: DirectoryChangeSource,
    private val videos: VideoQueuing,
    private val settingsRepository: AutoUploaderSettingsRepository,
) : AutoUploaderPort {
    private var settings: AutoUploaderSettings = settingsRepository.load()
    private var scanner = DirectoryScanner(fs, rules, settings)
    private val selector = TemplateSelector(templates, rules)
    private val selection = TemplateSelection(rules)
    private var watched: List<WatchPath> = emptyList()

    /** The run's start options and the publish times of each directory in it (ADD 2, DEC Q42e). */
    private var run = AutoUploaderRun(emptyList())
    private val schedules = mutableMapOf<WatchPathId, PublishSchedule>()

    /** The pending readiness check of each waiting file: one per file (debouncing). */
    private val waiting = mutableMapOf<String, Waiting>()
    private val subscriptions = mutableMapOf<WatchPathId, Subscription>()

    /** The pending poll or probe of each directory. */
    private val timers = mutableMapOf<WatchPathId, ScheduledTask>()
    private val modes = linkedMapOf<WatchPathId, DirectoryMode>()
    private val scanning = mutableSetOf<WatchPathId>()
    private val scanAgain = mutableSetOf<WatchPathId>()
    private val misses = MissTracker({ settings }, clock)

    /** Changes when the routine stops, so that a scan running at that moment ends without effect (spec/07 Lifecycle). */
    private var runNumber = 0

    /** Starts watching [run]: stores it and scans its directories (DEC Q30f). */
    fun start(run: AutoUploaderRun): ScanResult {
        useStoredSettings()
        this.run = run
        watched = watchedIn(run)
        planSchedules()
        watched.forEachIndexed { i, directory -> setMode(directory, monitor(directory, stagger(i, watched.size))) }
        return initialScan(run)
    }

    /** DEC Q149, P4: each run uses the settings stored when it starts. */
    private fun useStoredSettings() {
        settings = settingsRepository.load()
        scanner = DirectoryScanner(fs, rules, settings)
    }

    /** Native watching where possible, else polling; a missing directory is unavailable (spec/07 Fallback). */
    private fun monitor(directory: WatchPath, offset: Duration = Duration.ZERO): DirectoryMode {
        if (fs.stat(directory.directory) == null) return DirectoryMode.UNAVAILABLE.also { probe(directory) }
        return when (val registration = changes.watch(directory.directory, directory.recursive, Listener(directory))) {
            is WatchRegistration.Active -> DirectoryMode.NATIVE.also {
                subscriptions[directory.id] = registration.subscription
                settings.safetyRescanInterval?.let { rescan(directory, it + offset) }
            }
            is WatchRegistration.Failed -> DirectoryMode.POLLING.also { poll(directory) }
        }
    }

    /** DEC Q31f: directory [index] of [count] waits index/count of an interval more for its first rescan. */
    private fun stagger(index: Int, count: Int): Duration =
        settings.safetyRescanInterval?.multipliedBy(index.toLong())?.dividedBy(count.toLong()) ?: Duration.ZERO

    /** Receives the native notifications of one directory. */
    private inner class Listener(private val directory: WatchPath) : DirectoryListener {
        override fun changed(change: FileChange) = fileChanged(change)

        /** spec/07: lost events are caught by one rescan of the directory right away. */
        override fun overflow() {
            scan(directory, watched, Rescan.OVERFLOW)
        }

        override fun unavailable(reason: String) = becomeUnavailable(directory)
    }

    /** spec/07 Fallback: stop watching [directory] and forget its waiting files. */
    private fun becomeUnavailable(directory: WatchPath) {
        subscriptions.remove(directory.id)?.cancel()
        waiting.filterValues { it.directory == directory.id }.keys.forEach { drop(it) }
        setMode(directory, DirectoryMode.UNAVAILABLE)
        probe(directory)
    }

    /** DEC Q31d: checks every polling interval whether [directory] is back, then retries native watching. */
    private fun probe(directory: WatchPath) {
        after(directory, settings.pollingInterval) {
            if (fs.stat(directory.directory) == null) return@after probe(directory)
            val mode = monitor(directory)
            setMode(directory, mode)
            if (mode == DirectoryMode.NATIVE) scan(directory, watched)
        }
    }

    /** Logs and announces every mode change (spec/07, DEC Q31e). */
    private fun setMode(directory: WatchPath, mode: DirectoryMode) {
        if (modes.put(directory.id, mode) == mode) return
        LOG.log(System.Logger.Level.INFO, "Directory {0} is now {1}", directory.directory, mode)
        events.publish(EventType.DIRECTORY_MODE_CHANGED, "watchPath:${directory.id.value}", directory.accountId, mapOf("mode" to mode.name))
    }

    private class Waiting(val directory: WatchPathId, val task: ScheduledTask)

    /** The current mode of each directory of the run (DEC Q31e). */
    fun directoryModes(): Map<WatchPathId, DirectoryMode> = modes.toMap()

    override fun directoryModes(caller: CallerContext): UseCaseResult<Map<WatchPathId, DirectoryMode>> = UseCaseResult.Success(directoryModes())

    /** How many files each directory's safety rescans found that no event reported (spec/07 Diagnostics). */
    fun missCounts(): Map<WatchPathId, Int> = misses.counts()

    /**
     * The system woke up from sleep, when native watching may have missed events (spec/07, DEC Q31g). The JDK has no
     * reliable signal; the adapter detects a jump of the wall clock between scheduler ticks and calls this.
     */
    fun systemResumed() {
        watched.filter { modes[it.id] == DirectoryMode.NATIVE }.forEach { scan(it, watched, Rescan.SAFETY) }
    }

    /** Ends the run (DEC Q30f); full run control follows with C13. */
    fun stop() {
        runNumber++
        watched = emptyList()
        subscriptions.values.forEach { it.cancel() }
        subscriptions.clear()
        timers.values.forEach { it.cancel() }
        timers.clear()
        modes.clear()
        waiting.values.forEach { it.task.cancel() }
        waiting.clear()
    }

    /** Handles a change the file watcher reports during a run (spec/07). */
    fun fileChanged(change: FileChange) {
        val path = when (change) {
            is FileChange.Created -> change.path
            is FileChange.Deleted -> return drop(change.path)
            is FileChange.Moved -> change.to.also { drop(change.from) }
            // A waiting file's next check sees the change; a queued or archived one stays as it is (DEC Q30g).
            is FileChange.Modified -> return
        }
        if (path in waiting) return
        val file = fs.stat(path) ?: return
        val directory = selection.closest(file.path, watched.filter { scanner.accepts(file, it) }) ?: return
        await(file, directory, watched)
    }

    /** Scans every directory of the run when the upload routine starts (spec/07, analysis/05 1.1). */
    fun initialScan(run: AutoUploaderRun): ScanResult {
        val watched = watchedIn(run)
        return watched.map { scan(it, watched) }.fold(ScanResult(0, 0)) { a, b -> ScanResult(a.found + b.found, a.queued + b.queued) }
    }

    /**
     * The one guard for all scans (spec/07, DEC Q31f): a directory is never scanned twice at the same time; requests
     * that come in during a scan lead to one follow-up scan.
     */
    private fun scan(directory: WatchPath, watched: List<WatchPath>, rescan: Rescan? = null): ScanResult {
        if (!scanning.add(directory.id)) {
            scanAgain += directory.id
            return ScanResult(0, 0)
        }
        try {
            var result = scanOnce(directory, watched, rescan)
            while (scanAgain.remove(directory.id)) {
                val again = scanOnce(directory, watched, rescan)
                result = ScanResult(result.found + again.found, result.queued + again.queued)
            }
            return result
        } finally {
            scanning -= directory.id
        }
    }

    /** The one scan routine (spec/07): queues the ready files of [directory] and waits for the others. */
    private fun scanOnce(directory: WatchPath, watched: List<WatchPath>, rescan: Rescan?): ScanResult {
        val run = runNumber
        val files = scanner.scan(directory)
        if (run != runNumber) return ScanResult(files.size, 0)
        val known = knownVideoFiles(files.map { it.path })
        var queued = 0
        for (file in files) {
            if (file.path in known || file.path in waiting) continue
            if (rescan != null) missed(directory, file, rescan)
            if (isStable(file) && fs.canOpenForWriting(file.path)) {
                enqueue(file.path, directory, watched)
                queued++
            } else {
                await(file, directory, watched)
            }
        }
        return ScanResult(files.size, queued)
    }

    /** Runs [task] for [directory] after [delay]; each directory has one timer (poll, probe or rescan), a new one replaces the old. */
    private fun after(directory: WatchPath, delay: Duration, task: () -> Unit) {
        timers.remove(directory.id)?.cancel()
        timers[directory.id] = scheduler.schedule(delay, task)
    }

    /** spec/07 Safety rescan: scans a natively watched directory again after [delay], then every interval. */
    private fun rescan(directory: WatchPath, delay: Duration) {
        after(directory, delay) {
            scan(directory, watched, Rescan.SAFETY)
            when {
                directory.id !in modes -> Unit // the routine stopped during the scan
                fs.stat(directory.directory) == null -> becomeUnavailable(directory)
                modes[directory.id] == DirectoryMode.NATIVE -> rescan(directory, settings.safetyRescanInterval!!)
            }
        }
    }

    /**
     * spec/07 Diagnostics: a file a rescan found but no event reported. After an overflow the source already said
     * that events were lost, so those misses are only counted and never switch to polling (DEC Q32 b).
     */
    private fun missed(directory: WatchPath, file: FileEntry, rescan: Rescan) {
        LOG.log(System.Logger.Level.WARNING, "{0} rescan of {1} found {2}, which no event reported", rescan.label, directory.directory, file.name)
        if (rescan == Rescan.OVERFLOW) return misses.count(directory.id)
        if (misses.record(directory.id) && modes[directory.id] == DirectoryMode.NATIVE) {
            subscriptions.remove(directory.id)?.cancel()
            setMode(directory, DirectoryMode.POLLING)
            poll(directory)
        }
    }

    /** Scans a directory without native watching every polling interval (spec/07 Fallback). */
    private fun poll(directory: WatchPath) {
        after(directory, settings.pollingInterval) {
            if (fs.stat(directory.directory) == null) return@after becomeUnavailable(directory)
            scan(directory, watched)
            poll(directory)
        }
    }

    private fun drop(path: String) {
        waiting.remove(path)?.task?.cancel()
    }

    private fun watchedIn(run: AutoUploaderRun) = run.directories.filter { !it.inactive && it.id !in run.ignoredThisTime }

    /** DEC Q30b: unchanged for the whole stability period already when first seen. */
    private fun isStable(file: FileEntry) =
        Duration.between(file.lastModified, clock.instant()) >= settings.stabilityPeriod

    /**
     * Checks again after the stability period; a changed size or modification time starts the wait anew, and a
     * file that cannot be opened for writing is checked again (spec/07, DEC Q30c). A file queued or archived
     * meanwhile is not queued again (QL12).
     */
    private fun await(seen: FileEntry, directory: WatchPath, watched: List<WatchPath>) {
        waiting[seen.path] = Waiting(directory.id, scheduler.schedule(settings.stabilityPeriod) {
            waiting -= seen.path
            val now = fs.stat(seen.path) ?: return@schedule
            val unchanged = now.size == seen.size && now.lastModified == seen.lastModified
            when {
                !unchanged || !fs.canOpenForWriting(now.path) -> await(now, directory, watched)
                now.path !in knownVideoFiles(listOf(now.path)) -> enqueue(now.path, directory, watched)
            }
        })
    }

    private fun enqueue(path: String, directory: WatchPath, watched: List<WatchPath>) {
        val selected = selector.select(path, watched, directory.accountId)
        val schedule = schedules[directory.id]
        val private = run.startOptionsOf(directory.id).uploadPrivate
        val template = if (private) selected.copy(privacy = Privacy.PRIVATE) else selected
        videos.add(template, path, schedule?.next(), directory)
        schedule?.let { templates.saveNextUploadSuggestion(directory.templateId, it.suggestion()) }
        detected(directory, path)
    }

    /** The directory that found the file remembers it (DEC Q159, T2), unless it was removed during the run. */
    private fun detected(directory: WatchPath, path: String) {
        if (watchPaths.find(directory.id) == null) return
        watchPaths.saveLastDetected(directory.id, DetectedFile(path, clock.instant()))
        events.publish(EventType.WATCH_PATH_CHANGED, "watchPath:${directory.id.value}", directory.accountId, mapOf("directory" to directory.directory))
    }

    /**
     * One calculator per directory and run, created at the start from its own template (analysis/06 2.2, 2.6):
     * only for a publishing template without the private override; it starts at the run's start date, else the
     * suggestion, else the next full hour (DEC Q42g). Queuing saves the advanced suggestion (SC11 a).
     */
    private fun planSchedules() {
        schedules.clear()
        val nextFullHour = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).plusHours(1)
        for (directory in watched) {
            // DEC Q176: a template in the recycle bin gives no publish times.
            val template = templates.find(directory.templateId)?.takeIf { it.removedAt == null } ?: continue
            val options = run.startOptionsOf(directory.id)
            if (!template.publishes || options.uploadPrivate) continue
            val start = options.startDate ?: template.nextUploadSuggestion ?: nextFullHour
            schedules[directory.id] = PublishSchedule(template.publishTimes, start, options.startIndex, clock)
        }
    }

    /** Also for inactive directories and without readiness check: these files exist already (DEC Q29h). */
    override fun markAllAsUploaded(caller: CallerContext, command: MarkAllAsUploaded): UseCaseResult<List<ArchiveEntryView>> {
        val directory = watchPaths.find(command.watchPathId)
            ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, command.watchPathId.value)
        // DEC P4: the ignore list stored now, not the one of the running run.
        val paths = DirectoryScanner(fs, rules, settingsRepository.load()).scan(directory).map { it.path }
        val queued = queue.findVideoFiles(paths, rules.caseSensitive)
        return archiveService.add(caller, AddToArchive(directory.accountId, paths - queued))
    }

    /** Paths already in the queue or the archive (QL12), one lookup each (DEC Q29i), with the OS case rule (DEC Q26). */
    private fun knownVideoFiles(paths: List<String>): Set<String> =
        queue.findVideoFiles(paths, rules.caseSensitive) + archive.findVideoFiles(paths, rules.caseSensitive)

    private companion object {
        val LOG: System.Logger = System.getLogger(AutoUploaderService::class.java.name)
    }
}

/** Why a directory is scanned again: the timer or a resume (SAFETY), or an overflow signal of the source (OVERFLOW). */
private enum class Rescan(val label: String) {
    SAFETY("Safety"),
    OVERFLOW("Overflow"),
}
