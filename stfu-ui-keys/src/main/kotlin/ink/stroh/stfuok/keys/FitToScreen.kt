package ink.stroh.stfuok.keys

import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.geometry.Rectangle2D
import javafx.scene.control.DialogPane
import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.Window
import javafx.stage.WindowEvent

/**
 * BUG5a (docs/test-lists/BUG5.md P1): a window opens at its content's preferred size, which can be larger than the
 * screen (the settings at 100 %, the keyboard shortcuts at 200 %), with its title bar and buttons out of reach. When a
 * window of the program is shown, it is made no larger than the usable [area] of its screen and moved onto it; its
 * content scrolls ([Reflow]). JavaFX thread only.
 */
object FitToScreen {
    fun install(windows: ObservableList<Window> = Window.getWindows(), area: (Window) -> Rectangle2D = ::usableArea) {
        fun follow(window: Window) {
            if (window !is Stage) return
            // Before it is shown, from its content's size: on X11 a size set only after showing can be lost to the
            // window system's late answer (CI run 52638145576); after it is shown again, now with its frame.
            window.addEventHandler(WindowEvent.WINDOW_SHOWING) { fitBefore(window, area(window)) }
            window.addEventHandler(WindowEvent.WINDOW_SHOWN) { fit(window, area(window)) }
        }
        windows.forEach(::follow)
        windows.addListener(ListChangeListener { change -> while (change.next()) change.addedSubList.forEach(::follow) })
    }

    /** The usable area (without the taskbar) of the screen the window opens on, else of the primary screen. */
    fun usableArea(window: Window): Rectangle2D =
        (Screen.getScreensForRectangle(window.x, window.y, window.width.coerceAtLeast(1.0), window.height.coerceAtLeast(1.0)).firstOrNull()
            ?: Screen.getPrimary()).visualBounds

    private fun dialog(stage: Stage): Boolean {
        // A dialog's pane sizes itself (as in Reflow).
        val root = stage.scene?.root
        return root is DialogPane || root?.lookup(".dialog-pane") != null
    }

    /** A content larger than [area] gets the size of the area before the window exists, so it opens so. */
    private fun fitBefore(stage: Stage, area: Rectangle2D) {
        val root = stage.scene?.root ?: return
        if (dialog(stage)) return
        root.applyCss()
        val width = if (stage.width.isNaN()) root.prefWidth(-1.0) else stage.width
        val height = if (stage.height.isNaN()) root.prefHeight(width) else stage.height
        if (width > area.width) stage.width = area.width
        if (height > area.height) stage.height = area.height
    }

    private fun fit(stage: Stage, area: Rectangle2D) {
        if (dialog(stage)) return
        if (stage.width > area.width) stage.width = area.width
        if (stage.height > area.height) stage.height = area.height
        // Inside the area, the title bar included: not left of or above it, and not out past its right or bottom edge.
        stage.x = stage.x.coerceIn(area.minX, area.maxX - stage.width)
        stage.y = stage.y.coerceIn(area.minY, area.maxY - stage.height)
    }
}
