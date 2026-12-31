package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.run.RecordingRunControl
import ink.stroh.stfuok.adapter.ui.run.RunControlModel
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB4 tests 5 and 6, DEC X8, Q345 a: the tray icon's menu of stfu-ok. */
class AppTrayMenuTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val runs = RecordingRunControl()
    private val events = FakeEventPort()
    private val model = RunControlModel(accounts, runs, FakeQueuePort(), events, messages, ZoneOffset.UTC, now, now)
    private val calls = mutableListOf<String>()
    private val menu = AppTrayMenu(messages, model, open = { calls += "open" }, quit = { calls += "quit" })

    private fun running(state: RunState) {
        runs.status = RunStatus(state)
        events.publish(Event(EventType.RUN_STATE_CHANGED, "run", null, 1, Instant.EPOCH, emptyMap()))
    }

    private fun shown() = menu.entries().map { "${it.label}=${it.enabled}" }

    /** Test 5: the entries in order; their texts and enabling follow the run state, as the Uploads menu does. */
    @Test
    fun theEntriesFollowTheRunState() {
        val states = FxThread.run {
            model.start()
            val stopped = shown()
            running(RunState.AUTO_UPLOADER)
            stopped to shown()
        }

        assertEquals(
            listOf("Fenster anzeigen=true", "Alles starten=true", "Warteschlange starten=true", "AutoUploader starten=true", "Beenden=true"),
            states.first,
        )
        assertEquals(
            listOf("Fenster anzeigen=true", "Alles stoppen=true", "Warteschlange stoppen=true", "AutoUploader stoppen=true", "Beenden=true"),
            states.second,
        )
    }

    /** Test 6: each entry does what its menu entry does. */
    @Test
    fun eachEntryDoesWhatItsMenuEntryDoes() {
        FxThread.run {
            model.start()
            menu.entries().forEach { it.action() }
        }

        assertEquals(listOf("open", "quit"), calls)
        assertEquals(
            listOf(
                "startAutoUploader NOTHING [] queue=true ignored=[] options=[]", "startQueue NOTHING []",
                "startAutoUploader NOTHING [] queue=false ignored=[] options=[]",
            ),
            runs.calls,
        )
    }
}
