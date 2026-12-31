package ink.stroh.stfuok.tray

/** DEC X8: a program's tray icon with its menu; the AWT one is real (checked by hand, README). */
interface AppTray {
    /** Adds the icon; false when the system refuses. [menu] is read when the menu is built, [onOpen] on a click. */
    fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean

    /** Builds the menu again from its entries (the state decides what is enabled and how an entry reads). */
    fun refreshMenu()

    fun remove()
}
