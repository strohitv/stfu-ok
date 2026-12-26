package ink.stroh.stfuok.adapter.ui.host

import javafx.application.Platform
import javafx.embed.swing.JFXPanel
import javafx.scene.Parent
import javafx.scene.Scene
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Window
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import javax.swing.WindowConstants

/**
 * The Swing host (spec/04): a JFrame with one JFXPanel, built on the Swing thread; the JavaFX content is created on
 * the JavaFX Application Thread. A close request is only reported, the app decides (DEC Q134). Size and position are
 * not stored yet; the window starts maximized (KB4), its size when un-maximized is limited to the screen's [usableArea] (DEC R1). Before the first JFXPanel starts
 * JavaFX, its scale is aligned with Swing's ([FxScale]). The shown window goes to [onShown], which the app wires to the
 * taskbar progress (DEC G2).
 */
class SwingHostFrame(
    private val width: Int = 1024,
    private val height: Int = 720,
    private val onShown: (Window) -> Unit = {},
    private val usableArea: () -> Rectangle = { GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds },
    /** KB4 P1: the window starts maximized. */
    private val maximized: Boolean = true,
) : HostFrame {
    @Volatile
    internal var window: JFrame? = null

    @Volatile
    internal var panel: JFXPanel? = null

    override fun show(title: String, content: () -> Parent, onCloseRequest: () -> Unit) = SwingUtilities.invokeLater {
        FxScale.align(System.getProperty("os.name"), System.getProperties()) {
            GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration.defaultTransform.scaleX
        }
        val panel = JFXPanel()
        val frame = JFrame(title).apply {
            defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
            addWindowListener(object : WindowAdapter() {
                override fun windowClosing(event: WindowEvent) = onCloseRequest()
            })
            contentPane.add(panel)
            // this@SwingHostFrame: inside apply, plain width and height would be the JFrame's own (still 0) size.
            size = initialSize(Dimension(this@SwingHostFrame.width, this@SwingHostFrame.height), usableArea())
            setLocationRelativeTo(null)
            // KB4 P1: maximized at the start; un-maximized it has the size above.
            if (maximized) extendedState = extendedState or java.awt.Frame.MAXIMIZED_BOTH
        }
        this.panel = panel
        window = frame
        frame.isVisible = true
        onShown(frame)
        Platform.runLater { panel.scene = Scene(content()) }
    }

    override fun replace(title: String, content: () -> Parent) {
        SwingUtilities.invokeLater { window?.title = title }
        Platform.runLater { panel?.scene?.let { it.root = content() } }
    }

    override fun hide() = SwingUtilities.invokeLater {
        window?.isVisible = false
    }

    override fun bringBack() = SwingUtilities.invokeLater {
        window?.apply {
            isVisible = true
            extendedState = extendedState and java.awt.Frame.ICONIFIED.inv()
            toFront()
            requestFocus()
        }
    }

    override fun dispose() = SwingUtilities.invokeLater {
        window?.dispose()
        window = null
    }
}

/** The size the main window asks for: the [configured] size, never larger than the [usable] area (DEC R1). */
internal fun initialSize(configured: Dimension, usable: Rectangle): Dimension =
    Dimension(minOf(configured.width, usable.width), minOf(configured.height, usable.height))
