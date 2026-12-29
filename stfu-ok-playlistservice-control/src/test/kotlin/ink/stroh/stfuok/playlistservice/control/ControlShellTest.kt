package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X8: the tray icon comes with the program; closing the window keeps it in the tray, "Beenden" ends it. */
class ControlShellTest {
    @TempDir
    lateinit var folder: Path

    private val calls = mutableListOf<String>()
    private val host = object : WindowHost {
        override fun show() { calls += "show" }
        override fun toFront() { calls += "toFront" }
        override fun hide() { calls += "hide" }
    }
    private var trayInstalls = true
    private val tray = object : ink.stroh.stfuok.tray.AppTray {
        override fun install(tooltip: String, menu: () -> List<ink.stroh.stfuok.tray.TrayEntry>, onOpen: () -> Unit): Boolean {
            calls += "tray $tooltip"
            return trayInstalls
        }
        override fun refreshMenu() {}
        override fun remove() { calls += "tray removed" }
    }
    private val texts = ControlTexts(Locale.GERMAN)

    private fun shell(choice: ink.stroh.stfuok.tray.CloseBehaviour.Choice = ink.stroh.stfuok.tray.CloseBehaviour.Choice.QUIT, trayVisible: Boolean = true) = ControlShell(
        host, tray, TrayMenu(TrayMenu.Actions({}, {}, {}, {}, {})), texts, { true },
        ink.stroh.stfuok.tray.CloseBehaviour(folder, { texts.text("close.hint") }, { texts.text("close.question") }, { trayVisible }, { calls += "told" }) { choice },
    ) { calls += "quit" }

    @Test
    fun theTrayIconIsShownAndClosingTheWindowKeepsTheProgramThere() {
        val shell = shell()
        shell.start(hidden = false)
        shell.closeRequested()

        assertEquals(listOf("tray STFU-OK Playlistservice", "show", "toFront", "told", "hide"), calls)
    }

    /** PS11 test 8 (P7): closing the window, in the background or quitting, and "Beenden" never stop the service. */
    @Test
    fun closingTheWindowAndBeendenNeverStopTheService() {
        val stops = mutableListOf<String>()
        fun stopping(trayVisible: Boolean, choice: ink.stroh.stfuok.tray.CloseBehaviour.Choice) = ControlShell(
            host, tray, TrayMenu(TrayMenu.Actions({}, {}, { stops += "stop" }, {}, {})), texts, { true },
            ink.stroh.stfuok.tray.CloseBehaviour(folder, { texts.text("close.hint") }, { texts.text("close.question") }, { trayVisible }, {}) { choice },
        ) { calls += "quit" }

        stopping(true, ink.stroh.stfuok.tray.CloseBehaviour.Choice.QUIT).apply { start(hidden = false); closeRequested() }
        stopping(false, ink.stroh.stfuok.tray.CloseBehaviour.Choice.QUIT).apply { start(hidden = false); closeRequested() }
        stopping(true, ink.stroh.stfuok.tray.CloseBehaviour.Choice.QUIT).apply { start(hidden = false); quitProgram() }

        assertEquals(emptyList(), stops)
        assertEquals(2, calls.count { it == "quit" })
    }

    @Test
    fun startedHiddenTheWindowStaysClosedAndQuittingRemovesTheTrayIcon() {
        val shell = shell(trayVisible = false)
        shell.start(hidden = true)
        shell.closeRequested()

        assertEquals(listOf("tray STFU-OK Playlistservice", "tray removed", "quit"), calls)
    }

    /** BUG1a P7: no icon could be shown (no host, no AWT tray), so closing asks, as the shell's tray answer says. */
    @Test
    fun withoutATrayIconClosingTheWindowAsks() {
        trayInstalls = false
        lateinit var shell: ControlShell
        val close = ink.stroh.stfuok.tray.CloseBehaviour(folder, { "hint" }, { "question" }, { shell.trayShown }, { calls += "told" }) {
            calls += "asked"
            ink.stroh.stfuok.tray.CloseBehaviour.Choice.BACKGROUND
        }
        shell = ControlShell(host, tray, TrayMenu(TrayMenu.Actions({}, {}, {}, {}, {})), texts, { true }, close) { calls += "quit" }

        shell.start(hidden = true)
        shell.closeRequested()

        assertEquals(listOf("tray STFU-OK Playlistservice", "asked", "hide"), calls)
    }
}
