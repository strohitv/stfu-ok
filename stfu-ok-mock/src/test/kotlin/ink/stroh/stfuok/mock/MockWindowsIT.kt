package ink.stroh.stfuok.mock

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.testkit.FakeReleaseSource
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.TestMethodOrder
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * CS7b tests 1 and 2 (P2): the mock starts with its windows (JavaFX headless), signs the test channel in, and every
 * window of the big Windows check opens from its menu entry with its title. CS7's first run had no signed-in channel,
 * so most of these windows could not be opened.
 */
@SpringBootTest(classes = [StfuOkMockApplication::class], properties = ["stfuok.ui.enabled=true"])
@Import(MockWindowsIT.NoNetwork::class)
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class MockWindowsIT {
    companion object {
        /** BUG6 P1: the notes from the start are closed once, by the first test that needs the signed-in channel. */
        private var startNotesClosed = false
    }

    /** No update check against GitHub in a test. */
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

    private fun menuBar(): MenuBar = waitFor("main window") {
        Window.getWindows().filterIsInstance<Stage>().firstNotNullOfOrNull { it.scene?.lookup("#menuBar") as? MenuBar }
    }

    private fun entries(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) listOf(it) + entries(it.items) else listOf(it) }

    /** JavaFX thread only. */
    private fun MenuBar.item(id: String): MenuItem = entries(menus).single { it.id == id }

    /** JavaFX thread only. */
    private fun MenuBar.itemNamed(key: String): MenuItem = entries(menus).single { it.text == messages.text(key) }

    /**
     * The main window's menu bar, once the test channel is signed in (its entries are enabled then). BUG6 P1: the notes
     * from the start block the main window; as a user must, they are closed first.
     */
    private fun signedIn(): MenuBar {
        val bar = menuBar()
        if (!startNotesClosed) {
            val title = messages.text("releaseNotes.window.title") + MockTitles.SUFFIX
            val notes = waitFor("notes at start") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }
            FxThread.run { notes.hide() }
            startNotesClosed = true
        }
        waitFor("signed-in test channel") { bar.takeIf { !it.item("templatesItem").isDisable } }
        return bar
    }

    /**
     * BUG6 test 4 (DEC "Answers to the BUG6 questions"): the notes the mock shows at start are modal over the main
     * window. First, while they still show.
     */
    @Test
    @Order(1)
    fun theNotesAtStartAreModalOverTheMainWindow() {
        val bar = menuBar()
        val title = messages.text("releaseNotes.window.title") + MockTitles.SUFFIX
        val notes = waitFor("notes at start") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }

        val shown = FxThread.run { listOf(notes.owner === bar.scene.window, notes.modality) }

        assertEquals(listOf(true, Modality.WINDOW_MODAL), shown)
    }

    /** CS7b test 1: the windows that need a signed-in channel can be opened. */
    @Test
    fun theTestChannelIsSignedInAndItsEntriesAreEnabled() {
        val bar = signedIn()

        val disabled = FxThread.run {
            (listOf("templatesItem", "templateBinItem", "pathsItem", "playlistsItem").map { bar.item(it) } + bar.itemNamed("menu.manage.playlistService"))
                .filter { it.isDisable }.map { it.text }
        }

        assertEquals(emptyList(), disabled)
    }

    /** CS7b test 2: each window of the check opens from its menu entry, with its title (and the mock's mark). */
    @Test
    fun eachWindowOpensFromItsMenuEntryWithItsTitle() {
        val bar = signedIn()
        val windows = FxThread.run {
            listOf(
                "W2" to (bar.item("settingsItem") to "settings.title"),
                "W3" to (bar.item("templatesItem") to "templates.window.title"),
                "W4" to (bar.item("templateBinItem") to "templateBin.window.title"),
                "W5" to (bar.item("pathsItem") to "paths.dialog.title"),
                "W6" to (bar.item("addVideosItem") to "addVideos.window.title"),
                "W8" to (bar.item("startTimesItem") to "startTimes.window.title"),
                "W9" to (bar.item("programsItem") to "processes.window.title"),
                "W10" to (bar.item("playlistsItem") to "playlists.window.title"),
                "W12" to (bar.itemNamed("menu.help.shortcuts") to "shortcuts.title"),
                "W12b" to (bar.itemNamed("menu.help.releaseNotes") to "releaseNotes.window.title"),
                "W13" to (bar.itemNamed("menu.manage.playlistService") to "playlistService.window.title"),
            )
        }

        val opened = windows.map { (window, entry) ->
            val (item, title) = entry
            val expected = messages.text(title) + MockTitles.SUFFIX
            FxThread.run { item.fire() }
            val stage = waitFor("$window \"$expected\"") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == expected } }
            FxThread.run { stage.hide() }
            "$window ${stage.title}"
        }

        assertEquals(windows.map { (window, entry) -> "$window ${messages.text(entry.second)}${MockTitles.SUFFIX}" }, opened)
    }
}
