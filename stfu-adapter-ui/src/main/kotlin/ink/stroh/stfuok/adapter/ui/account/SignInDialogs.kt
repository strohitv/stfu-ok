package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import ink.stroh.stfuok.core.domain.SignInKind
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Opens the sign-in dialog of a kind (DEC Q147, O3, O6): a window-modal Stage over the main view's window, shown once
 * the address is there, closed by success or failure; closing it cancels the sign-in. JavaFX thread only.
 */
class SignInDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: (SignInKind) -> SignInModel,
    private val showError: (String) -> Unit = { text -> alert(Alert.AlertType.WARNING, messages.text("signIn.error.title"), text) },
    private val showInfo: (String, String) -> Unit = { title, text -> alert(Alert.AlertType.INFORMATION, title, text) },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(kind: SignInKind, owner: Window?) {
        val model = models(kind)
        val (root, controller) = views.loadWithController<SignInController>("sign-in")
        controller.bind(model)
        val stage = stages().apply {
            title = messages.text(if (kind == SignInKind.CHANNEL) "signIn.title.channel" else "signIn.title.mail")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
            setOnCloseRequest { model.cancel() }
        }
        WindowKeys.install(stage.scene, messages.bundle)
        model.onOpen = stage::show
        model.onClose = stage::hide
        model.onError = showError
        model.onInfo = showInfo
        model.start()
    }

    private companion object {
        fun alert(type: Alert.AlertType, title: String, text: String) = Alert(type, text, ButtonType.OK).apply {
            this.title = title
            headerText = null
        }.show()
    }
}
