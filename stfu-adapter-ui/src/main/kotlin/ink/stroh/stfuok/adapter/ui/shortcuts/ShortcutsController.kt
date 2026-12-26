package ink.stroh.stfuok.adapter.ui.shortcuts

import ink.stroh.stfuok.keys.MenuKeys
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.input.KeyCombination
import java.util.Locale
import java.util.ResourceBundle

/**
 * Controller of shortcuts.fxml (KB3 part E), a Spring prototype: a tab per window of [ShortcutOverview] with a table
 * "Befehl | Taste", the keys written as in the menu (DEC Q339 a).
 */
class ShortcutsController {
    /** A command and its keys, as shown. */
    data class Row(val command: String, val keys: String)

    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var tabs: TabPane
    @FXML lateinit var closeButton: Button

    /** [serviceText] reads a text of the playlist service window's bundle (its windows are marked "@ps"). */
    fun show(locale: Locale, os: String, serviceText: (String) -> String, close: () -> Unit) {
        val names = MenuKeys(locale, os)
        fun text(key: String, playlistService: Boolean) = if (playlistService) serviceText(key) else resources.getString(key)
        tabs.tabs.setAll(
            ShortcutOverview.load().map { window ->
                val rows = window.entries.map { entry ->
                    Row(text(entry.textKey, window.playlistService), entry.keys.joinToString(", ") { names.named(KeyCombination.valueOf(it)).displayText })
                }
                Tab(text(window.titleKey, window.playlistService), table(rows))
            },
        )
        closeButton.setOnAction { close() }
    }

    private fun table(rows: List<Row>) = TableView<Row>().apply {
        columns.setAll(
            column(resources.getString("shortcuts.column.command"), 420.0) { it.command },
            column(resources.getString("shortcuts.column.keys"), 220.0) { it.keys },
        )
        items.setAll(rows)
    }

    private fun column(title: String, width: Double, value: (Row) -> String) = TableColumn<Row, String>(title).apply {
        prefWidth = width
        setCellValueFactory { ReadOnlyStringWrapper(value(it.value)) }
    }
}
