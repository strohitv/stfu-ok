package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.ProcessInfo

/** Inbound port: start and stop the upload routine and the AutoUploader, end actions (ADD 8, DEC Q47). */
interface RunControlPort {
    /** Watches the active directories of every account (DEC Q47k) except those ignored this time, then uploads. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun startAutoUploader(caller: CallerContext, command: StartAutoUploader): UseCaseResult<RunStatus>

    /** Runs the upload routine without the AutoUploader. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus>

    /** Stops everything at once; running and waiting jobs become INTERRUPTED; no end action runs (analysis/05 3.1). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun stop(caller: CallerContext): UseCaseResult<RunStatus>

    /**
     * The running job finishes with its post-upload actions, then everything stops; nothing new starts and no end
     * action runs (DEC Q47e).
     */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun finishThenStop(caller: CallerContext): UseCaseResult<RunStatus>

    /** Cancels a shutdown that still waits (DEC Q47b). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun cancelEndAction(caller: CallerContext): UseCaseResult<RunStatus>

    /** The programs a run can wait for, sorted by name (analysis/05 3.2). */
    @RequiresPermission(Permission.READ)
    fun programs(caller: CallerContext): UseCaseResult<List<ProcessInfo>>

    @RequiresPermission(Permission.READ)
    fun status(caller: CallerContext): UseCaseResult<RunStatus>
}

/** The start-times dialog's choices (ADD 2, DEC Q42e) and the end action of this run. */
data class StartAutoUploader(
    val endAction: EndAction = EndAction.NOTHING,
    val ignoredThisTime: Set<WatchPathId> = emptySet(),
    val startOptions: Map<WatchPathId, StartOptions> = emptyMap(),
    val defaultStartOptions: StartOptions = StartOptions(),
    /** Process ids that must have ended before the end action runs (analysis/05 3.2, DEC Q14). */
    val programs: Set<Long> = emptySet(),
)

/** [endAction] runs when the run has ended by itself (DEC Q47d: per run, default nothing). */
data class StartQueue(val endAction: EndAction = EndAction.NOTHING, val programs: Set<Long> = emptySet())
