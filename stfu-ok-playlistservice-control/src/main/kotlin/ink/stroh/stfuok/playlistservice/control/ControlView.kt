package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import ink.stroh.stfuok.playlistservice.window.Ticker
import ink.stroh.stfuok.playlistservice.window.WindowContext
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.BorderPane
import java.time.ZoneId
import java.util.concurrent.Executor

/**
 * The control program's window (DEC Q302, PS7c): the state line with "Starten", "Stoppen", "Logverzeichnis öffnen"
 * (only for the service on this computer) and "Einstellungen", and the PS7a window of the chosen service below.
 */
class ControlView(private val context: Context) : BorderPane() {
    /** What the host hands the view; the window's executors and seams as in PS7a P1. */
    class Context(
        val texts: ControlTexts,
        val model: ControlModel,
        val target: () -> ServiceTarget,
        val clients: (PlaylistServiceConnection) -> PlaylistServiceClient,
        val worker: Executor,
        val fx: Executor,
        val waiter: Executor,
        val zone: ZoneId,
        val browser: (String) -> Boolean,
        val ticker: Ticker,
    )

    @FXML lateinit var state: Label
    @FXML lateinit var start: Button
    @FXML lateinit var stop: Button
    @FXML lateinit var logs: Button
    @FXML lateinit var settings: Button
    @FXML lateinit var content: BorderPane

    /** A renewed key the credential store refused: the service already uses it, so it is shown once (PS7b P9). */
    var keyNotStored: (key: String, text: String) -> Unit = { _, _ -> }

    /** "Einstellungen". */
    var onSettings: () -> Unit = {}

    private var window: PlaylistServiceWindow? = null
    private var texts = context.texts

    init {
        build()
    }

    private fun build() {
        children.clear()
        FXMLLoader(ControlView::class.java.getResource("/ui/playlistservice/playlistservice-control.fxml"), texts.bundle).apply {
            setRoot(this@ControlView)
            setController(this@ControlView)
            load()
        }
        state.textProperty().bind(context.model.state)
        listOf(start, stop, logs).forEach { it.disableProperty().bind(context.model.localActions.not()) }
    }

    /** DEC X5: every text in [locale]; the service's window keeps its state and switches too. */
    fun switchLanguage(locale: java.util.Locale) {
        val shown = content.center
        texts = ControlTexts(locale)
        build()
        context.model.switchTexts(texts)
        window?.switchLanguage(locale)
        content.center = shown
    }

    /** Shown: the state is read and the window of the chosen service connects. */
    fun open() {
        context.model.shown()
        showService()
    }

    /** The language the view speaks now. */
    val locale: java.util.Locale get() = texts.locale

    /** The settings were saved: the state is read again and the window connects to the chosen service. */
    fun reconnect() {
        context.model.refresh()
        showService()
    }

    fun close() {
        context.model.hidden()
        window?.close()
    }

    private fun showService() {
        window?.close()
        val target = context.target()
        window = target.connection().fold(
            { connection -> PlaylistServiceWindow(windowContext(target, connection)).also(PlaylistServiceWindow::open) },
            { failure -> null.also { content.center = Label(failure.message).apply { isWrapText = true } } },
        )
        window?.let { content.center = it }
    }

    private fun windowContext(target: ServiceTarget, connection: PlaylistServiceConnection) = WindowContext(
        client = context.clients(connection),
        address = connection.address,
        locale = texts.locale,
        worker = context.worker,
        fx = context.fx,
        waiter = context.waiter,
        zone = context.zone,
        browser = context.browser,
        ticker = context.ticker,
        onAccessKeyRenewed = { key -> target.keyRenewed(key).onFailure { keyNotStored(key, texts.text("key.notStored")) } },
        openSettings = { onSettings() },
    )

    @FXML fun start() = context.model.start()

    @FXML fun stop() = context.model.stop()

    @FXML fun openLogs() = context.model.openLogs()

    @FXML fun openSettings() = onSettings()
}
