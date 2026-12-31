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
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import java.time.Instant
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

    /** DEC Q200, Q201: subscribes first, then reads the first page of 50 of the connected channel only, on the JavaFX thread. */
    @Test
    fun withAChannelTheFirstPageOfItsEntriesIsShown() {
        connect()
        events.subscribedBefore = { archive.calls += "subscribe" }
        archive.put(1, title = "Folge 1")
        archive.put(2, account = "UC2")
        archive.put(3)
        val changedIn = mutableListOf<String>()
        model.rows.addListener(javafx.collections.ListChangeListener { changedIn += where })

        model.start()

        assertEquals(true, model.signedIn.get())
        assertEquals(listOf("subscribe", "list UC1 0 50"), archive.calls)
        assertEquals(listOf("Folge 1 | /videos/1.mp4", "3.mp4 | /videos/3.mp4"), model.rows.map { "${it.video} | ${it.path}" })
        assertEquals(listOf("fx"), changedIn)
    }

    private fun paging() = "${model.pageText.get()} ${model.hasPrevious.get()} ${model.hasNext.get()} ${model.rows.firstOrNull()?.id?.value}"

    /** DEC Q201: "Seite x von y" (at least one page), previous and next only where a page exists, each reads its page. */
    @Test
    fun theTabPagesThroughTheArchive() {
        connect()
        (1L..120L).forEach { archive.put(it) }

        model.start()
        val first = paging()
        model.next()
        val second = paging()
        model.next()
        val third = paging()
        model.next()
        model.previous()
        val back = paging()

        assertEquals(
            listOf("Seite 1 von 3 false true 1", "Seite 2 von 3 true true 51", "Seite 3 von 3 true false 101", "Seite 2 von 3 true true 51"),
            listOf(first, second, third, back),
        )
        assertEquals(listOf("list UC1 0 50", "list UC1 50 50", "list UC1 100 50", "list UC1 50 50"), archive.calls)
    }

    @Test
    fun anEmptyArchiveHasOnePage() {
        connect()

        model.start()

        assertEquals("Seite 1 von 1 false false null", paging())
    }

    private fun publish(type: EventType) = marking("core").execute { events.publish(Event(type, "x", null, 1, Instant.EPOCH, emptyMap())) }

    /** Archive and account events read the shown page again; a page that no longer exists falls back to the last one. */
    @Test
    fun archiveAndAccountEventsReadThePageAgain() {
        connect()
        (1L..60L).forEach { archive.put(it) }
        model.start()
        model.next()
        archive.entries.removeIf { it.id.value > 50 }
        archive.calls.clear()

        publish(EventType.ARCHIVE_ENTRY_REMOVED)
        val fellBack = paging()
        publish(EventType.QUEUE_ENTRY_ADDED)
        archive.put(61)
        publish(EventType.ARCHIVE_ENTRY_ADDED)
        val added = paging()
        accounts.overview = AccountOverview(emptyList(), null)
        publish(EventType.ACCOUNT_SIGNED_OUT)

        assertEquals("Seite 1 von 1 false false 1", fellBack)
        assertEquals("Seite 1 von 2 false true 1", added)
        assertEquals(listOf("list UC1 50 50", "list UC1 0 50", "list UC1 0 50"), archive.calls)
        assertFalse(model.signedIn.get())
        assertEquals(emptyList(), model.rows.toList())
    }

    /** "Video hinzufügen" (DEC Q24a, Q24b): the chosen files go into the connected channel's archive. */
    @Test
    fun chosenFilesAreAddedForTheChannel() {
        connect()
        model.start()
        archive.calls.clear()

        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))

        assertEquals(listOf("add UC1 [/videos/a.mp4, /videos/b.mp4]"), archive.calls)
    }

    /** A refused add shows its German text on the JavaFX thread. */
    @Test
    fun aRefusedAddShowsTheError() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        connect()
        model.start()
        val refusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CONTROL_QUEUE"))
        archive.addRefusal = refusal

        model.add(listOf("/videos/a.mp4"))

        assertEquals(listOf("fx ${messages.text(refusal.message)}"), errors)
    }

    /** DEC Q203: one call per selected entry in list order, no confirmation; failures are skipped and listed in one message. */
    @Test
    fun deletingHandlesEverySelectedEntryAndListsTheFailuresOnce() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        connect()
        (1L..3L).forEach { archive.put(it) }
        model.start()
        archive.refusals[ArchiveEntryId(2)] = UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("2"))
        archive.calls.clear()

        model.delete(listOf(row(1), row(2), row(3)))

        assertEquals(listOf("delete 1", "delete 2", "delete 3"), archive.calls)
        assertEquals(listOf(2L), archive.entries.map { it.id.value })
        val failure = "/videos/2.mp4: " + messages.text("error.archiveEntryNotFound", "2")
        assertEquals(listOf("fx " + messages.text("archive.failed", failure)), errors)
    }

    /** "In Warteschlange verschieben" (DEC Q22h, Q40, Q203): the same rule as deleting. */
    @Test
    fun movingBackHandlesEverySelectedEntryAndListsTheFailuresOnce() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        connect()
        (1L..3L).forEach { archive.put(it) }
        model.start()
        archive.refusals[ArchiveEntryId(1)] = UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("1"))
        archive.refusals[ArchiveEntryId(3)] = UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("3"))
        archive.calls.clear()

        model.moveBack(listOf(row(1), row(2), row(3)))

        assertEquals(listOf("moveBack 1", "moveBack 2", "moveBack 3"), archive.calls)
        assertEquals(listOf(1L, 3L), archive.entries.map { it.id.value })
        val failures = listOf(1, 3).joinToString("\n") { "/videos/$it.mp4: " + messages.text("error.archiveEntryNotFound", "$it") }
        assertEquals(listOf("fx " + messages.text("archive.failed", failures)), errors)
    }

    /** When the view leaves its scene, the model stops following the events. */
    @Test
    fun stoppingEndsTheSubscription() {
        connect()
        model.start()

        model.stop()

        assertEquals(1, events.closed)
        assertEquals(emptyList(), events.subscribers.toList())
    }
}
