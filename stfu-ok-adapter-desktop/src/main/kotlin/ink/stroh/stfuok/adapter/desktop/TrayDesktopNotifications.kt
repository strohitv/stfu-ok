package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.notifications.Tray
import ink.stroh.stfuok.notifications.TrayNotifier

/**
 * Desktop notifications from a tray icon on Windows and macOS (DEC E1, E3, E5): the icon is added at the first
 * notification and stays; all tray work is handed to [dispatch] (the AWT event thread), so the core never waits.
 */
class TrayDesktopNotifications(
    tray: Tray,
    dispatch: (Runnable) -> Unit,
    private val log: System.Logger = System.getLogger(TrayDesktopNotifications::class.java.name),
) : DesktopNotificationPort {
    private val notifier = TrayNotifier(tray, dispatch, TOOLTIP)

    override fun show(notification: VideoNotification): NotificationResult {
        notifier.show({ DesktopTexts.of(notification).message() }) { logFailure(log, notification, it) }
        return NotificationResult.Done
    }

    private companion object {
        const val TOOLTIP = "stfu-ok"
    }
}
