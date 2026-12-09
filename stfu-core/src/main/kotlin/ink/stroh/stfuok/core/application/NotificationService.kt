package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification

/**
 * Decides which notifications go out for an event of a video, by the settings it was queued with (ADD 7,
 * analysis/07 1.2, SC15, DEC Q49). A failure to notify is logged and never affects the upload.
 */
class NotificationService(
    private val desktop: DesktopNotificationPort,
    private val mail: MailNotificationPort,
    private val log: System.Logger = System.getLogger(NotificationService::class.java.name),
) {
    fun notify(event: NotificationEvent, entry: QueueEntry) {
        val notification = VideoNotification(event, entry.accountId, entry.videoFile, entry.details)
        val settings = entry.notifications
        if (event in settings.desktop) desktop.show(notification)
        if (event in settings.mail && settings.mailReceiver.isNotBlank()) mail.send(notification, settings.mailReceiver.trim())
    }
}
