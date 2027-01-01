package ink.stroh.stfuok.adapter.youtube

import jakarta.activation.DataHandler
import jakarta.mail.Message
import jakarta.mail.Part
import jakarta.mail.Session
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeBodyPart
import jakarta.mail.internet.MimeMessage
import jakarta.mail.internet.MimeMultipart
import jakarta.mail.util.ByteArrayDataSource
import java.io.ByteArrayOutputStream
import java.util.Properties

/** Builds the MIME message of a notification mail with Jakarta Mail (DEC Q12, Q111); Gmail fills in the sender. */
object MimeMail {
    fun raw(mail: NotificationMail, receiver: String): ByteArray {
        val message = MimeMessage(Session.getInstance(Properties()))
        message.setRecipient(Message.RecipientType.TO, InternetAddress(receiver))
        message.setSubject(mail.subject, UTF_8)
        val thumbnail = mail.thumbnail
        if (thumbnail == null) {
            message.setText(mail.html, UTF_8, "html")
        } else {
            message.setContent(withPreview(mail.html, thumbnail))
        }
        message.saveChanges()
        return ByteArrayOutputStream().also(message::writeTo).toByteArray()
    }

    /** DEC Q109: the HTML and the preview as an inline image that the HTML finds by its Content-ID. */
    private fun withPreview(html: String, png: ByteArray) = MimeMultipart("related").apply {
        addBodyPart(MimeBodyPart().apply { setText(html, UTF_8, "html") })
        addBodyPart(
            MimeBodyPart().apply {
                dataHandler = DataHandler(ByteArrayDataSource(png, "image/png"))
                contentID = "<${NotificationMail.THUMBNAIL_ID}>"
                disposition = Part.INLINE
            },
        )
    }

    private const val UTF_8 = "UTF-8"
}
