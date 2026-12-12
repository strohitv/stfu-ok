package ink.stroh.stfuok.adapter.desktop

/** The parts of the system tray the notifications use (DEC E1, E3); [AwtTray] is the real one. Called on the event thread. */
interface Tray {
    /** Adds the stfu-ok icon with [tooltip]; throws when the system refuses. */
    fun addIcon(tooltip: String)

    /** Shows a notification from the icon. */
    fun display(title: String, text: String)
}
