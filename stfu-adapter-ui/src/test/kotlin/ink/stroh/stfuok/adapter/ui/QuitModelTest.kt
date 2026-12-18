package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.adapter.ui.run.RecordingRunControl
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Datei" > "Beenden" (old W1 MainForm.cs:524-540, U48, DEC Q226): asks while the queue uploads. */
class QuitModelTest {
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val runs = RecordingRunControl { where == "core" }
    private val model = QuitModel(runs, marking("core"), marking("fx"))
    private val steps = mutableListOf<String>()

    private fun quit(answer: Boolean) = model.quit(ask = { steps += "ask $where"; answer }, exit = { steps += "exit $where" })

    @Test
    fun quittingAsksOnlyWhileTheQueueUploads() {
        quit(answer = false)
        for (state in listOf(RunState.QUEUE_ONLY, RunState.AUTO_UPLOADER, RunState.FINISHING)) {
            runs.status = RunStatus(state)
            quit(answer = false)
        }
        runs.status = RunStatus(RunState.WATCHING)
        quit(answer = false)
        runs.status = RunStatus(RunState.QUEUE_ONLY)
        quit(answer = true)

        assertEquals(listOf("exit fx", "ask fx", "ask fx", "ask fx", "exit fx", "ask fx", "exit fx"), steps)
    }
}
