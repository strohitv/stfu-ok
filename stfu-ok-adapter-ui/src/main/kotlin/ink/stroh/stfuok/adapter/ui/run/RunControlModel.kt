package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.starttimes.StartChoices
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ChangeEndAction
import ink.stroh.stfuok.core.port.inbound.ClearQueue
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartAutoUploader
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executor

/**
 * The run controls of the queue tab (old W1, DEC Q205-Q214, U1-U6): the AutoUploader and the queue, each started and
 * stopped on its own, a button for both, the end action and the programs to wait for. Port calls run on [core]
 * (DEC Q31h), the properties change on [fx] only.
 */
class RunControlModel(
    private val accounts: AccountPort,
    private val runs: RunControlPort,
    private val queue: QueuePort,
    private val events: EventPort,
    private val messages: UiMessages,
    zone: ZoneId,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val state: ObjectProperty<RunState> = SimpleObjectProperty(RunState.STOPPED)

    /** False without a connected channel: nothing can be started (DEC Q211). */
    val signedIn: BooleanProperty = SimpleBooleanProperty(false)

    /** "Der AutoUploader ist gestoppt" or "... läuft ..." (old W1). */
    val autoUploaderText: StringProperty = SimpleStringProperty("")

    /** The queue's state text (old W1, DEC Q210). */
    val queueText: StringProperty = SimpleStringProperty("")

    /** "AutoUploader starten" and "Erweitert..." (DEC U4). */
    val canStartAutoUploader: BooleanProperty = SimpleBooleanProperty(false)
    val canStopAutoUploader: BooleanProperty = SimpleBooleanProperty(false)
    val canStartQueue: BooleanProperty = SimpleBooleanProperty(false)
    val canStopQueue: BooleanProperty = SimpleBooleanProperty(false)

    /** "Nach dem aktuellen Upload beenden" while the queue uploads (DEC Q210). */
    val canFinish: BooleanProperty = SimpleBooleanProperty(false)

    /** The third button (DEC U5): "Alles starten" or "Alles stoppen". */
    val allText: StringProperty = SimpleStringProperty("")
    val canAll: BooleanProperty = SimpleBooleanProperty(false)

    /** "Am Ende:" (old W1, DEC Q207, V3): the old three, the command line and the script. */
    val endActions: List<EndAction> = EndAction.entries
    val endAction: ObjectProperty<EndAction> = SimpleObjectProperty(EndAction.NOTHING)

    /** "Programmenden abwarten", enabled only with an end action (old W1). */
    val waitForPrograms: BooleanProperty = SimpleBooleanProperty(false)
    val canWaitForPrograms: BooleanProperty = SimpleBooleanProperty(false)

    /** The process ids to wait for (DEC Q14); JavaFX thread only. */
    var programs: Set<Long> = emptySet()
        private set

    /** A shutdown waits (DEC Q47b, Q209): its text and "Herunterfahren abbrechen". */
    val shutdownPending: BooleanProperty = SimpleBooleanProperty(false)
    val shutdownText: StringProperty = SimpleStringProperty("")

    /** Shows a German error text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    private var subscription: Subscription? = null
    private val clockTime = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(zone)

    /** True while one user change adjusts the other controls, so it is sent once. */
    private var adjusting = false

    init {
        endAction.addListener { _, _, action ->
            canWaitForPrograms.set(action != EndAction.NOTHING)
            if (action == EndAction.NOTHING) adjust { waitForPrograms.set(false) }
            sendChange()
        }
        waitForPrograms.addListener { _, _, waiting ->
            if (!waiting && programs.isNotEmpty()) {
                programs = emptySet()
                sendChange()
            }
        }
    }

    private fun adjust(change: () -> Unit) {
        adjusting = true
        try {
            change()
        } finally {
            adjusting = false
        }
    }

    /** While the queue uploads, the run takes the change at once (DEC Q208, U6). */
    private fun sendChange() {
        if (adjusting || state.get() !in UPLOADS) return
        sendWithEnd { end, pids -> runs.changeEndAction(caller, ChangeEndAction(end, pids)) }
    }

    fun endActionName(action: EndAction): String = messages.text("run.endAction.${action.name}")

    /** The choice of the dialog "Prozesse wählen"; none chosen unticks "Programmenden abwarten" (old W10). */
    fun choosePrograms(chosen: Set<Long>) {
        programs = chosen
        if (chosen.isEmpty()) adjust { waitForPrograms.set(false) }
        sendChange()
    }

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { if (it.type in READ_AGAIN) read() } as? UseCaseResult.Success)?.value
        read()
    }

    /** Ends following the events, when the view closes. */
    fun stop() = core.execute {
        subscription?.close()
        subscription = null
    }

    /** "AutoUploader starten": watches without starting the queue (DEC U2). */
    fun startAutoUploader() = sendWithEnd { end, pids -> runs.startAutoUploader(caller, StartAutoUploader(end, programs = pids, startQueue = false)) }

    /** "Erweitert...": the same with the choices of the start-times dialog (DEC Q186, U4). */
    fun startAutoUploader(choices: StartChoices) = sendWithEnd { end, pids ->
        runs.startAutoUploader(
            caller,
            StartAutoUploader(end, choices.ignoredThisTime, choices.startOptions, choices.defaultStartOptions, pids, startQueue = false),
        )
    }

    /** "AutoUploader stoppen" (DEC U3). */
    fun stopAutoUploader() = send { runs.stopAutoUploader(caller) }

    /** "Warteschlange starten"; joins a watching AutoUploader (DEC U2). */
    fun startQueue() = sendWithEnd { end, pids -> runs.startQueue(caller, StartQueue(end, pids)) }

    /** "Warteschlange stoppen" (DEC U3). */
    fun stopQueue() = send { runs.stopQueue(caller) }

    /** One entry for "Warteschlange starten" and "stoppen" (KB2 P2, the tray KB4): stops what runs, else starts. */
    fun toggleQueue() = if (canStopQueue.get()) stopQueue() else startQueue()

    /** The same for the AutoUploader. */
    fun toggleAutoUploader() = if (canStopAutoUploader.get()) stopAutoUploader() else startAutoUploader()

    /** "Nach dem aktuellen Upload beenden" (DEC Q47e, Q210). */
    fun finishThenStop() = send { runs.finishThenStop(caller) }

    /** The third button (DEC U5): stops both while both run, else starts what does not run. */
    fun all() = when (state.get()) {
        in STOPS_ALL -> send { runs.stop(caller) }
        RunState.WATCHING -> startQueue()
        else -> sendWithEnd { end, pids -> runs.startAutoUploader(caller, StartAutoUploader(end, programs = pids)) }
    }

    /** "x" after the question (DEC Q216, W2): every entry of the connected channel leaves the queue. */
    fun clearQueue() = core.execute {
        val channel = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
            ?: return@execute
        val result = queue.clear(caller, ClearQueue(channel))
        if (result is UseCaseResult.Failure) fx.execute { onError(messages.text(result.error.message)) }
    }

    /** "Herunterfahren abbrechen" (DEC Q47b). */
    fun cancelShutdown() = send { runs.cancelEndAction(caller) }

    /** Takes the end action and programs on the JavaFX thread, then runs [command] with them on the core executor. */
    private fun sendWithEnd(command: (EndAction, Set<Long>) -> UseCaseResult<RunStatus>) {
        val end = endAction.get()
        val pids = programs
        send { command(end, pids) }
    }

    /** Runs [command] on the core executor. */
    private fun send(command: () -> UseCaseResult<RunStatus>) = core.execute {
        val result = command()
        if (result is UseCaseResult.Failure) fx.execute { onError(messages.text(result.error.message)) }
    }

    /** On the core executor. */
    private fun read() {
        val connected = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.any { it.authorized } == true
        val status = (runs.status(caller) as? UseCaseResult.Success)?.value ?: return
        fx.execute { show(connected, status) }
    }

    private fun show(connected: Boolean, status: RunStatus) {
        signedIn.set(connected)
        state.set(status.state)
        val watching = status.state in WATCHES
        canStartAutoUploader.set(connected && status.state in setOf(RunState.STOPPED, RunState.QUEUE_ONLY))
        canStopAutoUploader.set(watching)
        canStartQueue.set(connected && status.state in setOf(RunState.STOPPED, RunState.WATCHING))
        canStopQueue.set(status.state in UPLOADS || status.state == RunState.FINISHING)
        canFinish.set(status.state in UPLOADS)
        val due = status.endActionDueAt
        shutdownPending.set(due != null)
        shutdownText.set(due?.let { messages.text("run.shutdown.pending", clockTime.format(it)) }.orEmpty())
        val stopsAll = status.state in STOPS_ALL
        allText.set(messages.text(if (stopsAll) "run.all.stop" else "run.all.start"))
        canAll.set(stopsAll || connected)
        autoUploaderText.set(messages.text(if (watching) "run.autoUploader.running" else "run.autoUploader.stopped"))
        queueText.set(
            messages.text(
                when (status.state) {
                    in UPLOADS -> "run.queue.running"
                    RunState.FINISHING -> "run.queue.finishing"
                    else -> "run.queue.stopped"
                },
            ),
        )
    }

    private companion object {
        val WATCHES = setOf(RunState.AUTO_UPLOADER, RunState.WATCHING)
        val UPLOADS = setOf(RunState.QUEUE_ONLY, RunState.AUTO_UPLOADER)
        val STOPS_ALL = setOf(RunState.AUTO_UPLOADER, RunState.FINISHING)
        val READ_AGAIN = setOf(EventType.RUN_STATE_CHANGED, EventType.END_ACTION_PENDING, EventType.ACCOUNT_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT)
    }
}
