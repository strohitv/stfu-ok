package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.notifications.Tray
import ink.stroh.stfuok.notifications.AwtTray
import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.notifications.NotificationsSession
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import java.awt.EventQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

/**
 * The desktop notifications of the app (DEC E1): the adapter for [choice], made once at startup. D-Bus calls run on
 * [executor]; the tray works through [tray] on [dispatch] (the AWT event thread). [close] ends both with the app.
 */
class SystemDesktopNotifications(
    val choice: DesktopChoice<NotificationsSession>,
    private val executor: ExecutorService,
    tray: () -> Tray = ::AwtTray,
    dispatch: (Runnable) -> Unit = EventQueue::invokeLater,
) : DesktopNotificationPort, AutoCloseable {
    private val session = (choice as? DesktopChoice.DBus)?.session

    private val adapter: DesktopNotificationPort = when (choice) {
        is DesktopChoice.DBus -> DBusDesktopNotifications(choice.session.bus, executor)
        DesktopChoice.Tray -> TrayDesktopNotifications(tray(), dispatch)
        is DesktopChoice.None -> NoOpDesktopNotifications
    }

    override fun show(notification: VideoNotification): NotificationResult = adapter.show(notification)

    /** Notifications on their way get up to 5 s, so an upload that ends the app is still announced. */
    override fun close() {
        executor.shutdown()
        try {
            executor.awaitTermination(END_WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            session?.close()
        }
    }

    private companion object {
        const val END_WAIT_SECONDS = 5L
    }
}
