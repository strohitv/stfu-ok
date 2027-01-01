package ink.stroh.stfuok.mock

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.testkit.FakeReleaseSource
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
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
 * reaches UI Automation (and so a screen reader) with its title, and the control with the focus has a name; after one
 * Tab, the control that then has the focus has a name too (BUG6 P4). Runs in
 * its own failsafe run with real windows (not JavaFX's headless platform): the Windows CI step "windows smoke".
 */
@EnabledOnOs(OS.WINDOWS)
@SpringBootTest(classes = [StfuOkMockApplication::class], properties = ["stfuok.ui.enabled=true"])
@Import(MockWindowsSmokeIT.NoNetwork::class)
class MockWindowsSmokeIT {
    companion object {
        /** BUG6 P1: the notes from the start are closed once, by the first test that runs. */
        private var startNotesClosed = false
    }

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

    /** The main window's menu bar, once the test channel is signed in and the notes from the start are closed. */
    private fun menuBar(): MenuBar {
        val bar = waitFor("main window") {
            Window.getWindows().filterIsInstance<Stage>().firstNotNullOfOrNull { it.scene?.lookup("#menuBar") as? MenuBar }
        }
        closeStartNotes()
        return waitFor("signed-in test channel") { bar.takeIf { !it.item("templatesItem").isDisable } }
    }

    /**
     * BUG6 P1: the mock shows "Neue Funktionen" at start, modal over the main window; as a user must, the test closes
     * it first (once), so that a window opened from the menu is the only one with its title.
     */
    private fun closeStartNotes() {
        if (startNotesClosed) return
        val title = messages.text("releaseNotes.window.title") + MockTitles.SUFFIX
        val notes = waitFor("notes at start") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }
        FxThread.run { notes.hide() }
        startNotesClosed = true
    }

    /** JavaFX thread only: the focus owner of [stage], for a failure message. */
    private fun owner(stage: Stage): String? =
        stage.scene.focusOwner?.let { "${it.javaClass.simpleName}#${it.id}(${it.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT)})" }

    /** Opens the window of [item] titled by [key] and brings it to the front. */
    private fun open(item: MenuItem, key: String): Stage {
        val title = messages.text(key) + MockTitles.SUFFIX
        FxThread.run { item.fire() }
        val stage = waitFor("window \"$title\"") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }
        FxThread.run {
            stage.toFront()
            stage.requestFocus()
        }
        return stage
    }

    /** JavaFX thread only: whether [node] shows (it and every parent visible) and can be reached by Tab. */
    private fun tabStop(node: javafx.scene.Node): Boolean =
        node.isFocusTraversable && !node.isDisabled && generateSequence(node) { it.parent }.all { it.isVisible }

    /**
     * BUG6 P4: one Tab in [stage] moves JavaFX's focus (where it has more than one Tab stop), and UI Automation then
     * reports a named control other than [before] (name and type: a tick's check box has its row's name; asked again
     * for up to 10 s, it hears of the change a little later); null, or what is missing.
     */
    private fun tabGap(stage: Stage, title: String, before: Map<String, String>): String? {
        val (from, to, stops) = FxThread.run {
            val from = stage.scene.focusOwner
            from?.let { javafx.event.Event.fireEvent(it, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, false, false, false, false)) }
            Triple(from, stage.scene.focusOwner, stage.scene.root.lookupAll("*").count(::tabStop))
        }
        if (stops < 2) return null
        if (from == null || from === to) return "$title: Tab did not move JavaFX's focus (${FxThread.run { owner(stage) }})"
        fun same(seen: Map<String, String>) = seen["focused"] == before["focused"] && seen["type"] == before["type"]
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        var seen = focused(title)
        while (same(seen) && System.nanoTime() < deadline) seen = focused(title)
        val fxFocus = FxThread.run { owner(stage) }
        return when {
            same(seen) -> "$title: after Tab UI Automation still reports \"${before["focused"]}\" (${before["type"]}); JavaFX focus $fxFocus"
            seen["focused"].isNullOrBlank() -> "$title: after Tab the focused control (${seen["type"]}) has no name; JavaFX focus $fxFocus"
            else -> null
        }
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
            val fxFocus = FxThread.run { owner(stage) }
            println("CS7b smoke $title: $seen")
            val gap = when {
                seen["window"] != title -> "$title: the window in front is \"${seen["window"]}\""
                seen["focused"].isNullOrBlank() ->
                    "$title: the focused control (${seen["type"]}) has no name; parent ${seen["parent"]}, children " +
                        "[${seen["children"]}], JavaFX focus $fxFocus"
                else -> tabGap(stage, title, seen)
            }
            FxThread.run { stage.hide() }
            gap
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
        val title = messages.text(key) + MockTitles.SUFFIX
        // UI Automation says when the window is in front.
        val front = focused(title)
        check(front["window"] == title) { "the window in front is \"${front["window"]}\"" }
        val browser = FxThread.run { button("releaseNotes.openInBrowser") }
        val (before, after) = FxThread.run {
            val close = button("releaseNotes.close")
            close.requestFocus()
            val before = owner(stage)
            javafx.event.Event.fireEvent(close, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, true, false, false, false))
            before to stage.scene.focusOwner
        }
        check(after === browser) { "Shift+Tab from $before went to $after" }
        // UI Automation hears of the new focus a little later: ask again for up to 10 s.
        val expected = messages.text("releaseNotes.openInBrowser")
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        var seen = focused(title)
        while (seen["focused"] != expected && System.nanoTime() < deadline) seen = focused(title)
        FxThread.run { stage.hide() }

        assertEquals(expected, seen["focused"], "$seen; Shift+Tab from $before")
    }
}
