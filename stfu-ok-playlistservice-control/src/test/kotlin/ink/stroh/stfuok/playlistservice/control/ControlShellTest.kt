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
    private val tray = object : ControlTray {
        override fun install(tooltip: String, menu: () -> List<TrayMenu.Entry>, onOpen: () -> Unit): Boolean {
            calls += "tray $tooltip"
            return true
        }
        override fun remove() { calls += "tray removed" }
    }
    private val texts = ControlTexts(Locale.GERMAN)

    private fun shell(choice: CloseBehaviour.Choice = CloseBehaviour.Choice.QUIT, trayVisible: Boolean = true) = ControlShell(
        host, tray, TrayMenu(TrayMenu.Actions({}, {}, {}, {}, {})), texts, { true },
        CloseBehaviour(texts, folder, { trayVisible }, { calls += "told" }) { choice },
    ) { calls += "quit" }

    @Test
    fun theTrayIconIsShownAndClosingTheWindowKeepsTheProgramThere() {
        val shell = shell()
        shell.start(hidden = false)
        shell.closeRequested()

        assertEquals(listOf("tray STFU-OK Playlistservice", "show", "toFront", "told", "hide"), calls)
    }

    @Test
    fun startedHiddenTheWindowStaysClosedAndQuittingRemovesTheTrayIcon() {
        val shell = shell(trayVisible = false)
        shell.start(hidden = true)
        shell.closeRequested()

        assertEquals(listOf("tray STFU-OK Playlistservice", "tray removed", "quit"), calls)
    }
}
