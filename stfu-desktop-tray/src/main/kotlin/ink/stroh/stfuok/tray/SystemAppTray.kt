package ink.stroh.stfuok.tray

/** DEC Q371 (a): the tray a program gets. */
class SystemAppTray(private val linux: Boolean, private val statusNotifier: AppTray, private val awt: AppTray) : AppTray {
    override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean =
        (linux && statusNotifier.install(tooltip, menu, onOpen)) || awt.install(tooltip, menu, onOpen)

    override fun refreshMenu() {}

    override fun remove() {}
}
