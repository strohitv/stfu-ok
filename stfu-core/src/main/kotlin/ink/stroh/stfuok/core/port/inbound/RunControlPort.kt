package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import java.time.LocalDateTime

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

    /** Ends the watching of the AutoUploader; a running queue goes on with its end action (DEC U3). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun stopAutoUploader(caller: CallerContext): UseCaseResult<RunStatus>

    /** Stops the upload routine; running and waiting jobs become INTERRUPTED; a watching AutoUploader goes on (DEC U3). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun stopQueue(caller: CallerContext): UseCaseResult<RunStatus>

    /**
     * The running job finishes with its post-upload actions, then everything stops; nothing new starts and no end
     * action runs (DEC Q47e).
     */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun finishThenStop(caller: CallerContext): UseCaseResult<RunStatus>

    /** Changes the end action and the programs while the queue uploads (DEC Q208, U6); still per run, not stored. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun changeEndAction(caller: CallerContext, command: ChangeEndAction): UseCaseResult<RunStatus>

    /** Cancels a shutdown that still waits (DEC Q47b). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun cancelEndAction(caller: CallerContext): UseCaseResult<RunStatus>

    /** The programs a run can wait for, sorted by name (analysis/05 3.2). */
    @RequiresPermission(Permission.READ)
    fun programs(caller: CallerContext): UseCaseResult<List<ProcessInfo>>

    /** What the start-times dialog shows for each active directory of every account (analysis/05 3.3, DEC Q47g). */
    @RequiresPermission(Permission.READ)
    fun startTimes(caller: CallerContext): UseCaseResult<List<DirectoryStartTimes>>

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
    /** False: only watch, unless the queue already runs (DEC U2). */
    val startQueue: Boolean = true,
)

/** The end action of the running run and the process ids it waits for (DEC Q208, U6). */
data class ChangeEndAction(val endAction: EndAction, val programs: Set<Long> = emptySet())

/** [endAction] runs when the run has ended by itself (DEC Q47d: per run, default nothing). */
data class StartQueue(val endAction: EndAction = EndAction.NOTHING, val programs: Set<Long> = emptySet())

/**
 * One directory in the start-times dialog: whether its template schedules (then its slots can be chosen as start
 * slot), and the start date to prefill: the template's suggestion if it lies in the future, else the next full
 * hour (analysis/05 3.3). [accountId] lets a view name the channel when several accounts have rows (DEC Q187).
 */
data class DirectoryStartTimes(
    val watchPathId: WatchPathId,
    val directory: String,
    val schedules: Boolean,
    val publishTimes: List<PublishTime>,
    val prefilledStart: LocalDateTime,
    val accountId: AccountId,
)
