package ink.stroh.stfuok.adapter.youtube

import jakarta.mail.Part
import jakarta.mail.Session
import jakarta.mail.internet.MimeMultipart
import jakarta.mail.internet.MimeMessage
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContentEquals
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

    /** DEC Q109: the preview travels as an inline image beside the HTML (multipart/related), found by its Content-ID. */
    @Test
    fun aPreviewIsAnInlineImageBesideTheHtml() {
        val message = parse(MimeMail.raw(NotificationMail("Wartet", "<img src=\"cid:thumbnail\">", byteArrayOf(1, 2, 3)), "me@example.com"))

        val parts = message.content as MimeMultipart
        val html = parts.getBodyPart(0)
        val image = parts.getBodyPart(1)
        assertEquals(listOf(true, 2), listOf(message.contentType.startsWith("multipart/related"), parts.count))
        assertEquals(listOf("text/html; charset=UTF-8", "<img src=\"cid:thumbnail\">"), listOf(html.contentType, html.content))
        assertEquals(listOf("image/png", "<thumbnail>", Part.INLINE), listOf(image.contentType, image.getHeader("Content-ID").single(), image.disposition))
        assertContentEquals(byteArrayOf(1, 2, 3), image.inputStream.readBytes())
    }
}
