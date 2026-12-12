package ink.stroh.stfuok.adapter.youtube

import jakarta.mail.Session
import jakarta.mail.internet.MimeMessage
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The MIME message Gmail sends (analysis/03 G1, DEC Q109, Q111): built with Jakarta Mail, no SMTP. */
class MimeMailTest {

    private fun parse(raw: ByteArray) = MimeMessage(Session.getInstance(Properties()), raw.inputStream())

    /** Gmail fills in the sender; the subject keeps its umlauts. */
    @Test
    fun aMailWithoutPreviewIsOneUtf8HtmlPart() {
        val message = parse(MimeMail.raw(NotificationMail("Erfolg: 'Größe' wurde hochgeladen!", "<p>Grüße</p>", null), "me@example.com"))

        assertEquals(listOf("me@example.com"), message.allRecipients.map { it.toString() })
        assertNull(message.from)
        assertEquals("Erfolg: 'Größe' wurde hochgeladen!", message.subject)
        assertEquals("text/html; charset=UTF-8", message.contentType)
        assertEquals("<p>Grüße</p>", message.content)
    }
}
