package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** Run control (ADD 8, analysis/05 1.1, 3.1, 3.2, DEC Q47): start, stop, finish-then-stop, end actions. */
class RunControlService(private val routine: UploadRoutine) : RunControlPort {
    private var status = RunStatus(RunState.STOPPED)

    override fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus> {
        status = RunStatus(RunState.QUEUE_ONLY, command.endAction)
        routine.start()
        return UseCaseResult.Success(status)
    }

    override fun stop(caller: CallerContext): UseCaseResult<RunStatus> {
        routine.stop()
        status = RunStatus(RunState.STOPPED)
        return UseCaseResult.Success(status)
    }

    override fun status(caller: CallerContext): UseCaseResult<RunStatus> = UseCaseResult.Success(status)
}
