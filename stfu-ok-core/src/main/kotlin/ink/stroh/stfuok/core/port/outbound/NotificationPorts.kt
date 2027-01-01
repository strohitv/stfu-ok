package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails

/**
 * Outbound port: a desktop notification (ADD 7, DEC QL7); cross-platform, a no-op where unsupported. The adapter
 * renders the German texts from its bundle and returns at once.
 */
interface DesktopNotificationPort {
    fun show(notification: VideoNotification): NotificationResult
}

/**
 * Outbound port: a mail sent with the account's own Google account through the Gmail API (ADD 7, DEC QL7). The
 * adapter builds the German HTML mail from its bundle (values escaped, SC15) and returns at once.
 */
interface MailNotificationPort {
    fun send(notification: VideoNotification, receiver: String): NotificationResult
}

/** What a notification is about: the event, the video and, for a failure, why (SC15). */
data class VideoNotification(
    val event: NotificationEvent,
    val accountId: AccountId,
    val videoFile: String,
    val details: VideoDetails,
    val error: JobError? = null,
)

sealed interface NotificationResult {
    data object Done : NotificationResult

    /** Nothing went out; [reason] is for the log. */
    data class Failed(val reason: String) : NotificationResult
}
