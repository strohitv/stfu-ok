package ink.stroh.stfuok.core.domain

/** The settings of the user interface (DEC X3, Q242): [language] as a tag ("de", "en"), null until chosen. */
data class UiSettings(
    val language: String? = null,
    /** KB4 P7 (DEC Q271 a): the desktop has a tray but shows no icon; closing the main window then asks. */
    val noVisibleTray: Boolean = false,
    /** AC4b P1 (DEC X11): "Darstellung". */
    val appearance: Appearance = Appearance.SYSTEM,
)

/** "Darstellung" (DEC X11): the system's light or dark choice, light, dark, or the app's own high contrast. */
enum class Appearance { SYSTEM, LIGHT, DARK, HIGH_CONTRAST }
