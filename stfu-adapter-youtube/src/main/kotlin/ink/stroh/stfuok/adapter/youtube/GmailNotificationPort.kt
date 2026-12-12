package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import java.util.concurrent.ExecutorService

/**
 * The mail notifications (ADD 7, DEC Q108-Q111): written by [writer], built as MIME, handed to [send] (Gmail; null
 * when it took the mail, else the reason) on [executor], one background thread, so that the core never waits.
 */
class GmailNotificationPort(
    private val writer: NotificationMailWriter,
    private val send: (ByteArray) -> String?,
    private val executor: ExecutorService,
    private val log: System.Logger = System.getLogger(GmailNotificationPort::class.java.name),
) : MailNotificationPort {

    override fun send(notification: VideoNotification, receiver: String): NotificationResult {
        executor.execute { send(MimeMail.raw(writer.write(notification), receiver)) }
        return NotificationResult.Done
    }
}
