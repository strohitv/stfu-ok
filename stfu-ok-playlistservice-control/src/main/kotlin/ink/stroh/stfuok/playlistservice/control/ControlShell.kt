package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.tray.AppTray
import ink.stroh.stfuok.tray.CloseBehaviour

/**
 * DEC X8, Q302: the program around its window: the tray icon comes at the start, the window shows unless the program
 * was started with the login ([start] hidden); closing the window keeps the program in the background or ends it as
 * [close] decides; "Beenden" removes the icon and [quit]s.
 */
class ControlShell(
    private val host: WindowHost,
    private val tray: AppTray,
    private val menu: TrayMenu,
    private val texts: ControlTexts,
    private val localActions: () -> Boolean,
    private val close: CloseBehaviour,
    private val quit: () -> Unit,
) {
    /** Whether the tray icon could be shown (BUG1a P7); without it closing the window asks. */
    var trayShown = false
        private set

    fun start(hidden: Boolean) {
        trayShown = tray.install(texts.text("window.title"), { menu.entries(texts, localActions()) }, ::open)
        if (!hidden) open()
    }

    fun open() {
        host.show()
        host.toFront()
    }

    fun closeRequested() = when (close.closeRequested()) {
        CloseBehaviour.Choice.BACKGROUND -> host.hide()
        CloseBehaviour.Choice.QUIT -> quitProgram()
        CloseBehaviour.Choice.STAY -> Unit
    }

    fun quitProgram() {
        tray.remove()
        quit()
    }
}
