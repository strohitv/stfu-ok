package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.SignInKind
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Labeled
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sign-in dialog's view (old W2, DEC Q147, O3, O5): its texts and what its controls do. */
class SignInControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort()
    private val browsed = mutableListOf<String>()
    private val model = SignInModel(SignInKind.CHANNEL, accounts, FakeEventPort(), messages, now, now, { address, _ -> browsed += address })
    private val views = FxmlViews(messages) { SignInController() }

    private fun texts(node: Node): List<String> = listOfNotNull((node as? Labeled)?.text, (node as? TextField)?.text)
        .plus((node as? TitledPane)?.content?.let(::texts) ?: emptyList())
        .plus((node as? Parent)?.childrenUnmodifiable?.flatMap(::texts) ?: emptyList())
        .filter { it.isNotEmpty() }

    @Test
    fun theDialogShowsTheOldTextsTheAddressAndThePasteField() {
        model.start()
        val texts = FxThread.run {
            val (root, controller) = views.loadWithController<SignInController>("sign-in")
            controller.bind(model)
            texts(root)
        }

        assertEquals(
            listOf(
                "Anmeldung über einen externen Browser",
                "Bitte öffne den folgenden Link in einem externen Browser. Dort kannst du dich dann anmelden und dem Uploader die " +
                    "benötigten Rechte einräumen.\n\nAm Ende des Verfahrens wirst du auf eine Seite weitergeleitet, die dir sagt, dass " +
                    "du den Tab schließen kannst.\nSobald das geschehen ist, wird der Uploader die Anmeldung durchführen.",
                "Folgenden Link öffnen:", accounts.address, "Im Browser öffnen",
                "Adresse aus dem Browser einfügen:", "Übernehmen",
                "Abbrechen",
            ),
            texts,
        )
    }

    /** DEC Q147, O5: the buttons open the browser, finish with the pasted address and cancel. */
    @Test
    fun theButtonsOpenTheBrowserFinishAndCancel() {
        model.start()
        FxThread.run {
            val (root, controller) = views.loadWithController<SignInController>("sign-in")
            controller.bind(model)
            fun button(text: String) = (root.lookupAll(".button") + (root.lookup(".titled-pane") as TitledPane).content.lookupAll(".button"))
                .map { it as Button }.first { it.text == text }
            button("Im Browser öffnen").fire()
            controller.pasted.text = "http://localhost:4711/?code=abc"
            button("Übernehmen").fire()
            button("Abbrechen").fire()
        }

        assertEquals(listOf(accounts.address), browsed)
        assertEquals(listOf("startSignIn CHANNEL", "finishSignIn http://localhost:4711/?code=abc", "cancelSignIn"), accounts.calls)
    }
}
