package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.awt.Taskbar
import java.awt.Window
import java.util.concurrent.ExecutorService

/**
 * The app's taskbar progress (spec/08, DEC G1-G5): the adapter for [choice], made once at startup. The launcher signal
 * goes out on [executor] for "application://[desktopFile]"; the AWT adapters work on the event thread. [close] ends
 * the executor and the bus connection with the app.
 */
class SystemTaskbarProgress(
    val choice: TaskbarChoice<LauncherSession>,
    desktopFile: String,
    private val executor: ExecutorService,
) : TaskbarProgressPort, AutoCloseable {
    private val session = (choice as? TaskbarChoice.Launcher)?.session
    private val window = if (choice == TaskbarChoice.Window) WindowsTaskbarProgress(AwtWindowTaskbar(Taskbar.getTaskbar()), { null }) else null

    private val adapter: TaskbarProgressPort = when (choice) {
        TaskbarChoice.Window -> window!!
        TaskbarChoice.Dock -> MacTaskbarProgress(AwtDockTaskbar(Taskbar.getTaskbar()))
        is TaskbarChoice.Launcher -> UnityTaskbarProgress(choice.session.signals, desktopFile, executor)
        is TaskbarChoice.None -> NoOpTaskbarProgress
    }

    /** F1: the Swing host window, whose taskbar button shows the progress on Windows; elsewhere nothing happens. */
    fun attach(host: Window) {
        window?.attach(host)
    }

    override fun setProgress(value: Double) = adapter.setProgress(value)

    override fun setState(state: TaskbarState) = adapter.setState(state)

    override fun clear() = adapter.clear()

    override fun close() {
        executor.shutdown()
        try {
            executor.awaitTermination(END_WAIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
        } finally {
            session?.close()
        }
    }

    private companion object {
        const val END_WAIT_SECONDS = 2L
    }
}
