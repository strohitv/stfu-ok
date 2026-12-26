package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TableView
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tab "Videos, die nicht hochgeladen werden sollen" (old W1, DEC Q198-Q204). */
class ArchiveControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort()
    private val archive = FakeArchivePort()
    private val events = FakeEventPort()
    private val model = ArchiveListModel(accounts, archive, events, messages, ArchiveRows(ZoneId.of("Europe/Berlin")), now, now)
    private val asked = mutableListOf<String>()
    private var chosen = listOf<String>()
    private val files = VideoFiles { _, title, allFiles -> asked += "$title | $allFiles"; chosen }
    private val shownErrors = mutableListOf<String>()
    private val views = FxmlViews(messages) { ArchiveController(model, files) { shownErrors += it } }

    private fun connect() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }

    @Suppress("UNCHECKED_CAST")
    private fun Parent.table() = lookup("#table") as TableView<ArchiveRow>

    /** Video, Pfad, Archiviert am; the page text; no hint with a channel. */
    @Test
    fun theTabShowsTheEntriesInATable() {
        connect()
        archive.put(1, title = "Folge 1")

        val shown = FxThread.run {
            val root = views.load("archive")
            val table = root.table()
            val cells = table.columns.map { it.getCellData(0) }
            listOf(table.columns.map { it.text }, cells, (root.lookup("#pageText") as Label).text, root.lookup("#notSignedIn").isVisible)
        }

        assertEquals(
            listOf(listOf("Video", "Pfad", "Archiviert am"), listOf("Folge 1", "/videos/1.mp4", "01.03.2026 18:05"), "Seite 1 von 1", false),
            shown,
        )
    }

    private fun Parent.button(id: String) = lookup("#$id") as Button

    /** Old W1: "In Warteschlange verschieben" and "Aus Archiv löschen" only with a selection, several rows at once. */
    @Test
    fun moveBackAndDeleteActOnTheSelectedRows() {
        connect()
        (1L..4L).forEach { archive.put(it) }

        val enabled = FxThread.run {
            val root = views.load("archive")
            val before = listOf(root.button("moveBackButton"), root.button("deleteButton")).map { !it.isDisable }
            root.table().selectionModel.selectIndices(0, 1)
            val selected = listOf(root.button("moveBackButton"), root.button("deleteButton")).map { !it.isDisable }
            root.button("moveBackButton").fire()
            root.table().selectionModel.clearAndSelect(2)
            root.button("deleteButton").fire()
            before + selected
        }

        assertEquals(listOf(false, false, true, true), enabled)
        assertEquals(listOf("moveBack 1", "moveBack 2", "delete 3"), archive.calls.filterNot { it.startsWith("list") })
    }

    /** KB2 test 23, P8: Del in the table deletes the selected videos, as the button does; with none selected nothing. */
    @Test
    fun deleteRemovesTheSelectedRows() {
        connect()
        (1L..3L).forEach { archive.put(it) }

        FxThread.run {
            val table = views.load("archive").table()
            ink.stroh.stfuok.adapter.ui.keys.Keys.press(table, javafx.scene.input.KeyCode.DELETE)
            table.selectionModel.selectIndices(0, 2)
            ink.stroh.stfuok.adapter.ui.keys.Keys.press(table, javafx.scene.input.KeyCode.DELETE)
        }

        assertEquals(listOf("delete 1", "delete 3"), archive.calls.filterNot { it.startsWith("list") })
    }

    /** Old W1: "Video hinzufügen" asks for files ("Videos zum ignorieren hinzufügen", all files); cancelling adds nothing. */
    @Test
    fun addAsksForFilesAndAddsThem() {
        connect()

        FxThread.run {
            val root = views.load("archive")
            root.button("addButton").fire()
            chosen = listOf("/videos/a.mp4", "/videos/b.mp4")
            root.button("addButton").fire()
        }

        assertEquals(List(2) { "Videos zum ignorieren hinzufügen | Alle Dateien" }, asked)
        assertEquals(listOf("add UC1 [/videos/a.mp4, /videos/b.mp4]"), archive.calls.filterNot { it.startsWith("list") })
    }

    /** DEC Q201: "Zurück" and "Weiter" only where a page exists; they show that page. */
    @Test
    fun thePagingButtonsShowTheOtherPages() {
        connect()
        (1L..60L).forEach { archive.put(it) }

        val shown = FxThread.run {
            val root = views.load("archive")
            fun state() = "${(root.lookup("#pageText") as Label).text} ${!root.button("previousButton").isDisable} ${!root.button("nextButton").isDisable}"
            val first = state()
            root.button("nextButton").fire()
            val second = state()
            root.button("previousButton").fire()
            listOf(first, second, state())
        }

        assertEquals(listOf("Seite 1 von 2 false true", "Seite 2 von 2 true false", "Seite 1 von 2 false true"), shown)
    }

    /** DEC Q200: without a channel the hint shows and nothing can be added or paged. */
    @Test
    fun withoutAChannelTheHintShowsAndTheButtonsAreDisabled() {
        val shown = FxThread.run {
            val root = views.load("archive")
            listOf(root.lookup("#notSignedIn").isVisible) + listOf("addButton", "previousButton", "nextButton").map { root.button(it).isDisable }
        }

        assertEquals(listOf(true, true, true, true), shown)
    }

    /** DEC Q203: the failures come in one message box. */
    @Test
    fun failuresAreShownInAMessageBox() {
        connect()
        (1L..2L).forEach { archive.put(it) }
        archive.refusals[ink.stroh.stfuok.core.domain.ArchiveEntryId(2)] =
            ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("2"))

        FxThread.run {
            val root = views.load("archive")
            root.table().selectionModel.selectAll()
            root.button("deleteButton").fire()
        }

        val failure = "/videos/2.mp4: " + messages.text("error.archiveEntryNotFound", "2")
        assertEquals(listOf(messages.text("archive.failed", failure)), shownErrors)
    }

    /** The tab follows the events only while it is in a scene. */
    @Test
    fun leavingTheSceneStopsFollowingTheEvents() {
        connect()

        val closed = FxThread.run {
            val scene = javafx.scene.Scene(views.load("archive"))
            scene.root = javafx.scene.layout.Pane()
            events.closed
        }

        assertEquals(1, closed)
    }
}
