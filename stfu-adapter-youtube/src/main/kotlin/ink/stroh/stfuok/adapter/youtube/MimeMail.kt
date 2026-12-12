package ink.stroh.stfuok.adapter.youtube

import jakarta.mail.Message
import jakarta.mail.Session
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import java.io.ByteArrayOutputStream
import java.util.Properties

/** Builds the MIME message of a notification mail with Jakarta Mail (DEC Q12, Q111); Gmail fills in the sender. */
object MimeMail {
    fun raw(mail: NotificationMail, receiver: String): ByteArray {
        val message = MimeMessage(Session.getInstance(Properties()))
        message.setRecipient(Message.RecipientType.TO, InternetAddress(receiver))
        message.setSubject(mail.subject, UTF_8)
        message.setText(mail.html, UTF_8, "html")
        message.saveChanges()
        return ByteArrayOutputStream().also(message::writeTo).toByteArray()
    }

    private const val UTF_8 = "UTF-8"
}
