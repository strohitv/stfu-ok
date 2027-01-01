package ink.stroh.stfuok.adapter.ui.archive

import javafx.beans.binding.Bindings
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.SelectionMode
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import java.util.ResourceBundle

/**
 * Controller of the tab "Videos, die nicht hochgeladen werden sollen" (old W1, DEC Q198-Q204), a Spring prototype:
 * the archive page, add through [files], move back and delete the selection; failures go to [showError] (by default a
 * warning dialog). Follows the events until the view leaves its scene.
 */
class ArchiveController(
    private val model: ArchiveListModel,
    private val files: VideoFiles = FxVideoFiles(),
    private val showError: ((String) -> Unit)? = null,
) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var notSignedIn: Label
    @FXML lateinit var table: TableView<ArchiveRow>
    @FXML lateinit var videoColumn: TableColumn<ArchiveRow, String>
    @FXML lateinit var pathColumn: TableColumn<ArchiveRow, String>
    @FXML lateinit var archivedColumn: TableColumn<ArchiveRow, String>
    @FXML lateinit var pageText: Label
    @FXML lateinit var previousButton: Button
    @FXML lateinit var nextButton: Button
    @FXML lateinit var addButton: Button
    @FXML lateinit var moveBackButton: Button
    @FXML lateinit var deleteButton: Button

    @FXML
    fun initialize() {
        table.items = model.rows
        videoColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.video) }
        pathColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.path) }
        archivedColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.archived) }
        pageText.textProperty().bind(model.pageText)
        notSignedIn.visibleProperty().bind(model.signedIn.not())
        notSignedIn.managedProperty().bind(notSignedIn.visibleProperty())
        table.selectionModel.selectionMode = SelectionMode.MULTIPLE
        val nothingSelected = Bindings.isEmpty(table.selectionModel.selectedItems)
        moveBackButton.disableProperty().bind(nothingSelected)
        deleteButton.disableProperty().bind(nothingSelected)
        moveBackButton.setOnAction { model.moveBack(selected()) }
        deleteButton.setOnAction { model.delete(selected()) }
        // KB2 P8: Del deletes the selected videos, as the button does (no question, as today).
        table.addEventHandler(KeyEvent.KEY_PRESSED) { event ->
            if (event.code == KeyCode.DELETE && !event.isShortcutDown && !event.isShiftDown && !event.isAltDown) {
                if (table.selectionModel.selectedItems.isNotEmpty()) model.delete(selected())
                event.consume()
            }
        }
        previousButton.disableProperty().bind(model.hasPrevious.not())
        nextButton.disableProperty().bind(model.hasNext.not())
        previousButton.setOnAction { model.previous() }
        nextButton.setOnAction { model.next() }
        model.onError = showError ?: ::warn
        addButton.disableProperty().bind(model.signedIn.not())
        addButton.setOnAction { addFiles() }
        table.sceneProperty().addListener { _, _, scene -> if (scene == null) model.stop() }
        model.start()
    }

    /** By default a warning dialog titled with the tab's name. */
    private fun warn(text: String) = Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
        title = resources.getString("archive.tab")
        headerText = null
    }.show()

    /** "Video hinzufügen": the chosen files go into the archive (old W1). */
    private fun addFiles() {
        val chosen = files.choose(table.scene?.window, resources.getString("archive.chooser.title"), resources.getString("archive.chooser.allFiles"))
        if (chosen.isNotEmpty()) model.add(chosen)
    }

    /** The selected rows in list order. */
    private fun selected(): List<ArchiveRow> = table.selectionModel.selectedIndices.sorted().map { table.items[it] }
}
