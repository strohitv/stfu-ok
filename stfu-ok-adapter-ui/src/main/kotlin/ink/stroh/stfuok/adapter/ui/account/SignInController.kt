package ink.stroh.stfuok.adapter.ui.account

import javafx.fxml.FXML
import javafx.scene.control.Label
import javafx.scene.control.TextField

/**
 * Controller of the sign-in dialog (old W2, DEC Q147, O3, O5), a Spring prototype without dependencies: the dialog
 * that opens it hands it the [SignInModel] of this one sign-in through [bind].
 */
class SignInController {
    @FXML lateinit var address: TextField
    @FXML lateinit var browserHint: Label
    @FXML lateinit var pasted: TextField

    private var model: SignInModel? = null

    fun bind(model: SignInModel) {
        this.model = model
        address.textProperty().bind(model.address)
        browserHint.textProperty().bind(model.browserHint)
        pasted.textProperty().bindBidirectional(model.pasted)
    }

    @FXML fun openBrowser() {
        model?.openBrowser()
    }

    @FXML fun finish() {
        model?.finish()
    }

    /** "Abbrechen": cancels the sign-in and closes the dialog. */
    @FXML fun cancel() {
        model?.cancel()
        address.scene?.window?.hide()
    }
}
