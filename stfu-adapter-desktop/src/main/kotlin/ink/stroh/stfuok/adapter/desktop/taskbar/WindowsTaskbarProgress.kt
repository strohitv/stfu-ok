package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import kotlin.math.roundToInt

/** The progress of a window's taskbar button (Windows), as a seam for tests; [close] ends what it started. */
interface WindowTaskbar<W> : AutoCloseable {
    fun setValue(window: W, percent: Int)

    fun setState(window: W, state: WindowsProgressState)

    override fun close() {}
}

/**
 * Windows taskbar progress (spec/08, DEC G2): the progress of the host window's taskbar button, set on [dispatch] (one
 * thread, AC2b P3), where all state of this adapter lives. Windows turns a hidden or indeterminate bar into a
 * normal one when it gets a value, so a value is sent only while the bar is normal, paused or error, and again when
 * it becomes one of them. Until F1 [attach]es the host window, the last value and state are kept. A window can also
 * be attached by its title ([attachWindowTitled]), which [finder] turns into the shown window of that title.
 */
class WindowsTaskbarProgress<W : Any>(
    private val taskbar: WindowTaskbar<W>,
    private val finder: (String) -> W?,
    private val dispatch: (Runnable) -> Unit,
    log: System.Logger = System.getLogger(WindowsTaskbarProgress::class.java.name),
) : TaskbarProgressPort, AutoCloseable {
    private val failures = TaskbarFailures(log)
    /** Its own, so that other calls working do not log a window that is still missing again. */
    private val missingWindow = TaskbarFailures(log)
    private var window: W? = null
    /** Null until the core set something, so attaching shows nothing new. */
    private var state: WindowsProgressState? = null
    private var percent: Int? = null

    /** The host window; what was set before is shown on it. */
    fun attach(window: W) = later {
        this.window = window
        showState()
        showValue()
    }

    /**
     * The window shown with [title], found once now (AC2b P2), so a later title change does not matter. Without such a
     * window nothing is shown, which is logged once until a window is found (DEC G6); the last value and state wait for a later attach.
     */
    fun attachWindowTitled(title: String) = missingWindow.guard("window") {
        attach(finder(title) ?: throw IllegalStateException("no shown window titled \"$title\""))
    }

    override fun setProgress(value: Double) = later {
        percent = (clamped(value) * 100).roundToInt()
        showValue()
    }

    override fun setState(state: TaskbarState) = later {
        this.state = when (state) {
            TaskbarState.NONE -> WindowsProgressState.OFF
            TaskbarState.NORMAL -> WindowsProgressState.NORMAL
            TaskbarState.INDETERMINATE -> WindowsProgressState.INDETERMINATE
            TaskbarState.PAUSED -> WindowsProgressState.PAUSED
            TaskbarState.ERROR -> WindowsProgressState.ERROR
        }
        showState()
        showValue()
    }

    override fun clear() = later {
        state = WindowsProgressState.OFF
        percent = null
        showState()
    }

    /** Ends the taskbar on [dispatch], where it was started (AC2b P3), also after a failure. */
    override fun close() = later {
        failures.guard("close") { taskbar.close() }
    }

    private fun showState() {
        val window = window ?: return
        val state = state ?: return
        failures.guard("state") { taskbar.setState(window, state) }
    }

    private fun showValue() {
        val window = window ?: return
        val percent = percent ?: return
        if (state in WITH_VALUE) failures.guard("value") { taskbar.setValue(window, percent) }
    }

    private fun later(work: () -> Unit) {
        failures.guard("dispatch") { dispatch(Runnable(work)) }
    }

    private companion object {
        val WITH_VALUE = setOf(WindowsProgressState.NORMAL, WindowsProgressState.PAUSED, WindowsProgressState.ERROR)
    }
}
