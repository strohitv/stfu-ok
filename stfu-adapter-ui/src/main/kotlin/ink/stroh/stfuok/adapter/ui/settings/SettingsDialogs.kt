package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens the settings dialog (DEC Q151, P6, P7): a window-modal Stage over the main view's window, shown once the
 * stored settings are read, closed after a successful save or by the user. JavaFX thread only.
 */
class SettingsDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> SettingsModel,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("settings.error.title")
            headerText = null
        }.show()
    },
    /** The restart hint after a new language (DEC Q242), titled with the app's name, which is the same in every language. */
    private val showHint: (String) -> Unit = { text ->
        Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply {
            title = messages.text("main.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<SettingsController>("settings")
        controller.bind(model)
        val stage = stages().apply {
            title = messages.text("settings.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        model.onOpen = stage::show
        model.onClose = stage::hide
        model.onError = showError
        model.onRestartHint = showHint
        model.open()
    }
}
