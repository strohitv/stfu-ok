package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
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
        val error = entry.error.takeIf { event == NotificationEvent.UPLOAD_FAILED }
        val notification = VideoNotification(event, entry.accountId, entry.videoFile, entry.details, error)
        val settings = entry.notifications
        if (event in settings.desktop) safely("Desktop", notification) { desktop.show(notification) }
        if (event in settings.mail && settings.mailReceiver.isNotBlank()) safely("Mail", notification) { mail.send(notification, settings.mailReceiver) }
    }

    /** Logs a failed or throwing adapter by event and video only, never the receiver (ADD 7). */
    private fun safely(channel: String, notification: VideoNotification, send: () -> NotificationResult) {
        val reason = try {
            (send() as? NotificationResult.Failed)?.reason
        } catch (e: RuntimeException) {
            e.message ?: e.javaClass.simpleName
        } ?: return
        log.log(System.Logger.Level.WARNING, "{0} notification {1} for {2} failed: {3}", channel, notification.event, notification.videoFile, reason)
    }
}
