package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.components.VideoDetailsEditor
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.control.SelectionMode
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/** The view add-videos.fxml (old W3): the rows of the [AddVideosModel], its buttons and the details editor. */
class AddVideosController {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var list: ListView<DraftRow>
    @FXML lateinit var buttonColumn: VBox
    @FXML lateinit var addButton: Button
    @FXML lateinit var upButton: Button
    @FXML lateinit var downButton: Button
    @FXML lateinit var removeButton: Button
    @FXML lateinit var clearButton: Button
    @FXML lateinit var templateButton: Button
    @FXML lateinit var editorBox: StackPane
    @FXML lateinit var busyText: Label
    @FXML lateinit var confirmButton: Button
    @FXML lateinit var cancelButton: Button

    /** The details editor, made with this view's bundle. */
    lateinit var editor: VideoDetailsEditor
        private set

    @FXML fun initialize() {
        editor = VideoDetailsEditor(resources)
        editorBox.children.setAll(editor)
        list.selectionModel.selectionMode = SelectionMode.MULTIPLE
        list.setCellFactory { object : ListCell<DraftRow>() {
            override fun updateItem(item: DraftRow?, empty: Boolean) {
                super.updateItem(item, empty)
                text = if (empty) null else item?.text
            }
        } }
    }

    /**
     * Shows the [model]; "+" asks [chooseFiles] for files, "T" asks [chooseTemplate] for a template index; "Hinzufügen"
     * confirms, "Abbrechen" calls [cancel].
     */
    fun show(model: AddVideosModel, chooseFiles: () -> List<String>, chooseTemplate: ((Int) -> Unit) -> Unit, cancel: () -> Unit) {
        list.items = model.rows
        editor.bind(model.editor)
        list.selectionModel.selectedIndexProperty().addListener { _, _, index -> if (index.toInt() >= 0) model.show(index.toInt()) }
        busyText.textProperty().bind(model.busyText)
        listOf(buttonColumn, confirmButton).forEach { it.disableProperty().bind(model.busy) }
        addButton.setOnAction { chooseFiles().takeIf { it.isNotEmpty() }?.let(model::add) }
        upButton.setOnAction { model.moveUp(selected()) }
        downButton.setOnAction { model.moveDown(selected()) }
        removeButton.setOnAction { model.remove(selected()) }
        clearButton.setOnAction { model.clear() }
        templateButton.setOnAction {
            val rows = selected()
            if (rows.isNotEmpty()) chooseTemplate { model.applyTemplate(rows, it) }
        }
        confirmButton.setOnAction { model.confirm() }
        cancelButton.setOnAction { cancel() }
    }

    private fun selected(): List<Int> = list.selectionModel.selectedIndices.toList().sorted()
}
