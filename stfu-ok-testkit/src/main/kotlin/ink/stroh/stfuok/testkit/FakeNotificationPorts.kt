package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification

/** Records desktop notifications instead of showing them. */
class FakeDesktopNotificationPort : DesktopNotificationPort {
    val shown = mutableListOf<VideoNotification>()

    /** When set, showing fails with this reason. */
    var failing: String? = null

    override fun show(notification: VideoNotification): NotificationResult {
        shown += notification
        return failing?.let { NotificationResult.Failed(it) } ?: NotificationResult.Done
    }
}

/** Records mails instead of sending them. */
class FakeMailNotificationPort : MailNotificationPort {
    /** Receiver and notification of every mail, in order. */
    val sent = mutableListOf<Pair<String, VideoNotification>>()

    /** When set, sending throws it, like a broken adapter would. */
    var throwing: RuntimeException? = null

    override fun send(notification: VideoNotification, receiver: String): NotificationResult {
        sent += receiver to notification
        throwing?.let { throw it }
        return NotificationResult.Done
    }
}
