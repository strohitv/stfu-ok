package ink.stroh.stfuok.mock

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.testkit.FakeReleaseSource
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * CS7b test 5 (P3, DEC Q393 c): on real Windows, each window of the big check, opened in the mock from its menu entry,
 * reaches UI Automation (and so a screen reader) with its title, and the control with the focus has a name. Runs in
 * its own failsafe run with real windows (not JavaFX's headless platform): the Windows CI step "windows smoke".
 */
@EnabledOnOs(OS.WINDOWS)
@SpringBootTest(classes = [StfuOkMockApplication::class], properties = ["stfu.ui.enabled=true"])
@Import(MockWindowsSmokeIT.NoNetwork::class)
class MockWindowsSmokeIT {
    @TestConfiguration(proxyBeanMethods = false)
    class NoNetwork {
        @Bean
        @Primary
        fun releaseSource(): ReleaseSource = FakeReleaseSource()
    }

    @Autowired
    lateinit var messages: UiMessages

    private fun <T : Any> waitFor(what: String, find: () -> T?): T {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        while (System.nanoTime() < deadline) {
            FxThread.run(find)?.let { return it }
            Thread.onSpinWait()
        }
        error("no $what within 20 s")
    }

    private fun entries(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) listOf(it) + entries(it.items) else listOf(it) }

    /** JavaFX thread only. */
    private fun MenuBar.item(id: String): MenuItem = entries(menus).single { it.id == id }

    /** JavaFX thread only. */
    private fun MenuBar.itemNamed(key: String): MenuItem = entries(menus).single { it.text == messages.text(key) }

    /** What UI Automation gets for the window in front; waits for [expected]. */
    private fun focused(expected: String): Map<String, String> {
        val script = Path.of(javaClass.getResource("/uia/focused-window.ps1")!!.toURI()).toString()
        val process = ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-File", script, "-Expected", expected)
            .redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $output" }
        return output.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    }

    /** The main window's menu bar, once the test channel is signed in. */
    private fun menuBar(): MenuBar {
        val bar = waitFor("main window") {
            Window.getWindows().filterIsInstance<Stage>().firstNotNullOfOrNull { it.scene?.lookup("#menuBar") as? MenuBar }
        }
        return waitFor("signed-in test channel") { bar.takeIf { !it.item("templatesItem").isDisable } }
    }

    private val started = System.nanoTime()

    /** BUG6 diagnostics: JavaFX's focus changes of each opened window, as "<ms since the test class started> <value>". */
    private val focusLog = mutableMapOf<String, MutableList<String>>()

    private fun ms() = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)

    /** BUG6 diagnostics, JavaFX thread only: every showing window and whether JavaFX sees it focused. */
    private fun fxWindows(): String = Window.getWindows().filter { it.isShowing }
        .joinToString { "${(it as? Stage)?.title ?: it.javaClass.simpleName}:focused=${it.isFocused}" }

    /** BUG6 diagnostics, JavaFX thread only: the focus owner of [stage]. */
    private fun owner(stage: Stage): String? =
        stage.scene.focusOwner?.let { "${it.javaClass.simpleName}(${(it as? javafx.scene.control.Labeled)?.text ?: it.id})" }

    /** Opens the window of [item] titled by [key] and brings it to the front. */
    private fun open(item: MenuItem, key: String): Stage {
        val title = messages.text(key) + MockTitles.SUFFIX
        FxThread.run { item.fire() }
        val stage = waitFor("window \"$title\"") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }
        FxThread.run {
            val log = focusLog.getOrPut(title) { mutableListOf() }
            log += "${ms()} found focused=${stage.isFocused}"
            stage.focusedProperty().addListener { _, _, now -> log += "${ms()} $now" }
            stage.toFront()
            stage.requestFocus()
        }
        return stage
    }

    /**
     * BUG6 diagnostics: presses Tab in [stage] and prints JavaFX's focus owner and what UI Automation then reports
     * (no assertion).
     */
    private fun tabDiagnosis(stage: Stage, title: String) {
        val (before, after) = FxThread.run {
            val before = owner(stage)
            stage.scene.focusOwner?.let {
                javafx.event.Event.fireEvent(it, javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", javafx.scene.input.KeyCode.TAB, false, false, false, false))
            }
            before to owner(stage)
        }
        val seen = focused(title)
        println("BUG6 $title: Tab in JavaFX $before -> $after; UI Automation then ${seen["focused"]} (${seen["type"]}); " +
            FxThread.run { "windows [${fxWindows()}]; focus log ${focusLog[title]}" })
    }

    @Test
    fun eachWindowReachesUiAutomationWithItsTitleAndANamedFocusedControl() {
        val bar = menuBar()
        val windows = FxThread.run {
            listOf(
                bar.item("settingsItem") to "settings.title",
                bar.item("templatesItem") to "templates.window.title",
                bar.item("templateBinItem") to "templateBin.window.title",
                bar.item("pathsItem") to "paths.dialog.title",
                bar.item("addVideosItem") to "addVideos.window.title",
                bar.item("startTimesItem") to "startTimes.window.title",
                bar.item("programsItem") to "processes.window.title",
                bar.item("playlistsItem") to "playlists.window.title",
                bar.itemNamed("menu.help.shortcuts") to "shortcuts.title",
                bar.itemNamed("menu.help.releaseNotes") to "releaseNotes.window.title",
                bar.itemNamed("menu.manage.playlistService") to "playlistService.window.title",
            )
        }

        val gaps = windows.mapNotNull { (item, key) ->
            val title = messages.text(key) + MockTitles.SUFFIX
            val stage = open(item, key)
            val seen = focused(title)
            val fxFocus = FxThread.run { stage.scene.focusOwner?.let { "${it.javaClass.simpleName}#${it.id}" } }
            println("CS7b smoke $title: $seen")
            tabDiagnosis(stage, title)
            FxThread.run { stage.hide() }
            when {
                seen["window"] != title -> "$title: the window in front is \"${seen["window"]}\""
                seen["focused"].isNullOrBlank() ->
                    "$title: the focused control (${seen["type"]}) has no name; parent ${seen["parent"]}, children " +
                        "[${seen["children"]}], JavaFX focus $fxFocus"
                else -> null
            }
        }

        assertEquals(emptyList(), gaps)
    }

    /**
     * AC7 test 27 (P8): Windows' UI Automation cannot read the notes (DEC Q397); Shift+Tab from "Schließen" reaches
     * "Im Browser öffnen", and UI Automation has it by its name.
     */
    @Test
    fun shiftTabInTheReleaseNotesReachesTheNamedBrowserButton() {
        val bar = menuBar()
        val key = "releaseNotes.window.title"
        val stage = open(FxThread.run { bar.itemNamed("menu.help.releaseNotes") }, key)
        fun button(text: String) = stage.scene.root.lookupAll(".button").filterIsInstance<javafx.scene.control.Button>().single { it.text == messages.text(text) }
        fun owner() = owner(stage)
        val title = messages.text(key) + MockTitles.SUFFIX
        // As the other test: UI Automation says when the window is in front (waiting for JavaFX's isFocused timed
        // out on the runner, CI runs 53019081540 and 53021275906).
        val front = focused(title)
        check(front["window"] == title) { "the window in front is \"${front["window"]}\"" }
        val browser = FxThread.run { button("releaseNotes.openInBrowser") }
        // From "Schließen" itself (the window's first focus may still be settling when it is in front).
        val (before, after) = FxThread.run {
            val close = button("releaseNotes.close")
            close.requestFocus()
            val before = owner()
            javafx.event.Event.fireEvent(close, javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", javafx.scene.input.KeyCode.TAB, true, false, false, false))
            before to stage.scene.focusOwner
        }
        check(after === browser) { "Shift+Tab from $before went to $after" }
        // UI Automation hears of the new focus a little later: ask again for up to 10 s.
        val expected = messages.text("releaseNotes.openInBrowser")
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        var seen = focused(title)
        while (seen["focused"] != expected && System.nanoTime() < deadline) seen = focused(title)
        println("BUG6 test 27 $title: UI Automation ${seen["focused"]}; JavaFX owner ${FxThread.run { owner() }}, " +
            FxThread.run { "windows [${fxWindows()}]; focus log ${focusLog[title]}" })
        FxThread.run { stage.hide() }

        assertEquals(expected, seen["focused"], "$seen; JavaFX focus from $before")
    }
}
