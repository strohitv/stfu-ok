package ink.stroh.stfuok.adapter.ui.starttimes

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
 * Opens the dialog "Veröffentlichungsstartzeiten wählen" (old W9, DEC Q185): a window-modal Stage over [owner], shown
 * once the start times are read. "Start" hands the choices to the caller (the start control of F9), "Abbrechen" and
 * closing hand nothing. A failed read shows the error instead. JavaFX thread only.
 */
class StartTimesDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> StartTimesModel,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("startTimes.window.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?, chosen: (StartChoices) -> Unit) {
        val model = models()
        val (root, controller) = views.loadWithController<StartTimesController>("start-times")
        val stage = stages().apply {
            title = messages.text("startTimes.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        WindowKeys.install(stage.scene, messages.bundle)
        model.onOpen = {
            controller.show(model, start = { stage.hide(); chosen(model.choices()) }, cancel = stage::hide)
            stage.show()
        }
        model.onError = showError
        model.open()
    }
}
