package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.InMemoryAccountRepository
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The German notification mails (analysis/07 1.4, SC15, DEC Q108, Q109). */
class NotificationMailWriterTest {

    private val accounts = InMemoryAccountRepository()
    private val previews = mutableMapOf<String, ByteArray>()
    private val writer = NotificationMailWriter(
        accounts,
        object : ThumbnailPreviewPort {
            override fun preview(file: String, width: Int, height: Int): ByteArray? = previews["$file ${width}x$height"]
        },
        "/data/stfu-ok/logs",
        ZoneId.of("Europe/Berlin"),
    )

    private fun notification(event: NotificationEvent, details: VideoDetails = VideoDetails(title = "Folge 1")) =
        VideoNotification(event, AccountId("UC-1"), "/videos/folge1.mp4", details)

    /** analysis/07 1.4: the old subjects. */
    @Test
    fun eachEventHasItsSubject() {
        val subjects = NotificationEvent.entries.map { writer.write(notification(it)).subject }

        assertEquals(
            listOf(
                "Wartet: 'Folge 1' ist in der Warteschlange!",
                "Start: 'Folge 1' wird jetzt hochgeladen!",
                "Erfolg: 'Folge 1' wurde erfolgreich hochgeladen!",
                "Fehler: 'Folge 1' konnte nicht hochgeladen werden",
            ),
            subjects,
        )
    }
}
