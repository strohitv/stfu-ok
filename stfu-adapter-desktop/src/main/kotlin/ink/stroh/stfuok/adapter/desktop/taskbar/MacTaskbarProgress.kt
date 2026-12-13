package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.awt.EventQueue
import java.awt.Taskbar
import kotlin.math.roundToInt

/** The dock progress of java.awt.Taskbar (macOS), as a seam for tests. */
interface DockTaskbar {
    /** 0..100 shows the bar, -1 hides it. */
    fun setProgress(percent: Int)

    /** Sets the dock icon to itself (JDK-8300037 workaround). */
    fun refreshIcon()
}

/** java.awt.Taskbar's dock progress. */
class AwtDockTaskbar(private val taskbar: Taskbar) : DockTaskbar {
    override fun setProgress(percent: Int) = taskbar.setProgressValue(percent)

    override fun refreshIcon() {
        taskbar.iconImage?.let { taskbar.iconImage = it }
    }
}

/**
 * macOS dock progress (spec/08, DEC G3): the dock knows only a value, no states; NONE and clear hide it, the other
 * states keep the value shown. JDK-8300037 (open): in an app started by the jpackage launcher the bar appears only
 * after the icon was set, so the icon is set again once before the first value. All work runs on [dispatch] (the AWT
 * event thread).
 */
class MacTaskbarProgress(
    private val dock: DockTaskbar,
    private val dispatch: (Runnable) -> Unit = EventQueue::invokeLater,
) : TaskbarProgressPort {
    private val failures = TaskbarFailures(System.getLogger(MacTaskbarProgress::class.java.name))
    private var visible = false
    private var percent: Int? = null
    private var iconRefreshed = false

    override fun setProgress(value: Double) = later {
        percent = (clamped(value) * 100).roundToInt()
        showValue()
    }

    override fun setState(state: TaskbarState) = later {
        visible = state != TaskbarState.NONE
        if (visible) showValue() else hide()
    }

    override fun clear() = later {
        visible = false
        percent = null
        hide()
    }

    private fun showValue() {
        val percent = percent ?: return
        if (!visible) return
        if (!iconRefreshed) failures.guard("icon") { dock.refreshIcon() }.also { iconRefreshed = true }
        failures.guard("value") { dock.setProgress(percent) }
    }

    private fun hide() = failures.guard("value") { dock.setProgress(HIDDEN) }

    private fun later(work: () -> Unit) {
        failures.guard("dispatch") { dispatch(Runnable(work)) }
    }

    private companion object {
        const val HIDDEN = -1
    }
}
