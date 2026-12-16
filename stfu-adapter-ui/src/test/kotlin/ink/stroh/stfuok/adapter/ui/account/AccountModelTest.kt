package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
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
}
