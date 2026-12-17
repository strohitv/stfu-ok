package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tab "Zu überwachende Pfade" (DEC Q161, Q163): the connected channel's directories with mode and last file.
 * Port calls run on the core executor, property changes on the JavaFX one; both run at once here and mark where.
 */
class PathListModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val ports = FakePathPorts { where == "core" }
    private val templates = FakeTemplatePort(ports.calls) { where == "core" }
    private val presenter = WatchPathPresenter(messages, ZoneOffset.UTC)
    private val model = PathListModel(accounts, ports, templates, ports, events, presenter, marking("core"), marking("fx"))
    private val channel = AccountId("UC1")

    private fun signIn() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "Strohi"), authorized = true)), null)
    }

    /** DEC Q163: subscribe first, then read; without a connected channel nothing is listed and the hint shows. */
    @Test
    fun withoutAConnectedChannelNothingIsListed() {
        events.subscribedBefore = { ports.calls += "subscribe" }

        model.start()

        assertEquals(listOf("subscribe"), ports.calls)
        assertEquals(listOf("accounts"), accounts.calls)
        assertEquals(false to emptyList(), model.signedIn.get() to model.rows.toList())
    }

    /** DEC Q161: the channel's directories in their order, with template names and modes (fx thread only). */
    @Test
    fun theConnectedChannelsDirectoriesAreListed() {
        signIn()
        ports.paths += FakePathPorts.view(WatchPathId(2), "/videos/b", templateId = TemplateId(5))
        ports.paths += FakePathPorts.view(WatchPathId(1), "/videos/a")
        ports.paths += FakePathPorts.view(WatchPathId(3), "/other", AccountId("UC2"))
        templates.templates = listOf(TemplateSummary(TemplateId(5), "Vlog"))
        ports.modes = mapOf(WatchPathId(2) to DirectoryMode.POLLING)
        var shownOnFx = false
        model.rows.addListener(javafx.collections.ListChangeListener { shownOnFx = where == "fx" })

        model.start()

        assertEquals(listOf("list UC1", "templates UC1", "directoryModes"), ports.calls)
        assertEquals(
            listOf("/videos/b Vlog Regelmäßige Abfrage", "/videos/a Leeres Standardtemplate Nicht überwacht"),
            model.rows.map { "${it.directory} ${it.details.substringAfter("Template: ").substringBefore(" ·")} ${it.mode}" },
        )
        assertEquals(true to true, model.signedIn.get() to shownOnFx)
    }

    /** DEC Q176: a directory whose template is in the recycle bin shows "<name> (im Papierkorb)". */
    @Test
    fun aTemplateInTheRecycleBinIsShownAsSuch() {
        signIn()
        ports.paths += FakePathPorts.view(WatchPathId(1), "/videos/a", templateId = TemplateId(7))
        templates.binned = listOf(ink.stroh.stfuok.core.domain.Template(TemplateId(7), channel, name = "Alt", removedAt = Instant.EPOCH))

        model.start()

        assertEquals("Alt (im Papierkorb)", model.rows.single().details.substringAfter("Template: ").substringBefore(" ·"))
    }

    /** DEC Q155, Q159, Q162, Q163: path, mode, run and account events read again; other events do not. */
    @Test
    fun theListIsReadAgainOnPathModeRunAndAccountEvents() {
        signIn()
        model.start()
        ports.calls.clear()

        val readAgain = listOf(
            EventType.WATCH_PATH_ADDED, EventType.WATCH_PATH_CHANGED, EventType.WATCH_PATH_REMOVED, EventType.DIRECTORY_MODE_CHANGED,
            EventType.RUN_STATE_CHANGED, EventType.ACCOUNT_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT, EventType.UPLOAD_PROGRESS,
        ).map { type ->
            ports.calls.clear()
            marking("core").execute { events.publish(Event(type, "x", null, 1, Instant.EPOCH, emptyMap())) }
            "$type ${ports.calls.count { it.startsWith("list") }}"
        }

        assertEquals(
            listOf(
                "WATCH_PATH_ADDED 1", "WATCH_PATH_CHANGED 1", "WATCH_PATH_REMOVED 1", "DIRECTORY_MODE_CHANGED 1",
                "RUN_STATE_CHANGED 1", "ACCOUNT_SIGNED_IN 1", "ACCOUNT_SIGNED_OUT 1", "UPLOAD_PROGRESS 0",
            ),
            readAgain,
        )
    }
}
