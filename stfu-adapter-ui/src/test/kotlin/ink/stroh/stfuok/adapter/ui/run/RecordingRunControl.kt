package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ChangeEndAction
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ProcessInfo

/** Records every call as text; [status] is what status gives; [refusal] refuses every command. */
class RecordingRunControl(private val inCore: () -> Boolean = { true }) : RunControlPort {
    val calls = mutableListOf<String>()
    var status = RunStatus(RunState.STOPPED)
    var refusal: UseCaseError? = null
    val running = mutableListOf<ProcessInfo>()

    private fun called(call: String): UseCaseResult<RunStatus> {
        check(inCore()) { "$call outside the core executor" }
        calls += call
        return refusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(status)
    }

    override fun status(caller: CallerContext): UseCaseResult<RunStatus> {
        check(inCore()) { "status outside the core executor" }
        return UseCaseResult.Success(status)
    }

    override fun startAutoUploader(caller: CallerContext, command: StartAutoUploader) = called(
        "startAutoUploader ${command.endAction} ${command.programs} queue=${command.startQueue} " +
            "ignored=${command.ignoredThisTime.map { it.value }} options=${command.startOptions.keys.map { it.value }}",
    )
    override fun startQueue(caller: CallerContext, command: StartQueue) = called("startQueue ${command.endAction} ${command.programs}")
    override fun stop(caller: CallerContext) = called("stop")
    override fun stopAutoUploader(caller: CallerContext) = called("stopAutoUploader")
    override fun stopQueue(caller: CallerContext) = called("stopQueue")
    override fun finishThenStop(caller: CallerContext) = called("finishThenStop")
    override fun changeEndAction(caller: CallerContext, command: ChangeEndAction) = called("changeEndAction ${command.endAction} ${command.programs}")
    override fun cancelEndAction(caller: CallerContext) = called("cancelEndAction")

    override fun programs(caller: CallerContext): UseCaseResult<List<ProcessInfo>> {
        check(inCore()) { "programs outside the core executor" }
        calls += "programs"
        return UseCaseResult.Success(running.toList())
    }

    override fun startTimes(caller: CallerContext): UseCaseResult<List<DirectoryStartTimes>> = error("unused")
}

/** The run controls' controller on fakes, for tests that load views containing it. */
fun fakeRunControlController(messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages, now: java.util.concurrent.Executor) = RunControlController(
    RunControlModel(
        ink.stroh.stfuok.adapter.ui.account.FakeAccountPort(), RecordingRunControl(), ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort(),
        ink.stroh.stfuok.adapter.ui.queue.FakeEventPort(),
        messages, java.time.ZoneOffset.UTC, now, now,
    ),
    startTimes = { _, _ -> },
    processes = { _, _, _ -> },
)
