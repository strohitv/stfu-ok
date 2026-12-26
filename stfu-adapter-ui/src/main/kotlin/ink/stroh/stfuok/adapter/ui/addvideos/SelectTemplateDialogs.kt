package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import javafx.scene.Scene
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/** Opens old W4 window-modal over the add-videos dialog; "Einspielen" hands the template index. JavaFX thread only. */
class SelectTemplateDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?, names: List<String>, chosen: (Int) -> Unit) {
        val (root, controller) = views.loadWithController<SelectTemplateController>("select-template")
        val stage = stages().apply {
            title = messages.text("selectTemplate.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        WindowKeys.install(stage.scene, messages.bundle)
        controller.show(names, apply = { stage.hide(); chosen(it) }, cancel = stage::hide)
        stage.show()
    }
}
