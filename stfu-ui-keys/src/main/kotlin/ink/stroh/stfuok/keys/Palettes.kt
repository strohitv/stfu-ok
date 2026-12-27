package ink.stroh.stfuok.keys

import javafx.beans.value.ObservableValue
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.scene.Scene
import javafx.stage.Window

/**
 * The colours of a program (AC4 P1): one palette stylesheet on the scene of every window it shows, its main window,
 * dialogs and alerts, also those opened later or given a scene later. A switch of [palette] replaces it in every
 * scene. JavaFX thread only.
 */
object Palettes {
    /** The light palette (stfu-ui-keys); AC4b adds a dark one. */
    val LIGHT: String = sheet("light")

    /** The high contrast palette: the app's own colours without fills, Modena's left to JavaFX's high contrast sheet. */
    val HIGH_CONTRAST: String = sheet("high-contrast")

    fun install(palette: ObservableValue<String>, windows: ObservableList<Window> = Window.getWindows()) {
        var current = palette.value
        fun put(scene: Scene?) {
            if (scene != null && current !in scene.stylesheets) scene.stylesheets += current
        }
        fun follow(window: Window) {
            put(window.scene)
            window.sceneProperty().addListener { _, _, scene -> put(scene) }
        }
        windows.forEach(::follow)
        windows.addListener(ListChangeListener { change -> while (change.next()) change.addedSubList.forEach(::follow) })
        palette.addListener { _, old, new ->
            current = new
            windows.mapNotNull { it.scene }.forEach { scene ->
                val at = scene.stylesheets.indexOf(old)
                if (at >= 0) scene.stylesheets[at] = new else put(scene)
            }
        }
    }

    private fun sheet(name: String): String =
        requireNotNull(Palettes::class.java.getResource("/ui/palette/$name.css")) { "no palette $name" }.toExternalForm()
}
