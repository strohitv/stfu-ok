package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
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

    /** The account's display name for views that show the account later (spec/06 rule 12); empty without one. */
    val displayName: StringProperty = SimpleStringProperty("")

    /** The channel's address, empty without a channel. */
    val channelLink: StringProperty = SimpleStringProperty("")
    val channelSignInEnabled: BooleanProperty = SimpleBooleanProperty(false)
    val channelSignOutEnabled: BooleanProperty = SimpleBooleanProperty(false)

    /** "Mailversand: <address>" with a mail login (DEC Q97, Q100), else empty. */
    val mailText: StringProperty = SimpleStringProperty("")
    val mailSignInEnabled: BooleanProperty = SimpleBooleanProperty(false)
    val mailSignOutEnabled: BooleanProperty = SimpleBooleanProperty(false)

    /** Gets title and text of an information dialog, on the JavaFX thread (DEC O4). */
    var onInfo: (String, String) -> Unit = { _, _ -> }

    private var subscription: Subscription? = null

    /** The authorized channel shown; JavaFX thread only. */
    private var signedIn: AccountId? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { if (it.type in ACCOUNT_EVENTS) read() } as? UseCaseResult.Success)?.value
        read()
    }

    /** Ends following the events, when the main view closes. */
    fun stop() = core.execute {
        subscription?.close()
        subscription = null
    }

    /** "Verbindung lösen" (DEC Q146): signs the shown channel out; its data stays (DEC A1). */
    fun signOut() {
        val id = signedIn ?: return
        core.execute {
            if (accounts.signOut(caller, id) is UseCaseResult.Success) inform("account.signedOut.title", "account.signedOut.text")
        }
    }

    /** "Mailversand" > "Abmelden" (DEC Q146). */
    fun signOutMail() = core.execute {
        if (accounts.signOutMail(caller) is UseCaseResult.Success) inform("account.mailSignedOut.title", "account.mailSignedOut.text")
    }

    private fun inform(title: String, text: String) = fx.execute { onInfo(messages.text(title), messages.text(text)) }

    /** On the core executor. */
    private fun read() {
        val overview = (accounts.accounts(caller) as? UseCaseResult.Success)?.value ?: return
        fx.execute { show(overview) }
    }

    private fun show(overview: AccountOverview) {
        val state = overview.accounts.firstOrNull { it.authorized } ?: overview.accounts.firstOrNull()
        val channel = state?.account
        val authorized = state?.authorized == true
        displayName.set(channel?.title ?: "")
        channelText.set(
            when {
                channel == null -> messages.text("account.notSignedIn")
                authorized -> channel.title
                else -> messages.text("account.authorizationRequired", channel.title)
            },
        )
        channelLink.set(channel?.channelId?.let { CHANNEL_ADDRESS + it } ?: "")
        channelSignInEnabled.set(!authorized)
        channelSignOutEnabled.set(authorized)
        signedIn = channel?.id?.takeIf { authorized }
        val mail = overview.mailLogin
        mailText.set(mail?.let { messages.text("account.mail", it) } ?: "")
        mailSignInEnabled.set(mail == null)
        mailSignOutEnabled.set(mail != null)
    }

    private companion object {
        const val CHANNEL_ADDRESS = "https://www.youtube.com/channel/"
        val ACCOUNT_EVENTS = setOf(EventType.ACCOUNT_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT, EventType.MAIL_SIGNED_IN, EventType.MAIL_SIGNED_OUT)
    }
}
