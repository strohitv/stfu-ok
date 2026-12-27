package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TextField
import javafx.scene.layout.VBox

/** PS7a P4 (DEC Q279): the content of the sign-in dialog for one [session]; [close] closes its window. */
class SignInPane(private val session: SignInSession, texts: WindowTexts, private val browser: (String) -> Boolean, var close: () -> Unit = {}) : VBox() {
    @FXML lateinit var address: TextField
    @FXML lateinit var openBrowser: Button
    @FXML lateinit var browserHint: Label
    @FXML lateinit var pasted: TextField
    @FXML lateinit var accept: Button
    @FXML lateinit var error: Label
    @FXML lateinit var cancel: Button

    private val hint = texts.text("signIn.browserFailed")

    init {
        FXMLLoader(SignInPane::class.java.getResource("/ui/playlistservice/playlistservice-sign-in.fxml"), texts.bundle).apply {
            setRoot(this@SignInPane)
            setController(this@SignInPane)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        address.text = session.address
        browserHint.text = if (session.browserFailed) hint else ""
        error.textProperty().bind(session.error)
    }

    @FXML
    fun openBrowser() {
        browserHint.text = if (browser(session.address)) "" else hint
    }

    @FXML
    fun accept() = session.paste(pasted.text.orEmpty())

    @FXML
    fun cancel() {
        session.cancel()
        close()
    }
}
