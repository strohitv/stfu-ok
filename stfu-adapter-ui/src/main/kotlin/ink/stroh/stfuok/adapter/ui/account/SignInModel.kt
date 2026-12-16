package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/** One sign-in dialog of [kind] (DEC Q147, O3). */
class SignInModel(
    private val kind: SignInKind,
    private val accounts: AccountPort,
    private val events: EventPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** The address to open in the browser (read-only in the dialog). */
    val address: StringProperty = SimpleStringProperty("")

    /** Called on the JavaFX thread once the address is there: the dialog shows. */
    var onOpen: () -> Unit = {}

    /** The address the browser shows after consent, pasted by the user (DEC Q4). */
    val pasted: StringProperty = SimpleStringProperty("")

    /** Gets the German text of a refusal or failure, on the JavaFX thread; the app shows a warning dialog (DEC O3). */
    var onError: (String) -> Unit = {}

    /** Asks the core for the address of a new sign-in; on the core executor. */
    fun start() = core.execute {
        val started = accounts.startSignIn(caller, kind)
        when (started) {
            is UseCaseResult.Success -> fx.execute {
                address.set(started.value)
                onOpen()
            }
            is UseCaseResult.Failure -> fx.execute { onError(messages.text(started.error.message)) }
        }
    }

    /** "Übernehmen": finishes the sign-in with the pasted address; an empty field does nothing. */
    fun finish() {
        val redirect = pasted.get().trim()
        if (redirect.isNotEmpty()) core.execute { accounts.finishSignIn(caller, redirect) }
    }
}
