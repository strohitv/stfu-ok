package ink.stroh.stfuok.adapter.ui.shortcuts

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.control.TabPane
import javafx.scene.control.TableView
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** KB3 part E: the overview "Tastenkürzel". */
class ShortcutsDialogsTest {
    private val stages = mutableListOf<Stage>()

    private fun dialogs(language: String) = UiMessages.load(UiLanguage(language), UiMessages.BASE_NAME).let { messages ->
        ShortcutsDialogs(FxmlViews(messages) { ShortcutsController() }, messages, os = "Linux", stages = { Stage().also { stages += it } })
    }

    /** The tabs' titles and the rows ("command | keys") of the tab with [title]. */
    private fun shown(language: String, title: String): Pair<List<String>, List<String>> = FxThread.run {
        dialogs(language).open(null)
        val tabs = stages.last().scene.lookup("#tabs") as TabPane
        val tab = tabs.tabs.single { it.text == title }
        @Suppress("UNCHECKED_CAST")
        val table = tab.content as TableView<ShortcutsController.Row>
        (tabs.tabs.map { it.text } to table.items.map { "${it.command} | ${it.keys}" }).also { stages.last().hide() }
    }

    /** Test 43: every window of the list with its commands and keys; the keys written as in the menu. */
    @Test
    fun theOverviewShowsEveryWindowWithItsKeys() {
        val (titles, main) = shown("de", "Hauptfenster")
        val (_, service) = shown("de", "STFU-OK Playlistservice")
        val (_, english) = shown("en", "Main window")

        assertEquals(ShortcutOverview.load().size, titles.size)
        assertEquals(listOf("Alle Fenster", "Hauptfenster", "Videos in die Warteschlange einreihen"), titles.take(3))
        assertTrue("Einstellungen... | Strg+E" in main && "Aktionen | Enter" in main && "Aus der Liste entfernen | Entf" in main, "$main")
        assertTrue("Erneut verbinden | Strg+G" in service && "Aktualisieren | Strg+R, F5" in service, "$service")
        assertTrue("Settings... | Ctrl+E" in english, "$english")
    }

    /** BUG6 test 5 (DEC "Answers to the BUG6 questions", Q404): "Tastenkürzel" blocks the main window. */
    @Test
    fun theOverviewIsModalOverItsOwner() {
        val (owner, shown) = FxThread.run {
            val owner = Stage().apply { show() }
            dialogs("de").open(owner)
            val stage = stages.single()
            (owner to listOf(stage.owner, stage.modality)).also { stage.hide(); owner.hide() }
        }

        assertEquals(listOf(owner, javafx.stage.Modality.WINDOW_MODAL), shown)
    }

    /** Test 45: Enter and Esc "Schließen", Strg+PageDown / Strg+PageUp its tabs. */
    @Test
    fun theKeysOfTheOverview() {
        val steps = FxThread.run {
            dialogs("de").open(null)
            val stage = stages.single()
            val tabs = stage.scene.lookup("#tabs") as TabPane
            ink.stroh.stfuok.keys.KeyProbe.run {
                val moved = fired(stage.scene, shortcut(javafx.scene.input.KeyCode.PAGE_DOWN)) + tabs.selectionModel.selectedItem.text +
                    fired(stage.scene, shortcut(javafx.scene.input.KeyCode.PAGE_UP)) + tabs.selectionModel.selectedItem.text
                moved + fired(stage.scene, key(javafx.scene.input.KeyCode.ENTER), key(javafx.scene.input.KeyCode.ESCAPE))
            }.also { stage.hide() }
        }

        assertEquals(listOf("-", "Hauptfenster", "-", "Alle Fenster", "closeButton", "closeButton"), steps)
    }

    /** BUG5 test 8 (BUG5a P1, P3): at 200 % the overview was taller than the screen, its title bar out of reach. */
    @Test
    fun theOverviewOpensInsideTheUsableArea() {
        val area = javafx.geometry.Rectangle2D(0.0, 0.0, 640.0, 512.0)
        val windows = javafx.collections.FXCollections.observableArrayList<javafx.stage.Window>()
        val bounds = FxThread.run {
            ink.stroh.stfuok.keys.FitToScreen.install(windows) { area }
            val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
            ShortcutsDialogs(FxmlViews(messages) { ShortcutsController() }, messages, os = "Linux", stages = { Stage().also { windows += it } })
                .open(null)
            val stage = windows.last() as Stage
            listOf(stage.x, stage.y, stage.width, stage.height).also { stage.hide() }
        }

        assertTrue(bounds[0] >= 0.0 && bounds[1] >= 0.0 && bounds[2] <= 640.0 && bounds[3] <= 512.0, "$bounds")
    }
}
