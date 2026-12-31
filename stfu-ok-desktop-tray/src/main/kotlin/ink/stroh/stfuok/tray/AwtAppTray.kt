package ink.stroh.stfuok.tray

import ink.stroh.stfuok.notifications.AwtTray
import ink.stroh.stfuok.notifications.Tray
import java.awt.EventQueue
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon

/**
 * DEC X8: a program's tray icon (AWT) with its menu; it also shows the notices on Windows and macOS ([Tray] of
 * stfu-ok-desktop-notifications). AWT calls on the event thread. Checked by hand (README).
 */
class AwtAppTray : AppTray, Tray {
    private var icon: TrayIcon? = null
    private var menu: () -> List<TrayEntry> = { emptyList() }

    override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean {
        if (!SystemTray.isSupported()) return false
        this.menu = menu
        return runCatching {
            val trayIcon = TrayIcon(AwtTray.icon(), tooltip, PopupMenu()).apply {
                isImageAutoSize = true
                addActionListener { onOpen() }
            }
            SystemTray.getSystemTray().add(trayIcon)
            icon = trayIcon
            refreshMenu()
        }.isSuccess
    }

    override fun refreshMenu() = EventQueue.invokeLater {
        val popup = icon?.popupMenu ?: return@invokeLater
        popup.removeAll()
        menu().forEach { entry ->
            popup.add(MenuItem(entry.label).apply {
                isEnabled = entry.enabled
                addActionListener { entry.action() }
            })
        }
    }

    override fun remove() {
        icon?.let { SystemTray.getSystemTray().remove(it) }
        icon = null
    }

    /** Notices use the icon of the start; without one (the setting "Kein Tray-Symbol sichtbar") a bare icon carries them. */
    override fun addIcon(tooltip: String) {
        if (icon != null) return
        val trayIcon = TrayIcon(AwtTray.icon(), tooltip).apply { isImageAutoSize = true }
        SystemTray.getSystemTray().add(trayIcon)
        icon = trayIcon
    }

    override fun display(title: String, text: String) {
        checkNotNull(icon) { "no tray icon" }.displayMessage(title, text, TrayIcon.MessageType.INFO)
    }
}
