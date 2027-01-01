package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import jakarta.mail.MessagingException
import jakarta.mail.internet.AddressException
import java.time.Duration
import java.util.concurrent.ExecutorService
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

/**
 * The mail notifications (ADD 7, DEC Q108-Q111): written by [writer], built as MIME, handed to [send] (Gmail; null
 * when it took the mail, else the reason) on [executor], one background thread, so that the core never waits.
 */
class GmailNotificationPort(
    private val writer: NotificationMailWriter,
    private val send: (ByteArray) -> String?,
    private val executor: ExecutorService,
    private val log: System.Logger = System.getLogger(GmailNotificationPort::class.java.name),
) : MailNotificationPort, AutoCloseable {

    override fun send(notification: VideoNotification, receiver: String): NotificationResult {
        try {
            executor.execute { deliver(notification, receiver) }
        } catch (_: RejectedExecutionException) {
            return NotificationResult.Failed("the app is closing")
        }
        return NotificationResult.Done
    }

    /** ADD 7: a failure is only logged, by event and video file; never the receiver (exception texts may hold it). */
    private fun deliver(notification: VideoNotification, receiver: String) {
        val reason = try {
            send(MimeMail.raw(writer.write(notification), receiver))
        } catch (_: AddressException) {
            "the receiver is no valid address"
        } catch (e: MessagingException) {
            e.javaClass.simpleName
        } catch (e: RuntimeException) {
            "${e.javaClass.simpleName}: ${e.message}"
        } ?: return
        log.log(System.Logger.Level.WARNING, "Mail notification {0} for {1} failed: {2}", notification.event, notification.videoFile, reason)
    }

    /** DEC Q110: at the end, at most [SHUTDOWN_WAIT] for the queued mails; the rest is dropped and counted in the log. */
    override fun close() {
        executor.shutdown()
        if (executor.awaitTermination(SHUTDOWN_WAIT.toSeconds(), TimeUnit.SECONDS)) return
        val dropped = executor.shutdownNow().size
        log.log(System.Logger.Level.WARNING, "{0} mail notifications were not sent before the end", dropped)
    }

    private companion object {
        val SHUTDOWN_WAIT: Duration = Duration.ofSeconds(30)
    }
}
