package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The account parts of the main window (DEC Q146, Q148, O1): status bar texts and menu enabling. Port calls run on
 * the core executor, property changes on the JavaFX one; both executors here run at once and mark where code runs.
 */
class AccountModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val model = AccountModel(accounts, events, messages, marking("core"), marking("fx"))

    private fun shown() = listOf(
        model.channelText.get(), model.channelLink.get(),
        "in ${model.channelSignInEnabled.get()}", "out ${model.channelSignOutEnabled.get()}",
    )

    /** DEC Q148, O1: subscribe first, then read; without an account nothing to sign out and no link. */
    @Test
    fun withoutAnAccountTheChannelIsNotSignedIn() {
        events.subscribedBefore = { accounts.calls += "subscribe" }

        model.start()

        assertEquals(listOf("subscribe", "accounts"), accounts.calls)
        assertEquals(listOf("nicht angemeldet", "", "in true", "out false"), shown())
    }

    /** DEC Q148, spec/06 rule 12: the channel title links to the channel; the model carries the display name. */
    @Test
    fun anAuthorizedChannelLinksToItsChannelAndCanBeSignedOut() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "Strohi"), authorized = true)), null)

        model.start()

        assertEquals(listOf("Strohi", "https://www.youtube.com/channel/UC1", "in false", "out true"), shown())
        assertEquals("Strohi", model.displayName.get())
    }

    /** DEC O2: a stored channel without a token asks for a new sign-in, which re-authorizes it (Q96). */
    @Test
    fun aStoredChannelWithoutATokenAsksForANewSignIn() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "Strohi"), authorized = false)), null)

        model.start()

        assertEquals(listOf("Strohi (Anmeldung erforderlich)", "https://www.youtube.com/channel/UC1", "in true", "out false"), shown())
    }

    /** DEC Q146, Q148, Q100: the mail login shows its address and can be signed out; without one it can be signed in. */
    @Test
    fun theMailLoginShowsItsAddressAndItsMenuEntries() {
        fun mail() = listOf(model.mailText.get(), "in ${model.mailSignInEnabled.get()}", "out ${model.mailSignOutEnabled.get()}")
        model.start()
        val without = mail()

        accounts.overview = AccountOverview(emptyList(), "me@example.org")
        model.start()

        assertEquals(listOf("", "in true", "out false"), without)
        assertEquals(listOf("Mailversand: me@example.org", "in false", "out true"), mail())
    }

    /** DEC O1: every account or mail event reads the accounts again; other events do not. */
    @Test
    fun accountAndMailEventsReadTheAccountsAgain() {
        model.start()
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "Strohi"), authorized = true)), "me@example.org")

        listOf(EventType.QUEUE_ENTRY_CHANGED, EventType.ACCOUNT_SIGNED_IN, EventType.MAIL_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT, EventType.MAIL_SIGNED_OUT)
            .forEach { type -> publish(Event(type, "x", null, 1, Instant.EPOCH, emptyMap())) }

        assertEquals(5, accounts.calls.count { it == "accounts" })
        assertEquals(listOf("Strohi", "https://www.youtube.com/channel/UC1", "in false", "out true"), shown())
    }

    /** DEC O4 (old MainForm.cs:592): signing out calls the port on the core and then informs on the JavaFX thread. */
    @Test
    fun signingOutCallsThePortAndInforms() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "Strohi"), authorized = true)), "me@example.org")
        val informed = mutableListOf<String>()
        model.onInfo = { title, text -> informed += "$where $title: $text" }
        model.start()

        model.signOut()
        model.signOutMail()

        assertEquals(listOf("signOut UC1", "signOutMail"), accounts.calls.filter { it.startsWith("signOut") })
        assertEquals(
            listOf(
                "fx Verbindung getrennt!: Die Verbindung zum Youtube-Account wurde erfolgreich getrennt.",
                "fx Mailversand abgemeldet: Der Mailversand wurde abgemeldet.",
            ),
            informed,
        )
    }

    @Test
    fun stoppingEndsTheSubscription() {
        model.start()

        model.stop()

        assertEquals(listOf(1, 0), listOf(events.closed, events.subscribers.size))
    }

    private fun publish(event: Event) = Executor { task -> where = "core"; task.run(); where = "test" }.execute { events.publish(event) }
}
