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
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * BUG3a (DEC Q379 a, Q380 a): what Windows' UI Automation, and so Narrator, gets for an opened menu of a menu bar.
 * BUG3: F10 in the main window opens the first menu, and Narrator read only "Menu". A real window, asked over
 * PowerShell (System.Windows.Automation, part of Windows).
 */
@EnabledOnOs(OS.WINDOWS)
class MenuNamesWindowsIT {
    private lateinit var stage: Stage
    private lateinit var bar: MenuBar

    @BeforeTest
    fun show() {
        FxThread.run {
            val mail = Menu("Mailversand", null, MenuItem("Abmelden"))
            bar = MenuBar(
                Menu("Datei", null, MenuItem("Einstellungen..."), mail, MenuItem("Beenden")),
                Menu("Kanal", null, MenuItem("Kanal öffnen")),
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
            bar.menus.forEach(Menu::hide)
            stage.close()
        }
    }

    @Test
    fun theFirstMenuOpenedAsF10OpensItIsNamed() {
        openFirstMenu()

        assertEquals("Datei", focusedMenu("Datei"))
    }

    @Test
    fun theArrowKeyRightNamesTheNextMenu() {
        openFirstMenu()
        focusedMenu("Datei")

        press(KeyCode.RIGHT)

        assertEquals("Kanal", focusedMenu("Kanal"))
    }

    @Test
    fun escLeavesNoNamedMenuOpen() {
        openFirstMenu()
        focusedMenu("Datei")
        assertTrue("Datei" in openMenus(), "while open: ${openMenus()}")

        press(KeyCode.ESCAPE)
        waitUntil { !bar.menus.first().isShowing }

        assertFalse(openMenus().any { it == "Datei" || it == "Kanal" }, "after Esc: ${openMenus()}")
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
        println("BUG3a UI Automation, expected \"$expected\": $answer")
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
