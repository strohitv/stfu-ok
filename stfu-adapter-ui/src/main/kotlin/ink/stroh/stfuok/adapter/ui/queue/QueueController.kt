package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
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
        list.addEventFilter(KeyEvent.KEY_PRESSED, ::onKey)
        list.sceneProperty().addListener { _, _, scene -> if (scene == null) model.stop() }
        model.start()
    }

    /**
     * KB2 P7, DEC Q336 a: the keys of the focused entry. Enter opens its "Aktionen" menu; F2, Del, Strg+Up and Strg+Down
     * (Cmd on macOS) call Details bearbeiten, Aus der Liste entfernen and the moves, only while the entry offers them.
     */
    private fun onKey(event: KeyEvent) {
        val index = list.focusModel.focusedIndex.takeIf { it >= 0 } ?: return
        val plain = !event.isShortcutDown && !event.isShiftDown && !event.isAltDown
        val shortcut = event.isShortcutDown && !event.isShiftDown && !event.isAltDown
        if (event.code == KeyCode.ENTER && plain) {
            cellAt(index)?.actions?.show()
            event.consume()
            return
        }
        val action = when {
            plain && event.code == KeyCode.F2 -> ItemAction.EDIT_DETAILS
            plain && event.code == KeyCode.DELETE -> ItemAction.REMOVE
            shortcut && event.code == KeyCode.UP -> ItemAction.MOVE_UP
            shortcut && event.code == KeyCode.DOWN -> ItemAction.MOVE_DOWN
            else -> return
        }
        val item = list.items[index]
        if (action in item.actions) model.act(item, action)
        event.consume()
    }

    private fun cellAt(index: Int): UploadItem? = list.lookupAll(".list-cell").filterIsInstance<ListCell<*>>().firstOrNull { it.index == index }?.graphic as? UploadItem
}
