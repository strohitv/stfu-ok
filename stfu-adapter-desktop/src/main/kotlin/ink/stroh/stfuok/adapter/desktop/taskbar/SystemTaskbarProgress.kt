package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.awt.Taskbar
import java.util.concurrent.ExecutorService

/**
 * The app's taskbar progress (spec/08, DEC G1-G5): the adapter for [choice], made once at startup. The launcher signal
 * goes out on [executor] for "application://[desktopFile]", and the Windows taskbar interface is called there too
 * (AC2b P3); the dock adapter works on the AWT event thread. [close] ends the Windows taskbar, the executor and the bus
 * connection with the app.
 */
class SystemTaskbarProgress(
    val choice: TaskbarChoice<LauncherSession>,
    desktopFile: String,
    private val executor: ExecutorService,
    log: System.Logger = System.getLogger(SystemTaskbarProgress::class.java.name),
) : TaskbarProgressPort, AutoCloseable {
    private val session = (choice as? TaskbarChoice.Launcher)?.session
    private val windowTaskbar = if (choice == TaskbarChoice.Window) NativeWindowsTaskbar() else null
    private val window = windowTaskbar?.let { WindowsTaskbarProgress(it, NativeWindowFinder::find, executor::execute, log) }

    private val adapter: TaskbarProgressPort = when (choice) {
        TaskbarChoice.Window -> window!!
        TaskbarChoice.Dock -> MacTaskbarProgress(AwtDockTaskbar(Taskbar.getTaskbar()))
        is TaskbarChoice.Launcher -> UnityTaskbarProgress(choice.session.signals, desktopFile, executor)
        is TaskbarChoice.None -> NoOpTaskbarProgress
    }

    /** The shown main window, by its [title] (AC2b P2), whose taskbar button shows the progress on Windows; elsewhere nothing happens. */
    fun attach(title: String) {
        window?.attachWindowTitled(title)
    }

    override fun setProgress(value: Double) = adapter.setProgress(value)

    override fun setState(state: TaskbarState) = adapter.setState(state)

    override fun clear() = adapter.clear()

    override fun close() {
        windowTaskbar?.let { taskbar -> runCatching { executor.execute { runCatching { taskbar.close() } } } }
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
