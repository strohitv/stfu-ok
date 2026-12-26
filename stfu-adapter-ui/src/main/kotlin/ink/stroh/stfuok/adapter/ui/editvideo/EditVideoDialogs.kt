package ink.stroh.stfuok.adapter.ui.editvideo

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
 * Opens "Hochzuladendes Video bearbeiten" (old W5, DEC W2) window-modal over the owner once the entry is read; a failed
 * read or a refused save shows its German text. JavaFX thread only.
 */
class EditVideoDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> EditVideoModel,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("editVideo.window.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?, entryId: Long) {
        val model = models()
        val (root, controller) = views.loadWithController<EditVideoController>("edit-video")
        val stage = stages().apply {
            title = messages.text("editVideo.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        controller.show(model, cancel = stage::hide)
        WindowKeys.install(stage.scene, messages.bundle)
        model.onOpen = stage::show
        model.onClose = stage::hide
        model.onError = showError
        model.open(entryId)
    }
}
