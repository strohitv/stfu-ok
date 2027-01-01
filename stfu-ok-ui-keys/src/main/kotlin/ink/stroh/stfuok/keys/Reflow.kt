package ink.stroh.stfuok.keys

import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.DialogPane
import javafx.scene.control.ScrollPane
import javafx.scene.layout.Region
import javafx.stage.Stage
import javafx.stage.Window

/**
 * Large text (AC4 P4, WCAG 1.4.4, 1.4.10, DEC Q351 a): at 200 % system scaling a window may be larger than the screen.
 * The content of every window of a program (not dialogs, whose pane sizes itself) is put into a ScrollPane: it fills
 * the window while there is room and keeps at least its preferred size, scrolling instead of cutting its texts. A new
 * content (a language switch) is put in again, and the focused control is kept in view ([FocusInView]). JavaFX thread
 * only.
 */
object Reflow {
    private const val WRAPPER = "stfuok.reflow"

    fun install(windows: ObservableList<Window> = Window.getWindows()) {
        fun follow(window: Window) {
            if (window !is Stage) return
            window.scene?.let(::follow)
            window.sceneProperty().addListener { _, _, scene -> scene?.let(::follow) }
        }
        windows.forEach(::follow)
        windows.addListener(ListChangeListener { change -> while (change.next()) change.addedSubList.forEach(::follow) })
    }

    /** [content] in a ScrollPane that fills the window while there is room, and scrolls when there is not. */
    fun wrap(content: Parent): ScrollPane {
        (content as? Region)?.apply {
            minWidth = Region.USE_PREF_SIZE
            minHeight = Region.USE_PREF_SIZE
        }
        return ScrollPane(content).apply {
            isFitToWidth = true
            isFitToHeight = true
            properties[WRAPPER] = true
        }
    }

    private fun follow(scene: Scene) {
        // AC4 P5: a focused control out of sight is scrolled into view, in this window's ScrollPanes and in its own.
        FocusInView.follow(scene)
        fun put(root: Parent?) {
            if (root == null || root.properties[WRAPPER] == true || root is DialogPane || root.lookup(".dialog-pane") != null) return
            // BUG5b: settings pages scroll their page themselves, so that their buttons stay in view.
            if (root is SettingsPages || root.lookup(".settings-pages") != null) return
            scene.root = wrap(root)
        }
        put(scene.root)
        scene.rootProperty().addListener { _, _, root -> put(root) }
    }
}
