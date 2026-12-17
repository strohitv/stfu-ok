package ink.stroh.stfuok.adapter.ui.run

import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.control.cell.CheckBoxTableCell

/** The view processes.fxml (old W10): the rows of the [ProcessesModel] with their ticks. */
class ProcessesController {
    @FXML lateinit var table: TableView<ProcessRow>
    @FXML lateinit var chosenColumn: TableColumn<ProcessRow, Boolean>
    @FXML lateinit var nameColumn: TableColumn<ProcessRow, String>
    @FXML lateinit var descriptionColumn: TableColumn<ProcessRow, String>
    @FXML lateinit var refreshButton: Button
    @FXML lateinit var confirmButton: Button
    @FXML lateinit var cancelButton: Button

    /** Shows the model's rows; "Aktualisieren" reads again, "Bestätigen" and "Abbrechen" call [confirm] and [cancel]. */
    fun show(model: ProcessesModel, confirm: () -> Unit, cancel: () -> Unit) {
        table.items = model.rows
        chosenColumn.setCellValueFactory { it.value.chosen }
        chosenColumn.setCellFactory(CheckBoxTableCell.forTableColumn(chosenColumn))
        nameColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.name) }
        descriptionColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.description) }
        refreshButton.setOnAction { model.refresh() }
        confirmButton.setOnAction { confirm() }
        cancelButton.setOnAction { cancel() }
    }
}
