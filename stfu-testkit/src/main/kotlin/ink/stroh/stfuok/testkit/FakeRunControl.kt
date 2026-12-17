package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventPublisher
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ProcessInfo

/** A run that tests start and end by hand; each change is published as RUN_STATE_CHANGED like the real service. */
class FakeRunControl(private val events: EventPublisher) : RunControlPort {
    var state = RunState.STOPPED
        private set
    var stops = 0
        private set

    /** Called on every stop, for example to record the order of calls. */
    var onStop: () -> Unit = {}

    fun begin(state: RunState = RunState.QUEUE_ONLY) = change(state)

    /** The run ends by itself (the queue is done). */
    fun end() = change(RunState.STOPPED)

    private fun change(new: RunState) {
        state = new
        events.publish(EventType.RUN_STATE_CHANGED, "run", null, mapOf("state" to new.name, "endAction" to "NOTHING"))
    }

    override fun status(caller: CallerContext): UseCaseResult<RunStatus> = UseCaseResult.Success(RunStatus(state))

    override fun stop(caller: CallerContext): UseCaseResult<RunStatus> {
        stops++
        onStop()
        end()
        return UseCaseResult.Success(RunStatus(state))
    }

    override fun startAutoUploader(caller: CallerContext, command: StartAutoUploader): UseCaseResult<RunStatus> = notFaked()

    override fun startQueue(caller: CallerContext, command: StartQueue): UseCaseResult<RunStatus> = notFaked()

    override fun finishThenStop(caller: CallerContext): UseCaseResult<RunStatus> = notFaked()

    override fun stopAutoUploader(caller: CallerContext): UseCaseResult<RunStatus> = notFaked()

    override fun stopQueue(caller: CallerContext): UseCaseResult<RunStatus> = notFaked()

    override fun cancelEndAction(caller: CallerContext): UseCaseResult<RunStatus> = notFaked()

    override fun changeEndAction(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.ChangeEndAction): UseCaseResult<RunStatus> = notFaked()

    override fun programs(caller: CallerContext): UseCaseResult<List<ProcessInfo>> = notFaked()

    override fun startTimes(caller: CallerContext): UseCaseResult<List<DirectoryStartTimes>> = notFaked()

    private fun notFaked(): Nothing = throw UnsupportedOperationException("not part of FakeRunControl")
}
