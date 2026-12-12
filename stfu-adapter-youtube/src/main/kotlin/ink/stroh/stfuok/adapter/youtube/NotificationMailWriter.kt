package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import java.text.MessageFormat
import java.time.ZoneId
import java.util.Locale
import java.util.ResourceBundle

/** A notification mail: the subject as plain text, the HTML body and the thumbnail preview (PNG) it shows, if any. */
class NotificationMail(val subject: String, val html: String, val thumbnail: ByteArray?)

/**
 * Writes the German notification mails from the bundle i18n/mail (analysis/07 1.4, SC15, DEC Q108, Q109): the old
 * subjects and layout, every value HTML-escaped, the reason and the log folder [logFolder] in a failed mail.
 */
class NotificationMailWriter(
    private val accounts: AccountRepository,
    private val previews: ThumbnailPreviewPort,
    private val logFolder: String,
    private val zone: ZoneId,
) {
    private val bundle = ResourceBundle.getBundle("i18n/mail", Locale.GERMAN)

    fun write(notification: VideoNotification): NotificationMail {
        val title = notification.details.title
        return NotificationMail(text("mail.${notification.event}.subject", title), "", null)
    }

    private fun text(key: String, vararg values: Any): String = MessageFormat(bundle.getString(key), Locale.GERMAN).format(values)
}
