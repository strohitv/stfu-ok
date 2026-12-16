package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * One sign-in dialog (DEC Q147, O3-O5): start, paste, cancel, browser, and how the dialog ends. Port calls run on
 * the core executor, property changes and reports on the JavaFX one; both executors run at once and mark where.
 */
class SignInModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val opened = mutableListOf<String>()

    private val browsed = mutableListOf<String>()
    private var browserFails = false
    private val browser = Browser { address, failed -> browsed += address; if (browserFails) marking("browser").execute(failed) }

    private fun model(kind: SignInKind) = SignInModel(kind, accounts, events, messages, marking("core"), marking("fx"), browser).apply {
        onOpen = { opened += "$where open" }
        onError = { reported += "$where $it" }
        onInfo = { title, text -> reported += "$where $title: $text" }
        onClose = { reported += "$where close" }
    }

    /** The core publishes its events on the core executor. */
    private fun publish(type: EventType, data: Map<String, String> = emptyMap()) =
        marking("core").execute { events.publish(Event(type, "x", null, 1, Instant.EPOCH, data)) }
    private val reported = mutableListOf<String>()

    /** DEC Q147: the dialog starts a sign-in of its kind and opens with the address to visit. */
    @Test
    fun startingAsksForTheAddressOfItsKindAndOpens() {
        val channel = model(SignInKind.CHANNEL)
        val mail = model(SignInKind.MAIL)

        channel.start()
        mail.start()

        assertEquals(listOf("startSignIn CHANNEL", "startSignIn MAIL"), accounts.calls)
        assertEquals(listOf(accounts.address, accounts.address), listOf(channel.address.get(), mail.address.get()))
        assertEquals(listOf("fx open", "fx open"), opened)
    }

    /** DEC O3: a refused start shows the German error instead of the dialog. */
    @Test
    fun aRefusedStartReportsTheErrorAndDoesNotOpen() {
        accounts.refusal = UseCaseError(ErrorCode.GOOGLE_CLIENT_NOT_CONFIGURED)

        model(SignInKind.CHANNEL).start()

        assertEquals(listOf("fx " + messages.text(ErrorCode.GOOGLE_CLIENT_NOT_CONFIGURED.messageKey)), reported)
        assertEquals(emptyList(), opened)
        assertEquals(0, events.subscribers.size)
    }

    /** DEC Q4, Q147: "Übernehmen" finishes the sign-in with the pasted address; an empty field does nothing. */
    @Test
    fun aPastedAddressFinishesTheSignIn() {
        val model = model(SignInKind.CHANNEL)
        model.start()

        model.pasted.set("   ")
        model.finish()
        model.pasted.set("  http://localhost:4711/?code=abc \n")
        model.finish()

        assertEquals(listOf("startSignIn CHANNEL", "finishSignIn http://localhost:4711/?code=abc"), accounts.calls)
    }

    /** DEC O3, O4 (old MainForm.cs:277): the success of its own kind closes the dialog and informs; the other kind does not. */
    @Test
    fun theSuccessOfItsKindClosesAndInforms() {
        model(SignInKind.CHANNEL).start()
        publish(EventType.MAIL_SIGNED_IN)
        val afterOtherKind = reported.toList()

        publish(EventType.ACCOUNT_SIGNED_IN)
        model(SignInKind.MAIL).start()
        publish(EventType.MAIL_SIGNED_IN)

        assertEquals(emptyList(), afterOtherKind)
        assertEquals(
            listOf(
                "fx close", "fx Account verbunden!: Der Uploader wurde erfolgreich mit dem Account verbunden!",
                "fx close", "fx Mailversand angemeldet: Der Mailversand wurde erfolgreich angemeldet.",
            ),
            reported,
        )
        assertEquals(0, events.subscribers.size)
    }

    /** DEC O3: a failed sign-in closes the dialog and shows the German text of its code. */
    @Test
    fun aFailedSignInClosesAndReportsItsError() {
        model(SignInKind.CHANNEL).start()

        publish(EventType.SIGN_IN_FAILED, mapOf("code" to "ONLY_ONE_ACCOUNT"))

        assertEquals(listOf("fx close", "fx Es kann nur ein Konto verbunden werden."), reported)
        assertEquals(0, events.subscribers.size)
    }

    /** DEC Q147, O3: "Abbrechen" or closing the window cancels once; the cancel event that follows shows nothing. */
    @Test
    fun cancellingCancelsOnceAndReportsNothing() {
        val model = model(SignInKind.CHANNEL)
        model.start()

        model.cancel()
        model.cancel()
        publish(EventType.SIGN_IN_FAILED, mapOf("code" to "SIGN_IN_CANCELLED"))

        assertEquals(listOf("startSignIn CHANNEL", "cancelSignIn"), accounts.calls)
        assertEquals(emptyList(), reported)
    }

    /** Closing the window after success or failure has nothing left to cancel. */
    @Test
    fun anEndedSignInIsNotCancelled() {
        val succeeded = model(SignInKind.CHANNEL)
        succeeded.start()
        publish(EventType.ACCOUNT_SIGNED_IN)
        val failed = model(SignInKind.MAIL)
        failed.start()
        publish(EventType.SIGN_IN_FAILED, mapOf("code" to "SIGN_IN_DENIED"))

        succeeded.cancel()
        failed.cancel()

        assertEquals(listOf("startSignIn CHANNEL", "startSignIn MAIL"), accounts.calls)
    }

    /** DEC O5: the browser gets the address; if it cannot open, a hint asks to copy the address. */
    @Test
    fun theBrowserOpensTheAddressOrAHintAsksToCopyIt() {
        val model = model(SignInKind.CHANNEL)
        model.start()
        model.openBrowser()
        val hintBefore = model.browserHint.get()

        browserFails = true
        model.openBrowser()

        assertEquals(listOf(accounts.address, accounts.address), browsed)
        assertEquals("", hintBefore)
        assertEquals("Der Browser konnte nicht geöffnet werden. Bitte den Link kopieren und selbst im Browser öffnen.", model.browserHint.get())
    }
}
