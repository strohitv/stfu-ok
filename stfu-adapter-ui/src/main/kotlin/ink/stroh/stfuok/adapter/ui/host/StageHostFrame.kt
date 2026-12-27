package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.keys.FxStart
import javafx.application.Platform
import javafx.geometry.Rectangle2D
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.stage.Screen
import javafx.stage.Stage

/**
 * The main window as a JavaFX Stage (DEC Q353 b, AC2c P1-P3), so screen readers reach its content. It starts JavaFX
 * itself ([FxStart]); a close request is only reported, the app decides (DEC Q134). It starts maximized (KB4 P1);
 * not maximized it has the [initialBounds] on the [usableArea] (DEC R1). Size and position are not stored yet. The
 * shown window's title goes to [onShown] once, which the app hands to the taskbar progress (AC2b).
 */
class StageHostFrame(
    private val width: Double = 1024.0,
    private val height: Double = 720.0,
    private val onShown: (String) -> Unit = {},
    private val usableArea: () -> Rectangle2D = { Screen.getPrimary().visualBounds },
    /** KB4 P1: the window starts maximized. */
    private val maximized: Boolean = true,
    private val fx: FxStart = FxStart(),
) : HostFrame {
    /** The shown Stage; JavaFX thread only. */
    internal var stage: Stage? = null

    override fun show(title: String, content: () -> Parent, onCloseRequest: () -> Unit) = fx.run {
        val bounds = initialBounds(width, height, usableArea())
        val stage = Stage().apply {
            this.title = title
            scene = Scene(content())
            x = bounds.minX
            y = bounds.minY
            this.width = bounds.width
            this.height = bounds.height
            isMaximized = maximized
            setOnCloseRequest { event ->
                event.consume()
                onCloseRequest()
            }
        }
        this.stage = stage
        stage.show()
        onShown(stage.title)
    }

    override fun replace(title: String, content: () -> Parent) = Platform.runLater {
        stage?.let { stage ->
            stage.title = title
            stage.scene.root = content()
        }
    }

    override fun hide() = Platform.runLater { stage?.hide() }

    override fun bringBack() = Platform.runLater {
        stage?.apply {
            show()
            isIconified = false
            toFront()
            requestFocus()
        }
    }

    override fun dispose() = Platform.runLater {
        stage?.close()
        stage = null
    }
}
