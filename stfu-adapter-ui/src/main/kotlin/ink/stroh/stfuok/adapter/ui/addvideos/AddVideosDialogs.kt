package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.archive.VideoFiles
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
 * Opens the add-videos dialog (old W3, DEC W1) window-modal over the owner. [chooseTemplate] shows W4 with the template
 * names and hands the chosen index. "Abbrechen" and closing discard the drafts (DEC Q220). JavaFX thread only.
 */
class AddVideosDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> AddVideosModel,
    private val files: VideoFiles,
    private val chooseTemplate: (Window?, List<String>, (Int) -> Unit) -> Unit,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("addVideos.window.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<AddVideosController>("add-videos")
        val stage = stages().apply {
            title = messages.text("addVideos.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
            setOnCloseRequest { model.cancel() }
        }
        model.onError = showError
        model.onClose = stage::hide
        controller.show(
            model,
            chooseFiles = { files.choose(stage, messages.text("addVideos.chooser.title"), messages.text("addVideos.chooser.allFiles")) },
            chooseTemplate = { chosen -> chooseTemplate(stage, model.templateNames, chosen) },
            cancel = { model.cancel(); stage.hide() },
        )
        WindowKeys.install(stage.scene, messages.bundle)
        model.open()
        stage.show()
    }
}
