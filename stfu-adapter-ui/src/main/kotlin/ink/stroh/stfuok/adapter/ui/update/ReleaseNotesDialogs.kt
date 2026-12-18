package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Scene
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens "Neue Funktionen des STFU" (old W12, DEC W3) over the owner: at start when the core has notes, or on demand
 * from "Hilfe" > "Neue Funktionen". Links go to [browser]. JavaFX thread only.
 */
class ReleaseNotesDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> ReleaseNotesModel,
    private val browser: (String) -> Unit,
    private val stages: () -> Stage = ::Stage,
) {
    fun atStart(owner: Window?) = open(owner) { it.atStart() }

    fun onDemand(owner: Window?) = open(owner) { it.onDemand() }

    private fun open(owner: Window?, read: (ReleaseNotesModel) -> Unit) {
        val model = models()
        model.onShow = {
            val (root, controller) = views.loadWithController<ReleaseNotesController>("release-notes")
            val stage = stages().apply {
                title = messages.text("releaseNotes.window.title")
                scene = Scene(root)
                owner?.let(::initOwner)
            }
            controller.show(model, NotesView(browser), close = stage::hide)
            stage.show()
        }
        read(model)
    }
}
