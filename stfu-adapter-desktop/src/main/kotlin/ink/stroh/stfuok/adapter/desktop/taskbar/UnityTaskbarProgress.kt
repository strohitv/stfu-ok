package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.util.concurrent.Executor

/** Sends the Unity LauncherEntry Update signal (DEC G4), as a seam for tests. */
interface LauncherSignals {
    fun update(appUri: String, progress: Double, progressVisible: Boolean, urgent: Boolean)
}

/**
 * Linux launcher progress (spec/08, DEC G4): the Unity LauncherEntry Update signal for "application://[desktopFile]",
 * shown by KDE Plasma's task manager and docks such as the Ubuntu dock or Dash to Dock, ignored elsewhere. The API
 * has only a value, its visibility and "urgent": NONE and clear hide the value and end the attention, ERROR asks for
 * attention, the other states show the current value. Signals go out in order on [executor]; all state lives there.
 */
class UnityTaskbarProgress(
    private val signals: LauncherSignals,
    desktopFile: String,
    private val executor: Executor,
) : TaskbarProgressPort {
    private val appUri = "application://$desktopFile"
    private val failures = TaskbarFailures(System.getLogger(UnityTaskbarProgress::class.java.name))
    private var state: TaskbarState? = null
    private var value: Double? = null

    private val visible get() = state != null && state != TaskbarState.NONE

    override fun setProgress(value: Double) = later {
        this.value = clamped(value)
        if (visible) send()
    }

    override fun setState(state: TaskbarState) = later {
        this.state = state
        send()
    }

    override fun clear() = later {
        state = null
        value = null
        send()
    }

    private fun send() = failures.guard("signal") {
        signals.update(appUri, value ?: 0.0, visible, visible && state == TaskbarState.ERROR)
    }

    private fun later(work: () -> Unit) {
        failures.guard("executor") { executor.execute(work) }
    }
}
