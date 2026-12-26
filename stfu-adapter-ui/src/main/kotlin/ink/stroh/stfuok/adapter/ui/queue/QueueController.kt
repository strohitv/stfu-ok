package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.ListView
import javafx.stage.Window

/**
 * Controller of the queue view (DEC Q144), a Spring prototype: hands the ListView the list model's items and the
 * upload item cells, starts following the queue and stops when the view leaves its scene. A refused action is shown
 * through [showError], by default a dialog.
 */
class QueueController(
    private val model: QueueListModel,
    private val messages: UiMessages,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("queue.error.title")
            headerText = null
        }.show()
    },
    private val editDetails: (Window?, Long) -> Unit = { _, _ -> },
) {
    @FXML
    lateinit var list: ListView<UploadItemViewModel>

    /** The run controls above the list (fx:include "runControl"); the main window's menu uses them (KB2 P4). */
    @FXML
    lateinit var runControlController: ink.stroh.stfuok.adapter.ui.run.RunControlController

    @FXML
    fun initialize() {
        list.items = model.items
        list.setCellFactory { UploadItemCell(messages.bundle, model::loadThumbnail, model::act, model::skip) }
        model.onError = showError
        model.onEditDetails = { editDetails(list.scene?.window, it) }
        list.sceneProperty().addListener { _, _, scene -> if (scene == null) model.stop() }
        model.start()
    }
}
