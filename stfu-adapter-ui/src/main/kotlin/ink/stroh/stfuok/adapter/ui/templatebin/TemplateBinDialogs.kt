package ink.stroh.stfuok.adapter.ui.templatebin

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/** Opens "Template-Papierkorb" (DEC Q237) window-modal over the owner; refusals and questions as dialogs. JavaFX thread only. */
class TemplateBinDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> TemplateBinModel,
    private val confirm: ((String) -> Boolean)? = null,
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<TemplateBinController>("template-bin")
        val stage = stages().apply {
            title = messages.text("templateBin.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        model.confirm = confirm ?: ::ask
        model.onError = { text ->
            Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
                title = messages.text("templateBin.window.title")
                headerText = null
            }.show()
        }
        controller.show(model, close = stage::hide)
        model.open()
        stage.show()
    }

    private fun ask(text: String): Boolean {
        val yes = ButtonType(messages.text("templateBin.yes"), ButtonBar.ButtonData.YES)
        val no = ButtonType(messages.text("templateBin.no"), ButtonBar.ButtonData.NO)
        return Alert(Alert.AlertType.WARNING, text, yes, no).apply {
            title = messages.text("templateBin.window.title")
            headerText = null
        }.showAndWait().orElse(no) == yes
    }
}
