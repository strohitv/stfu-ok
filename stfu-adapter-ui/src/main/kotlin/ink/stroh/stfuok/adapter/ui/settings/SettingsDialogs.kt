package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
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
    /** PS7b P5: the trust-on-first-use question, by default a confirmation with "Ja" and "Nein". */
    private val askTrust: (String) -> Boolean = { question ->
        val yes = ButtonType(messages.text("settings.playlistService.trust.yes"), ButtonBar.ButtonData.YES)
        val no = ButtonType(messages.text("settings.playlistService.trust.no"), ButtonBar.ButtonData.NO)
        Alert(Alert.AlertType.CONFIRMATION, question, yes, no).apply {
            title = messages.text("settings.playlistService.trust.title")
            headerText = null
        }.showAndWait().orElse(no) == yes
    },
    private val stages: () -> Stage = ::Stage,
    /** PS7b P7: told after a successful save, so an open playlist service window connects again. */
    private val connectionChanged: () -> Unit = {},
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
        WindowKeys.install(stage.scene, messages.bundle)
        model.onOpen = stage::show
        model.onClose = stage::hide
        model.onError = showError
        model.playlistService.askTrust = askTrust
        model.onConnectionChanged = connectionChanged
        model.open()
    }
}
