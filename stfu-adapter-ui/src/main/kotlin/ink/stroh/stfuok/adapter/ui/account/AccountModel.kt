package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The account parts of the main window (DEC Q146, Q148, O1): the status bar texts and which account menu entries
 * are enabled. Port calls run on [core] (DEC Q31h), the properties change on [fx] only. Subscribes first, then reads
 * the accounts.
 */
class AccountModel(
    private val accounts: AccountPort,
    private val events: EventPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** The channel as the status bar shows it after "Youtube:". */
    val channelText: StringProperty = SimpleStringProperty("")

    /** The channel's address, empty without a channel. */
    val channelLink: StringProperty = SimpleStringProperty("")
    val channelSignInEnabled: BooleanProperty = SimpleBooleanProperty(false)
    val channelSignOutEnabled: BooleanProperty = SimpleBooleanProperty(false)

    private var subscription: Subscription? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { } as? UseCaseResult.Success)?.value
        val overview = (accounts.accounts(caller) as? UseCaseResult.Success)?.value ?: return@execute
        fx.execute { show(overview) }
    }

    private fun show(overview: AccountOverview) {
        channelText.set(messages.text("account.notSignedIn"))
        channelLink.set("")
        channelSignInEnabled.set(true)
        channelSignOutEnabled.set(false)
    }
}
