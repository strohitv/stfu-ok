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
}
