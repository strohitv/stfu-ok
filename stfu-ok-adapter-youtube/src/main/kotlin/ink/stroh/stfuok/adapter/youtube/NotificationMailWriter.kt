package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import java.text.MessageFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.ResourceBundle

/** A notification mail: the subject as plain text, the HTML body and the thumbnail preview (PNG) it shows, if any. */
class NotificationMail(val subject: String, val html: String, val thumbnail: ByteArray?) {
    companion object {
        /** The Content-ID of the inline preview (DEC Q109). */
        const val THUMBNAIL_ID = "thumbnail"
    }
}

/**
 * Writes the German notification mails from the bundle i18n/mail (analysis/07 1.4, SC15, DEC Q108, Q109): the old
 * subjects and layout, every value HTML-escaped, the reason and the log folder [logFolder] in a failed mail.
 */
class NotificationMailWriter(
    private val accounts: AccountRepository,
    private val previews: ThumbnailPreviewPort,
    private val logFolder: String,
    private val zone: ZoneId,
    /** The language of the app (DEC X3, Q243). */
    private val language: () -> Locale = { Locale.GERMAN },
) {
    /** The language of the app at the moment of writing (DEC X5). */
    private val locale: Locale get() = language()
    private val bundle: ResourceBundle get() = ResourceBundle.getBundle("i18n/mail", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))

    fun write(notification: VideoNotification): NotificationMail {
        val details = notification.details
        val title = escape(details.title)
        val channel = accounts.find(notification.accountId)?.title.orEmpty()
        val thumbnail = details.thumbnail?.let { previews.preview(it, PREVIEW_WIDTH, PREVIEW_HEIGHT) }
        val html = buildString {
            append("<html><body style=\"font-family: sans-serif\">")
            append("<div style=\"background-color: ").append(HEADER_COLORS.getValue(notification.event)).append("; padding: 10px\">")
            if (thumbnail != null) {
                append("<img src=\"cid:${NotificationMail.THUMBNAIL_ID}\" width=\"$PREVIEW_WIDTH\" height=\"$PREVIEW_HEIGHT\">")
            } else {
                append("<div style=\"width: ${PREVIEW_WIDTH}px; height: ${PREVIEW_HEIGHT}px; border: 1px solid #999\">").append(text("mail.noThumbnail")).append("</div>")
            }
            append("<h2>").append(title).append("</h2></div>")
            append("<p>").append(if (channel.isBlank()) text("mail.greeting.noTitle") else text("mail.greeting", escape(channel))).append("</p>")
            if (notification.event == NotificationEvent.UPLOAD_FAILED) {
                failure(title, notification.error)
            } else {
                append("<p>").append(text("mail.${notification.event}.text", title)).append("</p>")
                settings(details, title)
            }
            append("<p>").append(text("mail.closing")).append("<br>").append(text("mail.signature")).append("</p>")
            append("</body></html>")
        }
        return NotificationMail(text("mail.${notification.event}.subject", details.title), html, thumbnail)
    }

    /** SC15, DEC Q108, Q112: instead of the settings, the reason (when known) and the log folder. */
    private fun StringBuilder.failure(title: String, error: JobError?) {
        append("<p>").append(text("mail.UPLOAD_FAILED.text", title))
        error?.let { append("<br>").append(text("mail.UPLOAD_FAILED.reason", text("jobError.$it"))) }
        append("<br>").append(text("mail.UPLOAD_FAILED.logs", escape(logFolder))).append("</p>")
    }

    private fun StringBuilder.settings(details: VideoDetails, title: String) {
        append("<table>")
        row("mail.table.title", title)
        row("mail.table.privacy", details.privacy?.let { text("mail.privacy.$it") }.orEmpty())
        row("mail.table.publishAt", details.publishAt?.let { PUBLISH_TIME.format(it.atZone(zone)) } ?: text("mail.publishAt.none"))
        row("mail.table.description", description(details.description))
        row("mail.table.tags", escape(details.tags.joinToString(", ")))
        append("</table>")
    }

    /** analysis/07 1.4, DEC Q108: over [MAX_DESCRIPTION] characters cut with "...", escaped, line breaks as <br>. */
    private fun description(text: String): String {
        val shown = if (text.length > MAX_DESCRIPTION) text.take(MAX_DESCRIPTION - ELLIPSIS.length) + ELLIPSIS else text
        return escape(shown).replace(LINE_BREAK, "<br>")
    }

    private fun StringBuilder.row(labelKey: String, value: String) {
        append("<tr><td>").append(text(labelKey)).append("</td><td>").append(value).append("</td></tr>")
    }

    private fun text(key: String, vararg values: Any): String = MessageFormat(bundle.getString(key), locale).format(values)

    private companion object {
        /** analysis/07 1.4: the old header colors per event. */
        val HEADER_COLORS = mapOf(
            NotificationEvent.VIDEO_FOUND to "#FFC",
            NotificationEvent.UPLOAD_STARTED to "#CFF",
            NotificationEvent.UPLOAD_FINISHED to "#CFC",
            NotificationEvent.UPLOAD_FAILED to "#FCC",
        )

        /** analysis/07 1.4: the preview size of the old mails. */
        const val PREVIEW_WIDTH = 192
        const val PREVIEW_HEIGHT = 108

        const val MAX_DESCRIPTION = 500
        const val ELLIPSIS = "..."
        val LINE_BREAK = Regex("\r\n|\r|\n")

        val PUBLISH_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

        /** SC15: every value is escaped, so a title, description or tag cannot add HTML to the mail. */
        fun escape(value: String): String = buildString {
            value.forEach {
                when (it) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(it)
                }
            }
        }
    }
}
