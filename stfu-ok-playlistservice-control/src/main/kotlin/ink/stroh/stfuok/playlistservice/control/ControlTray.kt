package ink.stroh.stfuok.playlistservice.control

/** DEC X8: the program's tray icon with its menu; the AWT one is real (checked by hand, README). */
interface ControlTray {
    /** Adds the icon; false when the system refuses. [menu] is read when the menu opens, [onOpen] on a click. */
    fun install(tooltip: String, menu: () -> List<TrayMenu.Entry>, onOpen: () -> Unit): Boolean

    fun remove()
}
