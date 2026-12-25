package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.notifications.DBusNotifier
import ink.stroh.stfuok.notifications.NotificationsBus
import java.util.concurrent.ExecutorService

/**
 * Desktop notifications on Linux through org.freedesktop.Notifications (DEC E1, E4, E5): every call to [bus] runs
 * on [executor], one background thread, so the core never waits for the session bus.
 */
class DBusDesktopNotifications(
    bus: NotificationsBus,
    executor: ExecutorService,
    private val log: System.Logger = System.getLogger(DBusDesktopNotifications::class.java.name),
) : DesktopNotificationPort {
    private val notifier = DBusNotifier(bus, executor, APP_NAME)

    override fun show(notification: VideoNotification): NotificationResult =
        if (notifier.show({ DesktopTexts.of(notification).message() }) { logFailure(log, notification, it) }) {
            NotificationResult.Done
        } else {
            NotificationResult.Failed("the app is closing")
        }

    private companion object {
        const val APP_NAME = "stfu-ok"
    }
}
