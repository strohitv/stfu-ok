package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification

/**
 * Desktop notifications from a tray icon on Windows and macOS (DEC E1, E3, E5): the icon is added at the first
 * notification and stays; all tray work is handed to [dispatch] (the AWT event thread), so the core never waits.
 */
class TrayDesktopNotifications(
    private val tray: Tray,
    private val dispatch: (Runnable) -> Unit,
    private val log: System.Logger = System.getLogger(TrayDesktopNotifications::class.java.name),
) : DesktopNotificationPort {
    /** Only touched on the event thread. */
    private var iconAdded = false

    override fun show(notification: VideoNotification): NotificationResult {
        dispatch(Runnable { display(notification) })
        return NotificationResult.Done
    }

    /** DEC E5: a failure (AWTException included) is logged with event and video file and never thrown. */
    private fun display(notification: VideoNotification) {
        try {
            showOnTray(notification)
        } catch (e: Exception) {
            log.log(
                System.Logger.Level.WARNING, "Desktop notification {0} for {1} failed: {2}",
                notification.event, notification.videoFile, "${e.javaClass.simpleName}: ${e.message}",
            )
        }
    }

    private fun showOnTray(notification: VideoNotification) {
        if (!iconAdded) {
            tray.addIcon(TOOLTIP)
            iconAdded = true
        }
        val text = DesktopTexts.of(notification)
        tray.display(text.title, text.text)
    }

    private companion object {
        const val TOOLTIP = "stfu-ok"
    }
}
