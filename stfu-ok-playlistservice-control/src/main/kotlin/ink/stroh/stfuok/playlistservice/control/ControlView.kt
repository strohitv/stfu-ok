package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.AccessibleViews
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion
import ink.stroh.stfuok.playlistservice.setup.SetupTexts
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import ink.stroh.stfuok.playlistservice.window.Ticker
import ink.stroh.stfuok.playlistservice.window.WindowContext
import javafx.fxml.FXML
import ink.stroh.stfuok.keys.WindowKeys
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.collections.ListChangeListener
import javafx.scene.control.Label
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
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
        /** PS9 item 19: asked when the service on this computer is not set up; null where it cannot be set up. */
        val setupQuestion: ConnectedSetupQuestion? = null,
    )

    @FXML lateinit var state: Label
    @FXML lateinit var start: Button
    @FXML lateinit var stop: Button
    @FXML lateinit var logs: Button
    /** PS9 item 34: "Dienst" with the setup actions of the service on this computer. */
    @FXML lateinit var service: MenuButton
    @FXML lateinit var settings: Button
    @FXML lateinit var content: BorderPane

    /** A renewed key the credential store refused: the service already uses it, so it is shown once (PS7b P9). */
    var keyNotStored: (key: String, text: String) -> Unit = { _, _ -> }

    /** PS9 item 19: asks [question] with the [choices] on the JavaFX thread; null: closed without an answer. */
    var askSetup: (question: String, choices: List<String>) -> ConnectedSetupQuestion.Choice? = { _, _ -> null }

    /** Shows why the setup failed. */
    var tellSetup: (String) -> Unit = {}

    /** "Einstellungen". */
    var onSettings: () -> Unit = {}

    private var window: PlaylistServiceWindow? = null
    private var texts = context.texts

    init {
        build()
        context.model.setupActions.addListener(ListChangeListener { showSetupActions() })
        // KB3 test 40: the keys written in the view; Strg+U is the key of "Stoppen" while the service runs, else of "Starten".
        sceneProperty().addListener { _, _, scene -> scene?.let { WindowKeys.install(it, locale) } }
        context.model.running.addListener { _, _, _ -> toggleKeys() }
    }

    private fun toggleKeys() {
        val running = context.model.running.get()
        start.properties[WindowKeys.SHORTCUT_OFF] = running
        stop.properties[WindowKeys.SHORTCUT_OFF] = !running
    }

    private fun build() {
        children.clear()
        FXMLLoader(ControlView::class.java.getResource("/ui/playlistservice/playlistservice-control.fxml"), texts.bundle).apply {
            setRoot(this@ControlView)
            setController(this@ControlView)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        state.textProperty().bind(context.model.state)
        listOf(start, stop, logs).forEach { it.disableProperty().bind(context.model.localActions.not()) }
        showSetupActions()
        toggleKeys()
    }

    private fun showSetupActions() {
        val actions = context.model.setupActions
        service.items.setAll(actions.map { action -> MenuItem(texts.text(action.textKey)).apply { setOnAction { context.model.runSetup(action) } } })
        service.isDisable = actions.isEmpty()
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
        val question = context.setupQuestion
        val connection = target.connection().getOrNull()
        if (question != null && target is ServiceTarget.Local && connection != null) askSetupIfDue(question, context.clients(connection))
    }

    /** PS9 item 19 (DEC Q306): the answer runs on the worker; a failure is told. */
    private fun askSetupIfDue(question: ConnectedSetupQuestion, client: PlaylistServiceClient) = context.worker.execute {
        if (!question.due(client)) return@execute
        context.fx.execute {
            val setupTexts = SetupTexts(texts.locale)
            val choice = askSetup(setupTexts.text("question.window"), ConnectedSetupQuestion.Choice.entries.map { setupTexts.text(it.textKey) }) ?: return@execute
            context.worker.execute {
                question.answer(choice, client).onFailure { failure -> context.fx.execute { tellSetup(failure.message.orEmpty()) } }
                context.model.refresh()
            }
        }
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
