package ink.stroh.stfuok.adapter.desktop.taskbar

import java.awt.Taskbar

/** Which adapter shows the taskbar progress on this system (spec/08, DEC G5); [S] is the session bus connection. */
sealed interface TaskbarChoice<out S> {
    /** Windows: the progress of the host window's taskbar button. */
    data object Window : TaskbarChoice<Nothing>

    /** macOS: the dock icon progress. */
    data object Dock : TaskbarChoice<Nothing>

    /** Linux: the Unity launcher entry signal on the session bus. */
    data class Launcher<S>(val session: S) : TaskbarChoice<S>

    /** Nothing is shown; [reason] is logged once. */
    data class None(val reason: String) : TaskbarChoice<Nothing>

    companion object {
        /**
         * Decides once at startup. Outside the desktop run mode and in a headless JVM nothing is shown, and neither
         * AWT ([supports]) nor the bus ([openBus]) is touched. Windows needs the window progress, macOS the dock
         * progress; every other system (Linux) uses the launcher signal when there is a session bus (java.awt.Taskbar
         * works there only under Unity with libunity, DEC G4). Logs the choice to [log].
         */
        fun <S> choose(
            osName: String,
            desktopMode: Boolean,
            headless: Boolean,
            supports: (Taskbar.Feature) -> Boolean,
            openBus: () -> Result<S>,
            log: System.Logger,
        ): TaskbarChoice<S> {
            val os = osName.lowercase()
            val choice = try {
                when {
                    !desktopMode -> None("not the desktop run mode")
                    headless -> None("headless JVM")
                    os.startsWith("windows") ->
                        if (supports(Taskbar.Feature.PROGRESS_VALUE_WINDOW) && supports(Taskbar.Feature.PROGRESS_STATE_WINDOW)) Window
                        else None("the taskbar has no window progress")
                    os.startsWith("mac") -> if (supports(Taskbar.Feature.PROGRESS_VALUE)) Dock else None("the dock has no progress")
                    else -> openBus().fold({ Launcher(it) }, { None("no session bus: ${it.message}") })
                }
            } catch (e: Exception) {
                None("the taskbar cannot be asked: ${e.message}")
            }
            val text = when (choice) {
                Window -> "Taskbar progress on the window's taskbar button"
                Dock -> "Taskbar progress on the dock icon"
                is Launcher -> "Taskbar progress through the Unity launcher entry on the session bus"
                is None -> "Taskbar progress is off: ${choice.reason}"
            }
            log.log(System.Logger.Level.INFO, "{0}", text)
            return choice
        }
    }
}
