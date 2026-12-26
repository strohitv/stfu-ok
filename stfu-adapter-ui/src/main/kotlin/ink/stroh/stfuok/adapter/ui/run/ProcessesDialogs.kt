package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import javafx.scene.Scene
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens the dialog "Prozesse wählen" (old W10, DEC Q212): a window-modal Stage over the owner, shown once the programs
 * are read. "Bestätigen" hands the ticked process ids, "Abbrechen" and closing hand none. JavaFX thread only.
 */
class ProcessesDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> ProcessesModel,
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?, chosen: Set<Long>, done: (Set<Long>) -> Unit) {
        val model = models()
        val (root, controller) = views.loadWithController<ProcessesController>("processes")
        val stage = stages().apply {
            title = messages.text("processes.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
            setOnCloseRequest { done(emptySet()) }
        }
        model.onOpen = {
            controller.show(model, confirm = { stage.hide(); done(model.chosen()) }, cancel = { stage.hide(); done(emptySet()) })
            WindowKeys.install(stage.scene, messages.bundle)
            stage.show()
        }
        model.open(chosen)
    }
}
