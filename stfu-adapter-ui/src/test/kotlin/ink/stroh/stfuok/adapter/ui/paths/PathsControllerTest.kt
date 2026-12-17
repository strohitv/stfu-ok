package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.scene.control.Label
import javafx.scene.control.ListView
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tab "Zu überwachende Pfade" (DEC Q161, Q163): a read-only list of WatchPathItem components, or the hint. */
class PathsControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort()
    private val ports = FakePathPorts().apply { paths += FakePathPorts.view(WatchPathId(1), "/videos/a") }
    private val model = PathListModel(
        accounts, ports, FakeTemplatePort(ports.calls), ports, FakeEventPort(), WatchPathPresenter(messages, ZoneOffset.UTC), now, now,
    )
    private val views = FxmlViews(messages) { PathsController(model) }

    @Test
    fun theTabListsTheDirectoriesInWatchPathItems() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)

        val (shown, texts) = FxThread.run {
            val root = views.load("paths")
            @Suppress("UNCHECKED_CAST")
            val list = root.lookup(".list-view") as ListView<WatchPathRow>
            val cell = list.cellFactory.call(list).apply { updateListView(list); updateIndex(0) }
            root.lookup("#notSignedIn").isVisible to (cell.graphic as WatchPathItem).childrenUnmodifiable.map { (it as Label).text }
        }

        assertEquals(false, shown)
        assertEquals(listOf("/videos/a", "Nicht überwacht", "Noch kein Video gefunden"), listOf(texts[0], texts[3], texts[4]))
    }

    /** DEC Q163: without a connected channel the tab says so. */
    @Test
    fun withoutAChannelTheTabSaysSo() {
        val (shown, text) = FxThread.run {
            val hint = views.load("paths").lookup("#notSignedIn") as Label
            hint.isVisible to hint.text
        }

        assertEquals(true to "nicht angemeldet", shown to text)
    }
}
