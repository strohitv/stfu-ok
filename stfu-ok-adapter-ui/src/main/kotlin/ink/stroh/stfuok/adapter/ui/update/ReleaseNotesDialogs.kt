package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.keys.WindowKeys
import javafx.scene.Scene
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens "Neue Funktionen von STFU-OK" (old W12, DEC W3) over the owner: at start when the core has notes, or on demand
 * from "Hilfe" > "Neue Funktionen". Links go to [browser]. JavaFX thread only.
 */
class ReleaseNotesDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> ReleaseNotesModel,
    private val browser: (String) -> Unit,
    private val stages: () -> Stage = ::Stage,
) {
    /** The shown windows; a language switch closes them (DEC X5, Q247). */
    private val shown = mutableListOf<Stage>()

    init {
        messages.onSwitch { shown.toList().forEach(Stage::hide) }
    }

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
                initModality(Modality.WINDOW_MODAL)
            }
            controller.show(model, NotesView(browser), close = stage::hide, browser = browser)
            WindowKeys.install(stage.scene, messages.locale)
            shown += stage
            stage.setOnHidden { shown -= stage }
            stage.show()
            // DEC Q396 a, Q397: Windows' UI Automation cannot read the notes; start on "Schließen".
            controller.closeButton.requestFocus()
        }
        read(model)
    }
}
