package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.InMemoryAccountRepository
import ink.stroh.stfuok.testkit.RecordingLogger
import jakarta.mail.Session
import jakarta.mail.internet.MimeMessage
import java.time.ZoneId
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/** The mail adapter sends in the background, in order, and only logs failures (ADD 7, DEC Q110). */
class GmailNotificationPortTest {

    private val executor = ManualExecutorService()
    private val sent = mutableListOf<ByteArray>()
    private var failure: String? = null
    private val log = RecordingLogger()
    private val writer = NotificationMailWriter(
        InMemoryAccountRepository(),
        object : ThumbnailPreviewPort {
            override fun preview(file: String, width: Int, height: Int): ByteArray? = null
        },
        "/logs",
        ZoneId.of("Europe/Berlin"),
    )
    private val port = GmailNotificationPort(writer, { raw -> sent += raw; failure }, executor, log)

    private fun notification(title: String) =
        VideoNotification(NotificationEvent.UPLOAD_FINISHED, AccountId("UC-1"), "/videos/$title.mp4", VideoDetails(title = title))

    private fun subjectsAndReceivers() = sent.map {
        val message = MimeMessage(Session.getInstance(Properties()), it.inputStream())
        "${message.subject} -> ${message.allRecipients.single()}"
    }

    @Test
    fun aMailIsQueuedAndSentInTheBackgroundInOrder() {
        val results = listOf(port.send(notification("A"), "me@example.com"), port.send(notification("B"), "you@example.com"))
        val sentBeforeRun = sent.size

        executor.runAll()

        assertEquals(listOf(NotificationResult.Done, NotificationResult.Done), results)
        assertEquals(0, sentBeforeRun)
        assertEquals(
            listOf("Erfolg: 'A' wurde erfolgreich hochgeladen! -> me@example.com", "Erfolg: 'B' wurde erfolgreich hochgeladen! -> you@example.com"),
            subjectsAndReceivers(),
        )
    }
}
