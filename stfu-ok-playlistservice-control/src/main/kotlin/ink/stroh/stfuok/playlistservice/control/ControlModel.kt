package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.setup.SetupKind
import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.awt.Desktop
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The control program's window model (DEC Q302, PS7c): the state line of the [target] service. [check] runs on
 * [worker] (it may wait for the service), the properties change on [fx]; while shown the state is read every 10 s.
 * Start, stop and the log folder exist only for the service on this computer (DEC Q314 c).
 */
class ControlModel(
    private var texts: ControlTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val ticker: Ticker,
    private val target: () -> ServiceTarget,
    /** Opens a folder in the file manager (java.awt.Desktop in the app); throws when it cannot. */
    private val folders: (Path) -> Unit = { Desktop.getDesktop().open(it.toFile()) },
    private val starter: ServiceStarter? = null,
    private val clients: ((PlaylistServiceConnection) -> PlaylistServiceClient)? = null,
    /** PS9 item 13: the system's service manager, when the service is set up with it. */
    private val setup: ServiceSetup? = null,
    /** PS9 item 34: what the service manager runs (the service JAR as for "Starten"); null: it cannot be set up. */
    private val command: () -> ServiceCommand? = { null },
    /** PS11 (DEC Q373 a): the settings' "Beim Öffnen des Fensters starten", read when the window opens. */
    private val startWithWindow: () -> Boolean = { false },
    private val check: (ServiceTarget) -> LocalServiceState,
) {
    val state: StringProperty = SimpleStringProperty("")
    val localActions: BooleanProperty = SimpleBooleanProperty()

    /** The service runs: Strg+U stops it, else starts it (KB3 test 40). */
    val running: BooleanProperty = SimpleBooleanProperty()

    /** PS9 item 34: the setup actions the service on this computer offers now. */
    val setupActions: ObservableList<SetupAction> = FXCollections.observableArrayList()

    enum class SetupAction(val textKey: String) {
        SET_UP_USER("setup.setUpUser"),
        SET_UP_SYSTEM("setup.setUpSystem"),
        SWITCH_TO_SYSTEM("setup.switchToSystem"),
        SWITCH_TO_USER("setup.switchToUser"),
        REMOVE("setup.remove"),
        RENEW("setup.renew"),
    }

    private var ticking: AutoCloseable? = null

    /** Shows a message on the JavaFX thread (an information dialog in the app). */
    var tell: (String) -> Unit = {}

    /** Asks a yes/no question on the JavaFX thread. */
    var ask: (String) -> Boolean = { false }

    /** DEC X5: the texts of another language; the state line is read again. */
    fun switchTexts(texts: ControlTexts) {
        this.texts = texts
        refresh()
    }

    private var shownBefore = false

    fun shown() {
        if (!shownBefore) {
            shownBefore = true
            if (startWithWindow()) start()
        }
        refresh()
        ticking = ticker.every(PERIOD) { refresh() }
    }

    fun hidden() {
        ticking?.close()
        ticking = null
    }

    fun refresh() = worker.execute {
        val shown = target()
        val current = check(shown)
        val actions = if (shown is ServiceTarget.Local) offeredSetupActions() else emptyList()
        fx.execute {
            state.set(current.text(texts))
            localActions.set(shown is ServiceTarget.Local)
            running.set(current is LocalServiceState.Running)
            setupActions.setAll(actions)
        }
    }

    /** "Logverzeichnis öffnen": the logs folder of the service on this computer (PS5: logs/ in its folder). */
    fun openLogs() {
        val local = target() as? ServiceTarget.Local ?: return
        val logs = local.folder.resolve(LOGS)
        worker.execute {
            val failure = when {
                !Files.isDirectory(logs) -> texts.text("logs.missing", logs)
                else -> runCatching { folders(logs) }.exceptionOrNull()?.let { texts.text("logs.failed", logs, it.message.orEmpty()) }
            }
            failure?.let { fx.execute { tell(it) } }
        }
    }

    /** "Starten" (DEC Q315 a): only the service on this computer, only while it does not run. */
    fun start() {
        val local = target() as? ServiceTarget.Local ?: return
        val starts = starter ?: return
        worker.execute {
            if (check(local) != LocalServiceState.Stopped) return@execute
            val managed = setup?.takeIf { it.state().kind != SetupKind.NONE }
            when {
                managed != null -> managed.start().onFailure { failure -> fx.execute { tell(failure.message.orEmpty()) } }
                !starts.start(local.folder) -> fx.execute { tell(texts.text("start.noJar")) }
            }
            refresh()
        }
    }

    /** "Stoppen" (DEC Q315 a): asks first, then POST /stop; the state is read again. */
    fun stop() {
        val local = target() as? ServiceTarget.Local ?: return
        val connect = clients ?: return
        if (!ask(texts.text("stop.question"))) return
        worker.execute {
            val managed = setup?.takeIf { it.state().kind != SetupKind.NONE }
            if (managed != null) managed.stop() else local.connection().onSuccess { connect(it).stop() }
            refresh()
        }
    }

    /** PS9 item 34: runs [action] on the worker; "Entfernen" asks first, a failure is told, the state is read again. */
    fun runSetup(action: SetupAction) {
        val system = setup ?: return
        val service = command() ?: return
        if (action == SetupAction.REMOVE && !ask(texts.text("setup.removeQuestion"))) return
        worker.execute {
            val kind = system.state().kind
            val done = when (action) {
                SetupAction.SET_UP_USER -> system.setUpUser(service)
                SetupAction.SET_UP_SYSTEM -> system.setUpSystem(service)
                SetupAction.SWITCH_TO_SYSTEM -> system.switchToSystem(service)
                SetupAction.SWITCH_TO_USER -> system.switchToUser(service)
                SetupAction.RENEW -> if (kind == SetupKind.SYSTEM) system.setUpSystem(service) else system.setUpUser(service)
                SetupAction.REMOVE -> if (kind == SetupKind.SYSTEM) system.removeSystem() else system.removeUser()
            }
            done.onFailure { failure -> fx.execute { tell(texts.text("setup.failed", failure.message.orEmpty())) } }
            refresh()
        }
    }

    private fun offeredSetupActions(): List<SetupAction> {
        val system = setup ?: return emptyList()
        if (command() == null) return emptyList()
        val current = system.state()
        val renew = if (current.stale) listOf(SetupAction.RENEW) else emptyList()
        return when (current.kind) {
            SetupKind.NONE -> listOf(SetupAction.SET_UP_USER, SetupAction.SET_UP_SYSTEM)
            SetupKind.USER -> listOf(SetupAction.SWITCH_TO_SYSTEM, SetupAction.REMOVE) + renew
            SetupKind.SYSTEM -> listOf(SetupAction.SWITCH_TO_USER, SetupAction.REMOVE) + renew
        }
    }

    private companion object {
        const val LOGS = "logs"

        val PERIOD: Duration = Duration.ofSeconds(10)
    }
}
