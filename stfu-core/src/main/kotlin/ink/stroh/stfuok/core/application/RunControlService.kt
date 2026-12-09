package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** Run control (ADD 8, analysis/05 1.1, 3.1, 3.2, DEC Q47): start, stop, finish-then-stop, end actions. */
class RunControlService(
    private val autoUploader: AutoUploaderService,
    private val routine: UploadRoutine,
    private val watchPaths: WatchPathRepository,
    private val events: EventBus,
) : RunControlPort {
    private var status = RunStatus(RunState.STOPPED)

    override fun startAutoUploader(caller: CallerContext, command: StartAutoUploader): UseCaseResult<RunStatus> {
        val directories = watchPaths.findAll()
        if (directories.none { !it.inactive && it.id !in command.ignoredThisTime }) return failure(ErrorCode.NO_ACTIVE_DIRECTORY)
        change(RunStatus(RunState.AUTO_UPLOADER, command.endAction))
        autoUploader.start(AutoUploaderRun(directories, command.ignoredThisTime, command.startOptions, command.defaultStartOptions))
        routine.start()
        return UseCaseResult.Success(status)
    }

    override fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus> {
        change(RunStatus(RunState.QUEUE_ONLY, command.endAction))
        routine.start()
        return UseCaseResult.Success(status)
    }

    override fun stop(caller: CallerContext): UseCaseResult<RunStatus> {
        if (status.state == RunState.AUTO_UPLOADER) autoUploader.stop()
        routine.stop()
        change(RunStatus(RunState.STOPPED))
        return UseCaseResult.Success(status)
    }

    override fun status(caller: CallerContext): UseCaseResult<RunStatus> = UseCaseResult.Success(status)

    private fun change(new: RunStatus) {
        status = new
        val data = mapOf("state" to new.state.name, "endAction" to new.endAction.name)
        events.publish(EventType.RUN_STATE_CHANGED, "run", null, data)
    }
}
