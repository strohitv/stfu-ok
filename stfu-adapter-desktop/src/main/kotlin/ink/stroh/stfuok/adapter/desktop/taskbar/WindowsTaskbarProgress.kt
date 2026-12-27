package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.awt.EventQueue
import java.awt.Taskbar
import java.awt.Window
import kotlin.math.roundToInt

/** The window-level progress methods of java.awt.Taskbar (Windows), as a seam for tests. */
interface WindowTaskbar<W> {
    fun setValue(window: W, percent: Int)

    fun setState(window: W, state: WindowsProgressState)
}

/** java.awt.Taskbar's window progress; the JDK ignores a window that has no native peer yet. */
class AwtWindowTaskbar(private val taskbar: Taskbar) : WindowTaskbar<Window> {
    override fun setValue(window: Window, percent: Int) = taskbar.setWindowProgressValue(window, percent)

    override fun setState(window: Window, state: WindowsProgressState) = taskbar.setWindowProgressState(window, Taskbar.State.valueOf(state.name))
}

/**
 * Windows taskbar progress (spec/08, DEC G2): the progress of the host window's taskbar button, set on [dispatch] (the
 * AWT event thread), where all state of this adapter lives. Windows turns a hidden or indeterminate bar into a
 * normal one when it gets a value, so a value is sent only while the bar is normal, paused or error, and again when
 * it becomes one of them. Until F1 [attach]es the host window, the last value and state are kept.
 */
class WindowsTaskbarProgress<W : Any>(
    private val taskbar: WindowTaskbar<W>,
    private val dispatch: (Runnable) -> Unit = EventQueue::invokeLater,
) : TaskbarProgressPort {
    private val failures = TaskbarFailures(System.getLogger(WindowsTaskbarProgress::class.java.name))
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
