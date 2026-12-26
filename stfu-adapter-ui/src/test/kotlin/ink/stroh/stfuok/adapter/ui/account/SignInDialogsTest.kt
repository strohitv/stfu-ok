package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.WindowEvent
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sign-in dialog as a window (DEC Q147, O3, O6): opened with the address, closed by the outcome or the user. */
class SignInDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort()
    private val events = FakeEventPort()
    private val reported = mutableListOf<String>()
    private val stages = mutableListOf<Stage>()
    private val dialogs = SignInDialogs(
        FxmlViews(messages) { SignInController() },
        messages,
        { kind -> SignInModel(kind, accounts, events, messages, now, now, { _, _ -> }) },
        showError = { reported += "error $it" },
        showInfo = { title, _ -> reported += "info $title" },
        stages = { Stage().also { stages += it } },
    )

    private fun publish(type: EventType) = events.publish(Event(type, "x", null, 1, Instant.EPOCH, emptyMap()))

    @Test
    fun theDialogOpensWithTheTitleOfItsKindAndClosesOnSuccess() {
        val opened = FxThread.run {
            dialogs.open(SignInKind.MAIL, null)
            stages.single().let { listOf(it.title, it.isShowing, it.modality) }
        }
        val showing = FxThread.run {
            publish(EventType.MAIL_SIGNED_IN)
            stages.single().isShowing
        }

        assertEquals(listOf("Mailversand anmelden", true, Modality.WINDOW_MODAL), opened)
        assertEquals(false, showing)
        assertEquals(listOf("info Mailversand angemeldet"), reported)
    }

    /** Closing the window cancels the sign-in. */
    @Test
    fun closingTheWindowCancelsTheSignIn() {
        val title = FxThread.run {
            dialogs.open(SignInKind.CHANNEL, null)
            val stage = stages.single()
            stage.fireEvent(WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST))
            stage.title
        }

        assertEquals("Youtube-Account anmelden", title)
        assertEquals(listOf("startSignIn CHANNEL", "cancelSignIn"), accounts.calls)
    }

    /** DEC O3: a refused start shows the error and no window. */
    @Test
    fun aRefusedStartShowsTheErrorAndNoWindow() {
        accounts.refusal = UseCaseError(ErrorCode.SIGN_IN_NOT_STARTED)

        val showing = FxThread.run {
            dialogs.open(SignInKind.CHANNEL, null)
            stages.map { it.isShowing }
        }

        assertEquals(listOf(false), showing)
        assertEquals(listOf("error " + messages.text(ErrorCode.SIGN_IN_NOT_STARTED.messageKey)), reported)
    }

    /** KB3 tests 12 and 16: Strg+O "Im Browser öffnen", Enter (now the default button) and Strg+S "Übernehmen", Esc "Abbrechen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(SignInKind.CHANNEL, null)
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(
                    stages.single().scene, shortcut(javafx.scene.input.KeyCode.O), key(javafx.scene.input.KeyCode.ENTER, on = "pasted"),
                    shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE), key(javafx.scene.input.KeyCode.ESCAPE),
                )
            }.also { stages.single().hide() }
        }

        // The first Esc leaves the pasted field (DEC Q261 a).
        assertEquals(listOf("Im Browser öffnen", "Übernehmen", "Übernehmen", "-", "Abbrechen"), fired)
    }
}
