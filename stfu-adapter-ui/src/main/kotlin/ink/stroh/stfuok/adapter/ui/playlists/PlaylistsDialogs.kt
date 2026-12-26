package ink.stroh.stfuok.adapter.ui.playlists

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
 * Opens the dialog "Playlists verwalten" (old W11, DEC Q193): a window-modal Stage over [owner], shown once the
 * playlists are read; errors (a failed read or refresh) are warning dialogs. JavaFX thread only.
 */
class PlaylistsDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> PlaylistsModel,
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("playlists.window.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<PlaylistsController>("playlists")
        controller.bind(model)
        val stage = stages().apply {
            title = messages.text("playlists.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        WindowKeys.install(stage.scene, messages.bundle, close = stage::hide)
        model.onOpen = stage::show
        model.onError = showError
        model.open()
    }
}
