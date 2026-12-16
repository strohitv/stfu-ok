package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.SignInKind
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

    private fun model(kind: SignInKind) = SignInModel(kind, accounts, events, messages, marking("core"), marking("fx")).apply {
        onOpen = { opened += "$where open" }
    }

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
}
