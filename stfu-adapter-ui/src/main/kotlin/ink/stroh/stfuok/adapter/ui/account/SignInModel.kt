package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.util.concurrent.Executor

/** One sign-in dialog of [kind] (DEC Q147, O3). */
class SignInModel(
    private val kind: SignInKind,
    private val accounts: AccountPort,
    private val events: EventPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val browser: Browser,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** The address to open in the browser (read-only in the dialog). */
    val address: StringProperty = SimpleStringProperty("")

    /** Called on the JavaFX thread once the address is there: the dialog shows. */
    var onOpen: () -> Unit = {}

    /** Asks to copy the address when the browser could not be opened (DEC O5), else empty. */
    val browserHint: StringProperty = SimpleStringProperty("")

    /** The address the browser shows after consent, pasted by the user (DEC Q4). */
    val pasted: StringProperty = SimpleStringProperty("")

    /** Gets the German text of a refusal or failure, on the JavaFX thread; the app shows a warning dialog (DEC O3). */
    var onError: (String) -> Unit = {}

    /** Gets title and text of the information after success, on the JavaFX thread (DEC O4). */
    var onInfo: (String, String) -> Unit = { _, _ -> }

    /** Called on the JavaFX thread when the dialog must close. */
    var onClose: () -> Unit = {}

    private var subscription: Subscription? = null
    /** Whether the sign-in ended by success, failure or cancel; JavaFX thread only. */
    private var ended = false

    /** Follows the events first, then asks the core for the address of a new sign-in. */
    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO, ::onEvent) as? UseCaseResult.Success)?.value
        val started = accounts.startSignIn(caller, kind)
        when (started) {
            is UseCaseResult.Success -> fx.execute {
                address.set(started.value)
                onOpen()
            }
            is UseCaseResult.Failure -> {
                end()
                fx.execute { onError(messages.text(started.error.message)) }
            }
        }
    }

    /** "Übernehmen": finishes the sign-in with the pasted address; an empty field does nothing. */
    fun finish() {
        val redirect = pasted.get().trim()
        if (redirect.isNotEmpty()) core.execute { accounts.finishSignIn(caller, redirect) }
    }

    /** "Im Browser öffnen". */
    fun openBrowser() = browser.open(address.get()) { fx.execute { browserHint.set(messages.text("signIn.browserFailed")) } }

        /** "Abbrechen" or closing the window, on the JavaFX thread: cancels the pending sign-in once. */
    fun cancel() {
        if (ended) return
        ended = true
        core.execute {
            end()
            accounts.cancelSignIn(caller)
        }
    }

        /** On the core executor. */
    private fun onEvent(event: Event) {
        if (event.type == EventType.SIGN_IN_FAILED) return failed(event.data["code"])
        if (event.type != SUCCESS.getValue(kind)) return
        end()
        val key = "signIn.${kind.name.lowercase()}.success"
        fx.execute {
            ended = true
            onClose()
            onInfo(messages.text("$key.title"), messages.text("$key.text"))
        }
    }

    /** On the core executor; an unknown code shows the general sign-in error. */
    private fun failed(code: String?) {
        end()
        val error = ErrorCode.entries.firstOrNull { it.name == code } ?: ErrorCode.SIGN_IN_FAILED
        fx.execute {
            ended = true
            onClose()
            onError(messages.text(error.messageKey))
        }
    }

        /** On the core executor: the dialog follows no more events. */
    private fun end() {
        subscription?.close()
        subscription = null
    }

    private companion object {
        val SUCCESS = mapOf(SignInKind.CHANNEL to EventType.ACCOUNT_SIGNED_IN, SignInKind.MAIL to EventType.MAIL_SIGNED_IN)
    }
}
