package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.scene.Scene
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.layout.VBox
import javafx.scene.robot.Robot
import javafx.stage.Stage
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * BUG3a (DEC Q379 a, Q380 a): what Windows' UI Automation, and so Narrator, gets for an opened menu of a menu bar.
 * BUG3: F10 in the main window opens the first menu, and Narrator read only "Menu". A real window, asked over
 * PowerShell (System.Windows.Automation, part of Windows).
 */
@EnabledOnOs(OS.WINDOWS)
class MenuNamesWindowsIT {
    private lateinit var stage: Stage
    private lateinit var bar: MenuBar
    private val systemLocale = Locale.getDefault()

    /** The menu texts of the main window in German and in English (the app follows the system's language, Q241). */
    private val german = listOf("Datei", "Mailversand", "Kanal")
    private val english = listOf("File", "Mail sending", "Channel")

    private fun show(texts: List<String>, locale: Locale) {
        Locale.setDefault(locale)
        FxThread.run {
            val mail = Menu(texts[1], null, MenuItem("Abmelden"))
            bar = MenuBar(
                Menu(texts[0], null, MenuItem("Einstellungen..."), mail, MenuItem("Beenden")),
                Menu(texts[2], null, MenuItem("Kanal öffnen")),
            )
            val root = VBox(bar, TextField())
            AccessibleViews.prepare(root)
            stage = Stage().apply {
                title = "stfu-ok BUG3a"
                scene = Scene(root, 400.0, 300.0)
                show()
                toFront()
                requestFocus()
            }
        }
        waitUntil { stage.isFocused }
    }

    @AfterTest
    fun close() {
        FxThread.run {
            if (::bar.isInitialized) bar.menus.forEach(Menu::hide)
            if (::stage.isInitialized) stage.close()
        }
        Locale.setDefault(systemLocale)
    }

    @Test
    fun theFirstMenuOpenedAsF10OpensItIsNamedInGerman() = firstMenu(german, Locale.GERMANY)

    @Test
    fun theFirstMenuOpenedAsF10OpensItIsNamedInEnglish() = firstMenu(english, Locale.US)

    @Test
    fun theArrowKeyRightNamesTheNextMenuInGerman() = nextMenu(german, Locale.GERMANY)

    @Test
    fun theArrowKeyRightNamesTheNextMenuInEnglish() = nextMenu(english, Locale.US)

    @Test
    fun escLeavesNoNamedMenuOpenInEnglish() {
        show(english, Locale.US)
        openFirstMenu()
        focusedMenu("File")
        println("BUG3a UI Automation, menus while open: ${openMenus()}")

        press(KeyCode.ESCAPE)
        waitUntil { !bar.menus.first().isShowing }

        assertFalse(openMenus().any { it == "File" || it == "Channel" }, "after Esc: ${openMenus()}")
    }

    /** BUG3a investigation (Q381 a): every event a screen reader gets while our F10 opens the first menu. */
    @Test
    fun recordTheEventsWhileOurF10OpensTheFirstMenu() {
        show(english, Locale.US)
        val events = record {
            openFirstMenu()
            pause()
            press(KeyCode.RIGHT)
            pause()
            press(KeyCode.ESCAPE)
            pause()
        }
        println("BUG3a events, our F10 (menu.show()), then right, then Esc:\n" + events.joinToString("\n"))
    }

    /** BUG3a investigation (Q381 a): the same with JavaFX's own F10 (the templates window, the control program). */
    @Test
    fun recordTheEventsWhileJavaFxsF10MarksTheFirstMenu() {
        show(english, Locale.US)
        val events = record {
            press(KeyCode.F10)
            pause()
            press(KeyCode.DOWN)
            pause()
            press(KeyCode.ESCAPE)
            pause()
            press(KeyCode.ESCAPE)
            pause()
        }
        println("BUG3a events, JavaFX's F10, then down, then Esc twice:\n" + events.joinToString("\n"))
    }

    private fun record(actions: () -> Unit): List<String> {
        val script = Path.of(javaClass.getResource("/uia/record.ps1")!!.toURI()).toString()
        val process = ProcessBuilder(
            "powershell", "-NoProfile", "-NonInteractive", "-File", script,
            "-ProcId", ProcessHandle.current().pid().toString(),
        ).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader()
        val before = generateSequence { out.readLine() }.takeWhile { it != "ready" }.toList()
        println("BUG3a recorder start: $before")
        pause()
        actions()
        process.outputStream.bufferedWriter().use { it.write("stop\n") }
        val rest = out.readText()
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $rest" }
        return rest.lines().filter { it.isNotBlank() }
    }

    /** Throw-away investigation only: lets the asynchronous UI Automation events arrive. */
    private fun pause() {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1500)
        while (System.nanoTime() < deadline) Thread.onSpinWait()
    }

    private fun firstMenu(texts: List<String>, locale: Locale) {
        show(texts, locale)
        openFirstMenu()

        assertEquals(texts[0], focusedMenu(texts[0]))
    }

    private fun nextMenu(texts: List<String>, locale: Locale) {
        show(texts, locale)
        openFirstMenu()
        focusedMenu(texts[0])

        press(KeyCode.RIGHT)

        assertEquals(texts[2], focusedMenu(texts[2]))
    }

    /** As the main window's F10 does it (DEC Q262 a, MainController.openFirstMenu). */
    private fun openFirstMenu() {
        FxThread.run { bar.menus.first().show() }
        waitUntil { bar.menus.first().isShowing }
    }

    private fun press(key: KeyCode) = FxThread.run {
        val robot = Robot()
        robot.keyPress(key)
        robot.keyRelease(key)
    }

    /** The name UI Automation gives the focused element or the nearest menu above it; waits for [expected]. */
    private fun focusedMenu(expected: String): String {
        val answer = uia("focused", expected)
        println("BUG3a UI Automation (JVM ${Locale.getDefault()}), expected \"$expected\": $answer")
        return answer["name"].orEmpty()
    }

    /** The names of every element of type Menu in this process's windows. */
    private fun openMenus(): List<String> =
        uia("menus", "")["menus"].orEmpty().split('|').filter(String::isNotEmpty)

    private fun uia(mode: String, expected: String): Map<String, String> {
        val script = Path.of(javaClass.getResource("/uia/menus.ps1")!!.toURI()).toString()
        val process = ProcessBuilder(
            "powershell", "-NoProfile", "-NonInteractive", "-File", script,
            "-Mode", mode, "-Expected", expected, "-ProcId", ProcessHandle.current().pid().toString(),
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $output" }
        return output.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!FxThread.run(condition) && System.nanoTime() < deadline) Thread.onSpinWait()
    }
}
