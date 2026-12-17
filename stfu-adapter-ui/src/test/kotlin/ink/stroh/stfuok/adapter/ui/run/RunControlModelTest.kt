package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The run controls of the queue tab (old W1, DEC Q205-Q214, U1-U6). Port calls run on the core executor, property
 * changes on the JavaFX one; both run at once here and mark where.
 */
class RunControlModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val runs = RecordingRunControl { where == "core" }
    private val model = RunControlModel(accounts, runs, events, messages, ZoneId.of("Europe/Berlin"), marking("core"), marking("fx"))

    private fun connect() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }

    private fun publish(type: EventType) = marking("core").execute { events.publish(Event(type, "run", null, 1, Instant.EPOCH, emptyMap())) }

    /** Subscribes first, then reads; run and account events read again; stop ends the subscription. */
    @Test
    fun theModelFollowsTheRunAndTheChannel() {
        events.subscribedBefore = { runs.calls += "subscribe" }
        model.start()
        val first = model.state.get() to model.signedIn.get()
        connect()
        publish(EventType.ACCOUNT_SIGNED_IN)
        runs.status = RunStatus(RunState.QUEUE_ONLY)
        publish(EventType.RUN_STATE_CHANGED)
        val running = model.state.get() to model.signedIn.get()
        runs.status = RunStatus(RunState.STOPPED)
        publish(EventType.QUEUE_ENTRY_ADDED)

        model.stop()

        assertEquals(listOf(RunState.STOPPED to false, RunState.QUEUE_ONLY to true), listOf(first, running))
        assertEquals(RunState.QUEUE_ONLY, model.state.get())
        assertEquals(listOf("subscribe"), runs.calls)
        assertEquals(1, events.closed)
    }
}
