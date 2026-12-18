package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.starttimes.StartChoices
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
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
    private val queue = ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort { where == "core" }
    private val model = RunControlModel(accounts, runs, queue, events, messages, ZoneId.of("Europe/Berlin"), marking("core"), marking("fx"))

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

    private fun inState(state: RunState) {
        runs.status = RunStatus(state)
        publish(EventType.RUN_STATE_CHANGED)
    }

    /** Old W1 texts (MainForm.cs:435-510); FINISHING gets a new one (DEC Q210). */
    @Test
    fun theStateTextsFollowTheRun() {
        model.start()

        val texts = RunState.entries.map { state -> inState(state); "$state: ${model.autoUploaderText.get()} | ${model.queueText.get()}" }

        val stopped = "Der AutoUploader ist gestoppt"
        val watching = "Der AutoUploader läuft und fügt gefundene Videos automatisch hinzu"
        assertEquals(
            listOf(
                "STOPPED: $stopped | Die Warteschlange ist gestoppt",
                "QUEUE_ONLY: $stopped | Die Warteschlange wird abgearbeitet",
                "AUTO_UPLOADER: $watching | Die Warteschlange wird abgearbeitet",
                "FINISHING: $stopped | Die Warteschlange wird nach dem aktuellen Upload beendet",
                "WATCHING: $watching | Die Warteschlange ist gestoppt",
            ),
            texts,
        )
    }

    private fun enabled() = listOf(
        model.canStartAutoUploader, model.canStopAutoUploader, model.canStartQueue, model.canStopQueue, model.canFinish,
    ).joinToString("") { if (it.get()) "1" else "0" }

    /** DEC U4: start AutoUploader / Erweitert, stop AutoUploader, start queue, stop queue, finish-then-stop. */
    @Test
    fun theButtonsAreEnabledPerStateAndChannel() {
        model.start()
        val withoutChannel = RunState.entries.map { inState(it); "$it ${enabled()}" }
        connect()

        val withChannel = RunState.entries.map { inState(it); "$it ${enabled()}" }

        assertEquals(listOf("STOPPED 00000", "QUEUE_ONLY 00011", "AUTO_UPLOADER 01011", "FINISHING 00010", "WATCHING 01000"), withoutChannel)
        assertEquals(listOf("STOPPED 10100", "QUEUE_ONLY 10011", "AUTO_UPLOADER 01011", "FINISHING 00010", "WATCHING 01100"), withChannel)
    }

    /** DEC U2, U4, Q186: the AutoUploader alone, or with the start-times dialog's choices; stopping it alone. */
    @Test
    fun theAutoUploaderStartsAndStopsOnItsOwn() {
        connect()
        model.start()
        val choices = StartChoices(
            setOf(WatchPathId(1)), mapOf(WatchPathId(2) to StartOptions(uploadPrivate = true)), StartOptions(),
        )

        model.startAutoUploader()
        model.startAutoUploader(choices)
        model.stopAutoUploader()

        assertEquals(
            listOf(
                "startAutoUploader NOTHING [] queue=false ignored=[] options=[]",
                "startAutoUploader NOTHING [] queue=false ignored=[1] options=[2]",
                "stopAutoUploader",
            ),
            runs.calls,
        )
    }

    /** DEC U3, Q210: the queue starts, stops and finishes its job on its own. */
    @Test
    fun theQueueStartsAndStopsOnItsOwn() {
        connect()
        model.start()

        model.startQueue()
        model.stopQueue()
        model.finishThenStop()

        assertEquals(listOf("startQueue NOTHING []", "stopQueue", "finishThenStop"), runs.calls)
    }

    /** DEC U5: the third button stops both while both run, else starts what does not run; starting needs a channel. */
    @Test
    fun theThirdButtonStartsOrStopsBoth() {
        model.start()
        val withoutChannel = RunState.entries.map { inState(it); "$it ${model.allText.get()} ${model.canAll.get()}" }
        connect()

        val acted = RunState.entries.map { state ->
            inState(state)
            runs.calls.clear()
            model.all()
            "$state ${model.allText.get()} ${model.canAll.get()} ${runs.calls}"
        }

        assertEquals(
            listOf(
                "STOPPED Alles starten false", "QUEUE_ONLY Alles starten false", "AUTO_UPLOADER Alles stoppen true",
                "FINISHING Alles stoppen true", "WATCHING Alles starten false",
            ),
            withoutChannel,
        )
        assertEquals(
            listOf(
                "STOPPED Alles starten true [startAutoUploader NOTHING [] queue=true ignored=[] options=[]]",
                "QUEUE_ONLY Alles starten true [startAutoUploader NOTHING [] queue=true ignored=[] options=[]]",
                "AUTO_UPLOADER Alles stoppen true [stop]",
                "FINISHING Alles stoppen true [stop]",
                "WATCHING Alles starten true [startQueue NOTHING []]",
            ),
            acted,
        )
    }

    /** Old W1 (MainForm.cs:816-880, DEC Q212): programs only with an end action; "Nichts tun" clears them. */
    @Test
    fun theProgramsGoWithAnEndAction() {
        val names = model.endActions.map(model::endActionName)
        val withoutAction = model.canWaitForPrograms.get()
        model.endAction.set(EndAction.SHUT_DOWN)
        val withAction = model.canWaitForPrograms.get()
        model.waitForPrograms.set(true)
        model.choosePrograms(setOf(7L, 8L))
        val chosen = model.programs to model.waitForPrograms.get()
        model.choosePrograms(emptySet())
        val noneChosen = model.programs to model.waitForPrograms.get()
        model.waitForPrograms.set(true)
        model.choosePrograms(setOf(7L))

        model.endAction.set(EndAction.NOTHING)

        assertEquals("Nichts tun", names.first())
        assertEquals(listOf(false, true), listOf(withoutAction, withAction))
        assertEquals(setOf(7L, 8L) to true, chosen)
        assertEquals(emptySet<Long>() to false, noneChosen)
        assertEquals(emptySet<Long>() to false, model.programs to model.waitForPrograms.get())
        assertEquals(false, model.canWaitForPrograms.get())
    }

    /** DEC Q47d: every start takes the chosen end action and programs. */
    @Test
    fun everyStartTakesTheEndActionAndThePrograms() {
        connect()
        model.start()
        model.endAction.set(EndAction.SHUT_DOWN)
        model.waitForPrograms.set(true)
        model.choosePrograms(setOf(7L))

        model.startAutoUploader()
        model.startQueue()
        model.all()

        assertEquals(
            listOf(
                "startAutoUploader SHUT_DOWN [7] queue=false ignored=[] options=[]",
                "startQueue SHUT_DOWN [7]",
                "startAutoUploader SHUT_DOWN [7] queue=true ignored=[] options=[]",
            ),
            runs.calls,
        )
    }

    /** DEC Q211: a refusal shows its German text on the JavaFX thread. */
    @Test
    fun aRefusalShowsItsText() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        connect()
        model.start()
        val refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.NO_ACTIVE_DIRECTORY)
        runs.refusal = refusal

        model.startAutoUploader()

        assertEquals(listOf("fx ${messages.text(refusal.message)}"), errors)
    }

    /** DEC Q208, U6: while the queue uploads, each change of end action or programs is sent once; otherwise none. */
    @Test
    fun changesDuringAnUploadAreSent() {
        connect()
        model.start()
        inState(RunState.QUEUE_ONLY)

        model.endAction.set(EndAction.SHUT_DOWN)
        model.waitForPrograms.set(true)
        model.choosePrograms(setOf(7L))
        model.endAction.set(EndAction.NOTHING)
        inState(RunState.STOPPED)
        model.endAction.set(EndAction.CLOSE_PROGRAM)

        assertEquals(listOf("changeEndAction SHUT_DOWN []", "changeEndAction SHUT_DOWN [7]", "changeEndAction NOTHING []"), runs.calls)
    }

    /** DEC Q47b, Q209: a waiting shutdown shows its time in the system zone and can be cancelled. */
    @Test
    fun aWaitingShutdownCanBeCancelled() {
        model.start()
        val before = model.shutdownPending.get()
        runs.status = RunStatus(RunState.STOPPED, EndAction.SHUT_DOWN, Instant.parse("2026-03-01T17:05:30Z"))
        publish(EventType.END_ACTION_PENDING)
        val pending = model.shutdownPending.get() to model.shutdownText.get()

        model.cancelShutdown()
        runs.status = RunStatus(RunState.STOPPED)
        publish(EventType.RUN_STATE_CHANGED)

        assertEquals(false, before)
        assertEquals(true to "Der Computer wird um 18:05:30 heruntergefahren.", pending)
        assertEquals(listOf("cancelEndAction"), runs.calls)
        assertEquals(false, model.shutdownPending.get())
    }

    /** DEC V3: the command line and the script are end actions too; the programs can be waited for with them. */
    @Test
    fun theCommandAndTheScriptAreEndActions() {
        val names = model.endActions.map(model::endActionName)
        model.endAction.set(EndAction.RUN_COMMAND)
        val withCommand = model.canWaitForPrograms.get()
        model.endAction.set(EndAction.RUN_SCRIPT)

        assertEquals(listOf("Nichts tun", "Programm schließen", "Herunterfahren", "Befehl ausführen", "Skript ausführen"), names)
        assertEquals(listOf(true, true), listOf(withCommand, model.canWaitForPrograms.get()))
    }

    /** DEC Q120, I4: "Befehl ausführen" without a command line is refused with its German text. */
    @Test
    fun aMissingCommandIsRefusedInGerman() {
        val errors = mutableListOf<String>()
        model.onError = { errors += it }
        connect()
        model.start()
        model.endAction.set(EndAction.RUN_COMMAND)
        runs.refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.END_COMMAND_MISSING)

        model.startQueue()

        assertEquals(listOf("startQueue RUN_COMMAND []"), runs.calls)
        assertEquals(listOf("Für die Aktion am Ende ist keine Befehlszeile eingetragen."), errors)
    }

    /** DEC Q216, W2: "x" clears the channel's queue; a refusal shows its text. */
    @Test
    fun clearingTheQueueClearsTheChannelsEntries() {
        val errors = mutableListOf<String>()
        model.onError = { errors += it }
        connect()
        model.start()

        model.clearQueue()

        assertEquals(listOf("clear UC1"), queue.calls.filter { it.startsWith("clear") })
        assertEquals(emptyList(), errors)
    }
}
