package ink.stroh.stfuok.keys

import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.scene.AccessibleAttribute
import javafx.scene.Scene
import javafx.scene.control.CheckBox
import javafx.scene.control.TableColumn
import javafx.scene.control.TableRow
import javafx.scene.control.TableView
import javafx.scene.layout.VBox
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * BUG6 test 6 (DEC "Answers to the BUG6 questions", Q405 a): Tab can give the focus to the check box inside a tick
 * cell, so the check box is named like its cell: by the texts of its row.
 */
class RowNamedCheckBoxCellTest {
    private class Program(val name: String, val description: String) {
        val chosen = SimpleBooleanProperty(false)
    }

    private fun table() = TableView<Program>().apply {
        columns += TableColumn<Program, Boolean>("Gewählt").apply {
            setCellValueFactory { it.value.chosen }
            setCellFactory { RowNamedCheckBoxCell() }
        }
        columns += TableColumn<Program, String>("Name").apply { setCellValueFactory { SimpleStringProperty(it.value.name) } }
        columns += TableColumn<Program, String>("Beschreibung").apply { setCellValueFactory { SimpleStringProperty(it.value.description) } }
        items += listOf(Program("obs", "OBS Studio"), Program("vlc", "VLC"))
        AccessibleViews.prepare(VBox(this))
        Scene(VBox(this), 400.0, 200.0).root.apply { applyCss(); layout() }
    }

    /** The check boxes of the rows with a program, in the rows' order. */
    private fun TableView<Program>.boxes(): List<CheckBox> =
        lookupAll(".table-row-cell").filterIsInstance<TableRow<*>>().filter { it.index in items.indices }.sortedBy { it.index }
            .map { row -> row.lookup(".check-box") as CheckBox }

    @Test
    fun theCheckBoxOfATickIsReadByItsRow() {
        val names = FxThread.run { table().boxes().map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) } }

        assertEquals(listOf("obs, OBS Studio", "vlc, VLC"), names)
    }

    @Test
    fun theCheckBoxOfARowThatBecameEmptyHasNoName() {
        val name = FxThread.run {
            val table = table()
            val box = table.boxes().last()
            table.items.removeLast()
            table.scene.root.apply { applyCss(); layout() }
            box.queryAccessibleAttribute(AccessibleAttribute.TEXT)
        }

        assertEquals(null, name)
    }
}
