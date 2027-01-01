package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.tray.AppTray
import ink.stroh.stfuok.tray.CloseBehaviour
import ink.stroh.stfuok.tray.TrayEntry
import java.nio.file.Path

/**
 * The app around its main window (DEC X8, Q271 a, KB4 P3, P4): the tray icon from the start, where the system has a
 * tray ([supported]) and "Kein Tray-Symbol sichtbar" is off; a click on it [show]s the window. Closing the window hides
 * it while the icon is there (the [hint] the first time), else it asks between the background and quitting. [quit] is
 * "Beenden" (asks while uploads run, as "Datei > Beenden"); it never asks the background question.
 */
class MainShell(
    private val tray: AppTray,
    private val entries: () -> List<TrayEntry>,
    private val tooltip: () -> String,
    private val supported: () -> Boolean,
    private val show: () -> Unit,
    private val hide: () -> Unit,
    private val quit: () -> Unit,
    folder: Path,
    hint: () -> String,
    question: () -> String,
    tell: (String) -> Unit,
    ask: (String) -> CloseBehaviour.Choice,
) {
    /** The icon is there; only touched on one thread (the JavaFX thread in the app, AC2c P4). */
    private var installed = false
    private val close = CloseBehaviour(folder, hint, question, { installed }, tell, ask)

    fun start(noTray: Boolean) {
        if (!noTray) install()
    }

    /** The setting changed: the icon goes or comes at once. */
    fun trayChanged(noTray: Boolean) {
        if (noTray && installed) {
            tray.remove()
            installed = false
        } else if (!noTray && !installed) {
            install()
        }
    }

    private fun install() {
        if (supported()) installed = tray.install(tooltip(), entries, show)
    }

    fun closeRequested() = when (close.closeRequested()) {
        CloseBehaviour.Choice.BACKGROUND -> hide()
        CloseBehaviour.Choice.QUIT -> quit()
        CloseBehaviour.Choice.STAY -> Unit
    }

    /** "Beenden" of the tray menu. */
    fun quit() = quit.invoke()

    /** The app ends: the icon goes. */
    fun close() {
        if (installed) tray.remove()
        installed = false
    }
}
