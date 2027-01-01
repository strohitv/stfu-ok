package ink.stroh.stfuok.adapter.ui.templatebin

import javafx.beans.binding.Bindings
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView

/** The view template-bin.fxml (DEC Q237): the rows of the [TemplateBinModel] and its buttons. */
class TemplateBinController {
    @FXML lateinit var table: TableView<BinRow>
    @FXML lateinit var nameColumn: TableColumn<BinRow, String>
    @FXML lateinit var removedColumn: TableColumn<BinRow, String>
    @FXML lateinit var restoreButton: Button
    @FXML lateinit var deleteButton: Button
    @FXML lateinit var emptyButton: Button
    @FXML lateinit var closeButton: Button

    /** Shows the model; "Schließen" calls [close]. */
    fun show(model: TemplateBinModel, close: () -> Unit) {
        table.items = model.rows
        nameColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.name) }
        removedColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.removed) }
        val nothingSelected = table.selectionModel.selectedIndexProperty().lessThan(0)
        restoreButton.disableProperty().bind(nothingSelected)
        deleteButton.disableProperty().bind(nothingSelected)
        emptyButton.disableProperty().bind(Bindings.isEmpty(model.rows))
        restoreButton.setOnAction { model.restore(table.selectionModel.selectedIndex) }
        deleteButton.setOnAction { model.deleteForever(table.selectionModel.selectedIndex) }
        emptyButton.setOnAction { model.emptyBin() }
        closeButton.setOnAction { close() }
    }
}
