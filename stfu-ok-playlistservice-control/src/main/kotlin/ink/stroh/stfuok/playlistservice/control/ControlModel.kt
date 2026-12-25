package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.setup.SetupKind
import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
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
    private val check: (ServiceTarget) -> LocalServiceState,
) {
    val state: StringProperty = SimpleStringProperty("")
    val localActions: BooleanProperty = SimpleBooleanProperty()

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

    fun shown() {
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
        fx.execute {
            state.set(current.text(texts))
            localActions.set(shown is ServiceTarget.Local)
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

    private companion object {
        const val LOGS = "logs"

        val PERIOD: Duration = Duration.ofSeconds(10)
    }
}
