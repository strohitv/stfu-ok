package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.notifications.AwtTray
import ink.stroh.stfuok.notifications.Tray
import java.awt.EventQueue
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon

/**
 * DEC X8: the program's tray icon (AWT) with its menu; it also shows the notices on Windows and macOS ([Tray] of
 * stfu-desktop-notifications). AWT calls on the event thread. Checked by hand (README).
 */
class AwtControlTray : ControlTray, Tray {
    private var icon: TrayIcon? = null
    private var menu: () -> List<TrayMenu.Entry> = { emptyList() }

    override fun install(tooltip: String, menu: () -> List<TrayMenu.Entry>, onOpen: () -> Unit): Boolean {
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

    /** Builds the menu again from its entries (the service's state decides what is enabled). */
    fun refreshMenu() = EventQueue.invokeLater {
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

    /** The icon is there from the start; notices only use it. */
    override fun addIcon(tooltip: String) {
        checkNotNull(icon) { "no tray icon" }
    }

    override fun display(title: String, text: String) {
        checkNotNull(icon) { "no tray icon" }.displayMessage(title, text, TrayIcon.MessageType.INFO)
    }
}
