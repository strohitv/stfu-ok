package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.util.concurrent.Executor

/**
 * "Datei" > "Beenden" (old W1 MainForm.cs:524-540, U48, DEC Q226): while the queue uploads it asks first; "Nein"
 * keeps the app running. The run is read on [core], the question and the exit run on [fx].
 */
class QuitModel(
    private val runs: RunControlPort,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    fun quit(ask: () -> Boolean, exit: () -> Unit) = core.execute {
        val uploading = (runs.status(caller) as? UseCaseResult.Success)?.value?.state in UPLOADING
        fx.execute { if (!uploading || ask()) exit() }
    }

    private companion object {
        val UPLOADING = setOf(RunState.QUEUE_ONLY, RunState.AUTO_UPLOADER, RunState.FINISHING)
    }
}
