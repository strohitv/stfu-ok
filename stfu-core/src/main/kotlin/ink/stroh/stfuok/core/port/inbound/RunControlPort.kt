package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.RunStatus

/** Inbound port: start and stop the upload routine and the AutoUploader, end actions (ADD 8, DEC Q47). */
interface RunControlPort {
    /** Runs the upload routine without the AutoUploader. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus>

    /** Stops everything at once; running and waiting jobs become INTERRUPTED; no end action runs (analysis/05 3.1). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun stop(caller: CallerContext): UseCaseResult<RunStatus>

    @RequiresPermission(Permission.READ)
    fun status(caller: CallerContext): UseCaseResult<RunStatus>
}

/** [endAction] runs when the run has ended by itself (DEC Q47d: per run, default nothing). */
data class StartQueue(val endAction: EndAction = EndAction.NOTHING)
