package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.scene.Scene
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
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
import kotlin.test.assertTrue

/**
 * BUG3a (DEC Q379 a, Q380 a, Q381 a, Q382 b): the UI Automation events a screen reader such as Narrator gets while a
 * menu of a menu bar opens. BUG3: F10 in the main window read only "Menu". A real window; the events are recorded by
 * uia/record.ps1 (PowerShell, part of Windows). The menu texts are the app's English ones (the owner's Windows).
 */
@EnabledOnOs(OS.WINDOWS)
class MenuNamesWindowsIT {
    private lateinit var stage: Stage
    private lateinit var bar: MenuBar

    /** A focus event: the focused element and its parent, each with its name and UI Automation control type. */
    data class Focus(val name: String, val type: String, val parentName: String, val parentType: String)

    @BeforeTest
    fun show() {
        FxThread.run {
            bar = MenuBar(
                Menu(
                    "File", null, MenuItem("Settings..."),
                    Menu("Mail sending", null, MenuItem("Sign in"), MenuItem("Sign out")),
                    SeparatorMenuItem(), MenuItem("Quit"),
                ),
                Menu("Channel", null, Menu("YouTube account", null, MenuItem("Sign in")), MenuItem("Open the channel")),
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

    /** Test 9. */
    @Test
    fun ourF10LeadsTheReaderToTheFirstEntryOfTheNamedMenu() {
        val events = record { openAsOurF10() }

        assertTrue(Focus("Settings...", MENU_ITEM, "File", MENU) in events, "events: $events")
    }

    /** Test 10. */
    @Test
    fun theArrowKeyRightAfterOurF10LeadsIntoTheNextNamedMenu() {
        val events = record {
            openAsOurF10()
            press(KeyCode.RIGHT)
        }

        assertTrue(events.any { it.parentName == "Channel" && it.parentType == MENU }, "events: $events")
    }

    /** Test 11: JavaFX's own F10, as in the templates window and the control program. */
    @Test
    fun downAfterJavaFxsF10LeadsIntoTheNamedMenu() {
        val events = record {
            press(KeyCode.F10)
            press(KeyCode.DOWN)
        }

        assertTrue(Focus("Settings...", MENU_ITEM, "File", MENU) in events, "events: $events")
    }

    /** Test 12. */
    @Test
    fun aSubMenuOpenedWithTheArrowKeyRightIsNamed() {
        val events = record {
            openAsOurF10()
            press(KeyCode.DOWN)
            press(KeyCode.RIGHT)
        }

        assertTrue(events.any { it.parentName == "Mail sending" && it.parentType == MENU }, "events: $events")
    }

    /** Investigation: which way of focusing the first entry after F10 reaches Windows as a focus event. */
    @Test
    fun whichTimingIsAnnounced() {
        val variants = linkedMapOf<String, () -> Unit>(
            "A down in the same pulse" to { FxThread.run { bar.menus.first().show(); down() } },
            "B down one pulse later" to { FxThread.run { bar.menus.first().show(); javafx.application.Platform.runLater { down() } } },
            "C down 150 ms later" to {
                FxThread.run { bar.menus.first().show() }
                settleMillis(150)
                FxThread.run { down() }
            },
            "D down at once, then notify the focus 150 ms later" to {
                FxThread.run { bar.menus.first().show(); down() }
                settleMillis(150)
                FxThread.run { openPopup().scene.focusOwner?.notifyAccessibleAttributeChanged(javafx.scene.AccessibleAttribute.FOCUS_NODE) }
            },
            "E down at once, then notify the focus one pulse later" to {
                FxThread.run {
                    bar.menus.first().show(); down()
                    javafx.application.Platform.runLater { openPopup().scene.focusOwner?.notifyAccessibleAttributeChanged(javafx.scene.AccessibleAttribute.FOCUS_NODE) }
                }
            },
            "F as A, then the arrow key right" to {
                FxThread.run { bar.menus.first().show(); down() }
                settle()
                press(KeyCode.RIGHT)
            },
        )
        variants.forEach { (name, action) ->
            val events = record { action(); settle() }
            println("BUG3a timing $name: $events")
            FxThread.run { bar.menus.forEach(Menu::hide) }
            settle()
        }
    }

    private fun openPopup() = javafx.stage.Window.getWindows().filterIsInstance<javafx.scene.control.ContextMenu>().last { it.isShowing }

    private fun down() {
        val node = openPopup().skin.node
        javafx.event.Event.fireEvent(node, javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false))
    }

    private fun settleMillis(millis: Long) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis)
        while (System.nanoTime() < deadline) Thread.onSpinWait()
    }

    /** What the main window's F10 does (DEC Q262 a, MainController.openFirstMenu). */
    private fun openAsOurF10() {
        FxThread.run { bar.menus.first().show() }
        waitUntil { bar.menus.first().isShowing }
        settle()
    }

    private fun press(key: KeyCode) {
        FxThread.run {
            val robot = Robot()
            robot.keyPress(key)
            robot.keyRelease(key)
        }
        settle()
    }

    /** The focus events of this process while [actions] run. */
    private fun record(actions: () -> Unit): List<Focus> {
        val script = Path.of(javaClass.getResource("/uia/record.ps1")!!.toURI()).toString()
        val process = ProcessBuilder(
            "powershell", "-NoProfile", "-NonInteractive", "-File", script,
            "-ProcId", ProcessHandle.current().pid().toString(),
        ).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader()
        val before = generateSequence { out.readLine() }.takeWhile { it != "ready" }.toList()
        check(before.none { it.isNotBlank() }) { "the recorder did not start: $before" }
        settle()
        actions()
        process.outputStream.bufferedWriter().use { it.write("stop\n") }
        val lines = out.readText().lines().filter(String::isNotBlank)
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $lines" }
        println("BUG3a events: ${lines.joinToString("\n")}")
        return lines.mapNotNull { FOCUS.find(it) }.map { Focus(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4]) }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!FxThread.run(condition) && System.nanoTime() < deadline) Thread.onSpinWait()
    }

    /**
     * UI Automation delivers its events on its own thread a moment later; nothing in the window tells when they have
     * arrived, so each step waits a fixed time (a Windows-only window test, not a core test).
     */
    private fun settle() {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(SETTLE_MILLIS)
        while (System.nanoTime() < deadline) Thread.onSpinWait()
    }

    private companion object {
        const val MENU = "ControlType.Menu"
        const val MENU_ITEM = "ControlType.MenuItem"
        const val SETTLE_MILLIS = 1000L
        val FOCUS = Regex("""^event=\S+ focus '(.*)' \((ControlType\.\w+), class [^)]*\) in '(.*)' \((ControlType\.\w+), class [^)]*\)$""")
    }
}
