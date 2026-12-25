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
import ink.stroh.stfuok.playlistservice.window.Ticker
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
    fun open(owner: Window?) {
        val stage = stages().apply { title = messages.text("playlistService.window.title") }
        core.execute {
            val settings = (connection.clientSettings(caller) as? UseCaseResult.Success)?.value ?: PlaylistServiceClientSettings.NotSetUp
            fx.execute {
                stage.scene = Scene(notSetUp(stage))
                stage.show()
            }
        }
    }

    private fun notSetUp(stage: Stage) = views.loadWithController<PlaylistServiceNotSetUpController>("playlistservice-not-set-up").let { (root, controller) ->
        controller.onOpenSettings = { openSettings(stage) }
        root
    }
}
