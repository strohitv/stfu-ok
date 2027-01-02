package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.keys.AccessibleViews
import ink.stroh.stfuok.keys.FirstMenu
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
import javafx.stage.Window
import javafx.stage.WindowEvent
import javafx.scene.AccessibleAttribute
import javafx.scene.Node
import javafx.scene.control.ContextMenu
import javafx.scene.input.KeyEvent
import javafx.collections.ListChangeListener
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentLinkedQueue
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
            installTimeline(root)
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

    /** What the main window's F10 does (DEC Q262 a, Q382 b, MainController.openFirstMenu). */
    private fun openAsOurF10() {
        FxThread.run { FirstMenu.open(bar) }
        waitUntil { bar.menus.first().isShowing }
        settle()
    }

    private fun press(key: KeyCode) {
        // The robot's keys go to the window that has the focus; another test's window may still hold it (CI run
        // 52638145576: the arrow key right reached nothing).
        FxThread.run {
            stage.toFront()
            stage.requestFocus()
        }
        waitUntil { stage.isFocused }
        check(FxThread.run { stage.isFocused }) { "the test window has no focus, so the robot's $key would go elsewhere" }
        log("robot $key, stage focused ${FxThread.run { stage.isFocused }}")
        val retry = System.getenv("SPIKE_RETRY") == "1"
        for (attempt in 1..3) {
            val seen = keysSeen.get()
            FxThread.run {
                val robot = Robot()
                robot.keyPress(key)
                robot.keyRelease(key)
            }
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
            while (keysSeen.get() == seen && System.nanoTime() < deadline) Thread.onSpinWait()
            val arrived = keysSeen.get() != seen
            log("robot $key attempt $attempt arrived $arrived")
            if (arrived || !retry) break
            FxThread.run {
                stage.toFront()
                stage.requestFocus()
            }
            waitUntil { stage.isFocused }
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
        before.filter { it.startsWith("start: ") }.forEach { log("recorder $it") }
        check(before.none { it.isNotBlank() && !it.startsWith("start: ") }) { "the recorder did not start: $before" }
        settle()
        actions()
        process.outputStream.bufferedWriter().use { it.write("stop\n") }
        val lines = out.readText().lines().filter(String::isNotBlank)
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $lines" }
        println("BUG3a events: ${lines.joinToString("\n")}")
        log("end: showing ${FxThread.run { bar.menus.filter { it.isShowing }.map { it.text } }}")
        println("BUG8 javafx: ${generateSequence { timeline.poll() }.joinToString("\n")}")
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

    // SPIKE BUG8 (throw-away branch, never merged): JavaFX's side of each step, on the same clock as record.ps1.
    private fun log(text: String) {
        timeline.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + " " + text)
    }

    private fun describe(node: Node?): String =
        if (node == null) "<null>" else "${node.javaClass.simpleName}/${node.accessibleRole}/'${node.queryAccessibleAttribute(AccessibleAttribute.TEXT)}'"

    private fun installTimeline(root: Node) {
        val leadIn = System.getenv("SPIKE_LEAD_IN")?.toDouble() ?: 150.0
        AccessibleViews.leadInLater = { step ->
            log("lead-in scheduled ($leadIn ms)")
            javafx.animation.PauseTransition(javafx.util.Duration.millis(leadIn)).apply {
                setOnFinished {
                    log("lead-in runs")
                    step.run()
                    log("lead-in done")
                }
            }.play()
        }
        root.sceneProperty().addListener { _, _, scene ->
            scene?.addEventFilter(KeyEvent.KEY_PRESSED) { keysSeen.incrementAndGet(); log("stage key ${it.code}") }
            scene?.focusOwnerProperty()?.addListener { _, _, n -> log("stage focus owner ${describe(n)}") }
            scene?.windowProperty()?.addListener { _, _, w -> w?.focusedProperty()?.addListener { _, _, f -> log("stage focused $f") } }
        }
        Window.getWindows().addListener(ListChangeListener { change ->
            while (change.next()) change.addedSubList.filterIsInstance<ContextMenu>().forEach { popup ->
                if (popup.properties.put("spike", true) == null) {
                    fun name() = popup.items.firstOrNull()?.parentMenu?.text
                    popup.addEventFilter(KeyEvent.KEY_PRESSED) { keysSeen.incrementAndGet(); log("popup ${name()} key ${it.code}") }
                    popup.addEventHandler(WindowEvent.WINDOW_SHOWING) { log("popup ${name()} showing") }
                    popup.addEventHandler(WindowEvent.WINDOW_SHOWN) { log("popup ${name()} shown") }
                    popup.addEventHandler(WindowEvent.WINDOW_HIDDEN) { log("popup ${name()} hidden") }
                    popup.sceneProperty().addListener { _, _, sc -> sc?.focusOwnerProperty()?.addListener { _, _, n -> log("popup ${name()} focus owner ${describe(n)}") } }
                    popup.scene?.focusOwnerProperty()?.addListener { _, _, n -> log("popup ${name()} focus owner ${describe(n)}") }
                }
            }
        })
    }

    private companion object {
        const val MENU = "ControlType.Menu"
        const val MENU_ITEM = "ControlType.MenuItem"
        const val SETTLE_MILLIS = 1000L
        val timeline = ConcurrentLinkedQueue<String>()
        val keysSeen = java.util.concurrent.atomic.AtomicInteger()
        val FOCUS = Regex("""^event=\S+ focus '(.*)' \((ControlType\.\w+), class [^)]*\) in '(.*)' \((ControlType\.\w+), class [^)]*\)$""")
    }
}
