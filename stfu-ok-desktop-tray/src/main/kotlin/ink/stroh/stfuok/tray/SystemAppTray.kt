package ink.stroh.stfuok.tray

/**
 * DEC Q371 (a), BUG1a P6: the tray a program gets, picked at [install]: on [linux] the StatusNotifierItem where a host
 * shows it, else the AWT tray where AWT has one (Windows, macOS, Linux with an XEmbed tray), else none.
 */
class SystemAppTray(private val linux: Boolean, private val statusNotifier: AppTray, private val awt: AppTray) : AppTray {
    private var picked: AppTray? = null

    override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean {
        picked = listOfNotNull(statusNotifier.takeIf { linux }, awt).firstOrNull { it.install(tooltip, menu, onOpen) }
        return picked != null
    }

    override fun refreshMenu() {
        picked?.refreshMenu()
    }

    override fun remove() {
        picked?.remove()
        picked = null
    }
}
