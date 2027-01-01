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
    /** The light palette (stfu-ok-ui-keys); AC4b adds a dark one. */
    val LIGHT: String = sheet("light")

    /** The high contrast palette: the app's own colours without fills, Modena's left to JavaFX's high contrast sheet. */
    val HIGH_CONTRAST: String = sheet("high-contrast")

    /** The dark palette (AC4b P3). */
    val DARK: String = sheet("dark")

    /** The app's own high contrast palette, black on white, for the choice "Hoher Kontrast" on every system (AC4b P4). */
    val OWN_HIGH_CONTRAST: String = sheet("high-contrast-own")

    /** "Darstellung" (DEC X11): the system's light or dark, light, dark, or the app's own high contrast. */
    enum class Choice { SYSTEM, LIGHT, DARK, HIGH_CONTRAST }

    /** The key in which Windows reports its high contrast to JavaFX (macOS and Linux report none, AC4 facts). */
    private const val WINDOWS_HIGH_CONTRAST = "Windows.SPI.HighContrast"

    /**
     * The palette the system asks for, following it live: high contrast while Windows reports its high contrast on
     * (JavaFX then also switches Modena to its own high contrast sheet), else light (AC4 P3).
     */
    fun forSystem(preferences: javafx.collections.ObservableMap<String, Any> = javafx.application.Platform.getPreferences()): ObservableValue<String> =
        javafx.beans.binding.Bindings.createStringBinding({ if (preferences[WINDOWS_HIGH_CONTRAST] == true) HIGH_CONTRAST else LIGHT }, preferences)

    /** The palettes followed; a binding listens to its sources only weakly, so it is kept here for the program's life. */
    private val followed = mutableListOf<ObservableValue<String>>()

    /**
     * The palette for [choice], following it and the system live (AC4b P2): Windows' high contrast always wins (the
     * system high contrast palette); else "Hoher Kontrast" is the app's own high contrast, "Dunkel" dark, "Hell" light,
     * and "Wie das System" dark while the system's [scheme] is dark, else light (also where it is not reported).
     */
    fun forChoice(
        choice: ObservableValue<Choice>,
        preferences: javafx.collections.ObservableMap<String, Any> = javafx.application.Platform.getPreferences(),
        scheme: ObservableValue<javafx.application.ColorScheme?> = javafx.application.Platform.getPreferences().colorSchemeProperty(),
    ): ObservableValue<String> = javafx.beans.binding.Bindings.createStringBinding({
        when {
            preferences[WINDOWS_HIGH_CONTRAST] == true -> HIGH_CONTRAST
            choice.value == Choice.HIGH_CONTRAST -> OWN_HIGH_CONTRAST
            choice.value == Choice.DARK -> DARK
            choice.value == Choice.LIGHT -> LIGHT
            scheme.value == javafx.application.ColorScheme.DARK -> DARK
            else -> LIGHT
        }
    }, choice, preferences, scheme)

    fun install(palette: ObservableValue<String>, windows: ObservableList<Window> = Window.getWindows()) {
        followed += palette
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
