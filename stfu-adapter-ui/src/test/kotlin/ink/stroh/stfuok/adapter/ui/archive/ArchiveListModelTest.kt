package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * The tab "Videos, die nicht hochgeladen werden sollen" (old W1, DEC Q198-Q204). Port calls run on the core executor,
 * property changes on the JavaFX one; both run at once here and mark where.
 */
class ArchiveListModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val archive = FakeArchivePort { where == "core" }
    private val model = ArchiveListModel(accounts, archive, events, messages, ArchiveRows(ZoneId.of("Europe/Berlin")), marking("core"), marking("fx"))
    private val channel = AccountId("UC1")

    private fun row(id: Long) = ArchiveRow(ArchiveEntryId(id), "$id.mp4", "/videos/$id.mp4", "01.03.2026 18:05")

    private fun connect() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "S"), authorized = true)), null)
    }

    /** DEC Q200: without a channel the tab shows the hint, no rows and no pages; nothing reaches the archive. */
    @Test
    fun withoutAChannelNothingIsShownOrChanged() {
        archive.put(1)
        model.start()

        model.add(listOf("/videos/9.mp4"))
        model.delete(listOf(row(1)))
        model.moveBack(listOf(row(1)))

        assertFalse(model.signedIn.get())
        assertEquals(emptyList(), model.rows.toList())
        assertEquals(emptyList(), archive.calls)
        assertFalse(model.hasPrevious.get())
        assertFalse(model.hasNext.get())
    }
}
