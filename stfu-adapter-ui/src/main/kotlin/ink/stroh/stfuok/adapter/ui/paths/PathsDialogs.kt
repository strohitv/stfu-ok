package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens the dialog "Pfade bearbeiten" (DEC Q161, T6): a window-modal Stage over the main view's window, shown once the
 * directories are read; the user closes it. Errors, information and the question for "x" are dialogs. JavaFX thread only.
 */
class PathsDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> PathEditModel,
    private val directories: Directories = FxDirectories(),
    private val showError: (String) -> Unit = { text -> alert(Alert.AlertType.WARNING, messages.text("paths.error.title"), text).show() },
    private val showInfo: (String, String) -> Unit = { title, text -> alert(Alert.AlertType.INFORMATION, title, text).show() },
    private val confirm: (String) -> Boolean = { text ->
        alert(Alert.AlertType.CONFIRMATION, messages.text("paths.dialog.title"), text).showAndWait().orElse(null) == ButtonType.OK
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<PathsDialogController>("paths-dialog")
        controller.bind(model, directories, confirm)
        val stage = stages().apply {
            title = messages.text("paths.dialog.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        WindowKeys.install(stage.scene, messages.bundle)
        model.onOpen = stage::show
        model.onError = showError
        model.onInfo = showInfo
        model.open()
    }

    private companion object {
        fun alert(type: Alert.AlertType, title: String, text: String) = Alert(type, text).apply {
            this.title = title
            headerText = null
        }
    }
}
