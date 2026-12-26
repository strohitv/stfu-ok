package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.keys.WindowKeys
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion
import ink.stroh.stfuok.playlistservice.setup.SetupTexts
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import ink.stroh.stfuok.playlistservice.window.Ticker
import ink.stroh.stfuok.playlistservice.window.WindowContext
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.Label
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.stage.Window
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor

/**
 * PS7b P7, DEC Q272, Q289: "Verwalten" > "Playlistservice..." shows the PS7a window in its own Stage, connected with
 * the stored settings, or a "nicht eingerichtet" view with a way to the settings. The port runs on [core], the window's
 * client calls on [worker]. JavaFX thread only.
 */
class PlaylistServiceWindows(
    private val connection: PlaylistServiceConnectionPort,
    private val messages: UiMessages,
    private val views: FxmlViews,
    private val core: Executor,
    private val fx: Executor,
    private val worker: Executor,
    private val waiter: Executor,
    private val zone: ZoneId,
    private val ticker: Ticker,
    private val browser: (String) -> Boolean,
    private val openSettings: (Window?) -> Unit,
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient = ::HttpPlaylistServiceClient,
    private val stages: () -> Stage = ::Stage,
    /** PS7b P9: a renewed key the credential store refused; the default warning shows it once to copy. */
    private val keyNotStored: (key: String, text: String) -> Unit = { key, text -> keyWarning(messages, text, key).show() },
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
    /** PS9 item 20 (DEC Q306): asked for a service on this computer that is not set up; null where it cannot be. */
    private val setupQuestion: ConnectedSetupQuestion? = null,
    private val askSetup: (question: String, choices: List<String>) -> ConnectedSetupQuestion.Choice? = { _, _ -> null },
    private val tellSetup: (String) -> Unit = {},
) {
    private var stage: Stage? = null

    init {
        messages.onSwitch(::switchLanguage)
    }

    /** DEC X5, F16: the open window shows its texts in [locale]. */
    private fun switchLanguage(locale: Locale) {
        val stage = stage ?: return
        stage.title = messages.text("playlistService.window.title")
        when (val root = stage.scene?.root) {
            is PlaylistServiceWindow -> root.switchLanguage(locale)
            null -> Unit
            else -> stage.scene.root = notSetUp(stage)
        }
    }

    /** Opens the window, or brings the open one to the front. */
    fun open(owner: Window?) {
        this.stage?.let { open -> return open.toFront() }
        val stage = stages().apply { title = messages.text("playlistService.window.title") }
        this.stage = stage
        stage.setOnHidden {
            (stage.scene?.root as? PlaylistServiceWindow)?.close()
            this.stage = null
        }
        fill(stage) { stage.show() }
    }

    /** PS7b P7: the settings were saved; an open window connects again with them, a closed one stays closed. */
    fun connectionChanged() {
        val stage = stage ?: return
        (stage.scene?.root as? PlaylistServiceWindow)?.close()
        fill(stage) {}
    }

    /** Reads the stored connection on [core], then shows the window or the "nicht eingerichtet" view in [stage]. */
    private fun fill(stage: Stage, then: () -> Unit) = core.execute {
        val settings = (connection.clientSettings(caller) as? UseCaseResult.Success)?.value ?: PlaylistServiceClientSettings.NotSetUp
        fx.execute {
            val content = content(stage, settings)
            stage.scene?.let { it.root = content } ?: run { stage.scene = Scene(content) }
            if (content !is PlaylistServiceWindow) WindowKeys.install(stage.scene, messages.bundle)
            then()
        }
    }

    private fun content(stage: Stage, settings: PlaylistServiceClientSettings): Parent = when (settings) {
        PlaylistServiceClientSettings.NotSetUp -> notSetUp(stage)
        is PlaylistServiceClientSettings.Ready -> PlaylistServiceWindow(context(stage, settings)).also {
            it.open()
            askSetupIfDue(settings)
        }
    }

    /** PS9 item 20: only for an address of this computer; the answer runs on the worker. */
    private fun askSetupIfDue(settings: PlaylistServiceClientSettings.Ready) {
        val question = setupQuestion ?: return
        if (!ConnectedSetupQuestion.isThisComputer(settings.address)) return
        val client = clients(PlaylistServiceConnection(settings.address, settings.accessKey, settings.trustedFingerprint))
        worker.execute {
            if (!question.due(client)) return@execute
            fx.execute {
                val texts = SetupTexts(messages.locale)
                val choice = askSetup(texts.text("question.window"), ConnectedSetupQuestion.Choice.entries.map { texts.text(it.textKey) }) ?: return@execute
                worker.execute { question.answer(choice, client).onFailure { failure -> fx.execute { tellSetup(failure.message.orEmpty()) } } }
            }
        }
    }

    private fun context(stage: Stage, settings: PlaylistServiceClientSettings.Ready) = WindowContext(
        client = clients(PlaylistServiceConnection(settings.address, settings.accessKey, settings.trustedFingerprint)),
        address = settings.address,
        locale = messages.locale,
        worker = worker,
        fx = fx,
        waiter = waiter,
        zone = zone,
        browser = browser,
        ticker = ticker,
        onAccessKeyRenewed = ::keyRenewed,
        openSettings = { openSettings(stage) },
    )

    /** The service already uses [key]; if it cannot be stored, it must not get lost (PS7b P9). Never logged. */
    private fun keyRenewed(key: String) = core.execute {
        if (connection.storeRenewedKey(caller, key) is UseCaseResult.Failure) {
            fx.execute { keyNotStored(key, messages.text("playlistService.keyNotStored")) }
        }
    }

    private fun notSetUp(stage: Stage) = views.loadWithController<PlaylistServiceNotSetUpController>("playlistservice-not-set-up").let { (root, controller) ->
        controller.onOpenSettings = { openSettings(stage) }
        // KB3: no cancel button here; Esc closes the window.
        root.addEventHandler(KeyEvent.KEY_PRESSED) { event -> if (event.code == KeyCode.ESCAPE) stage.hide() }
        root
    }

    companion object {
        /** A warning with [text] and [key] in a field that can be copied but not edited (PS7b P9). */
        fun keyWarning(messages: UiMessages, text: String, key: String): Alert = Alert(Alert.AlertType.WARNING).apply {
            title = messages.text("playlistService.window.title")
            headerText = null
            dialogPane.content = VBox(8.0, Label(text).apply { isWrapText = true }, TextField(key).apply { isEditable = false })
        }
    }
}
