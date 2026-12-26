package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.tray.AppTray
import ink.stroh.stfuok.tray.CloseBehaviour
import ink.stroh.stfuok.tray.TrayEntry
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB4 tests 7-11 and 14, DEC X8, Q271 a: the tray icon of stfu-ok and what closing the main window does. */
class MainShellTest {
    @TempDir
    lateinit var folder: Path

    private val calls = mutableListOf<String>()
    private var supported = true
    private var refuses = false
    private var answer = CloseBehaviour.Choice.BACKGROUND
    private var onOpen: () -> Unit = {}
    private val tray = object : AppTray {
        override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean {
            calls += "install $tooltip"
            this@MainShellTest.onOpen = onOpen
            return !refuses
        }

        override fun refreshMenu() { calls += "refresh" }

        override fun remove() { calls += "remove" }
    }

    private fun shell() = MainShell(
        tray, { emptyList() }, { "STFU-OK" }, { supported },
        show = { calls += "show" }, hide = { calls += "hide" }, quit = { calls += "quit" },
        folder = folder, hint = { "läuft weiter" }, question = { "im Hintergrund?" }, tell = { calls += "told $it" },
    ) { calls += "asked $it"; answer }

    /** Test 7: the icon comes at the start; a click on it shows the window. */
    @Test
    fun theIconComesAtTheStartAndAClickShowsTheWindow() {
        shell().start(noTray = false)
        onOpen()

        assertEquals(listOf("install STFU-OK", "show"), calls)
    }

    /** Test 8: no icon without a tray or with "Kein Tray-Symbol sichtbar"; switching the setting removes or adds it at once. */
    @Test
    fun theIconFollowsTheTrayAndTheSetting() {
        supported = false
        shell().start(noTray = false)
        supported = true
        val shell = shell()
        shell.start(noTray = true)
        val none = calls.toList()
        shell.trayChanged(noTray = false)
        shell.trayChanged(noTray = true)

        assertEquals(emptyList(), none)
        assertEquals(listOf("install STFU-OK", "remove"), calls)
    }

    /** Test 9: with a visible tray, closing hides the window; the hint shows only the first time. */
    @Test
    fun withAVisibleTrayClosingHidesTheWindow() {
        val shell = shell()
        shell.start(noTray = false)
        shell.closeRequested()
        shell.closeRequested()

        assertEquals(listOf("install STFU-OK", "told läuft weiter", "hide", "hide"), calls)
    }

    /** Test 10: without a visible tray closing asks: background hides, "Beenden" quits, Esc (stay) keeps the window. */
    @Test
    fun withoutAVisibleTrayClosingAsks() {
        val shell = shell()
        shell.start(noTray = true)
        shell.closeRequested()
        answer = CloseBehaviour.Choice.QUIT
        shell.closeRequested()
        answer = CloseBehaviour.Choice.STAY
        shell.closeRequested()

        assertEquals(List(3) { "asked im Hintergrund?" }, calls.filter { it.startsWith("asked") })
        assertEquals(listOf("hide", "quit"), calls.filterNot { it.startsWith("asked") })
    }

    /** Test 11: "Beenden" (the tray's, like "Datei > Beenden") quits without the background question. */
    @Test
    fun quittingNeverAsksTheBackgroundQuestion() {
        val shell = shell()
        shell.start(noTray = true)
        shell.quit()

        assertEquals(listOf("quit"), calls)
    }

    /** Test 14: a system that refuses the icon (no tray after all, no display): closing asks. */
    @Test
    fun aRefusedIconMeansClosingAsks() {
        refuses = true
        val shell = shell()
        shell.start(noTray = false)
        shell.closeRequested()

        assertEquals(listOf("install STFU-OK", "asked im Hintergrund?", "hide"), calls)
    }
}
