package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification

/** DEC E1: the fallback where no notification can be shown (headless JVM, no tray, no service); why is logged once. */
object NoOpDesktopNotifications : DesktopNotificationPort {
    override fun show(notification: VideoNotification): NotificationResult = NotificationResult.Done
}
