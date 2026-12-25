package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import ink.stroh.stfuok.playlistservice.window.Ticker
import ink.stroh.stfuok.playlistservice.window.WindowContext
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.stage.Stage
import javafx.stage.Window
import java.time.ZoneId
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
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    private var stage: Stage? = null

    /** Opens the window, or brings the open one to the front. */
    fun open(owner: Window?) {
        this.stage?.let { open -> return open.toFront() }
        val stage = stages().apply { title = messages.text("playlistService.window.title") }
        this.stage = stage
        stage.setOnHidden {
            (stage.scene?.root as? PlaylistServiceWindow)?.close()
            this.stage = null
        }
        core.execute {
            val settings = (connection.clientSettings(caller) as? UseCaseResult.Success)?.value ?: PlaylistServiceClientSettings.NotSetUp
            fx.execute {
                stage.scene = Scene(content(stage, settings))
                stage.show()
            }
        }
    }

    private fun content(stage: Stage, settings: PlaylistServiceClientSettings): Parent = when (settings) {
        PlaylistServiceClientSettings.NotSetUp -> notSetUp(stage)
        is PlaylistServiceClientSettings.Ready -> PlaylistServiceWindow(context(stage, settings)).also(PlaylistServiceWindow::open)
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
        onAccessKeyRenewed = {},
        openSettings = { openSettings(stage) },
    )

    private fun notSetUp(stage: Stage) = views.loadWithController<PlaylistServiceNotSetUpController>("playlistservice-not-set-up").let { (root, controller) ->
        controller.onOpenSettings = { openSettings(stage) }
        root
    }
}
