package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import kotlin.test.Test
import kotlin.test.assertEquals

/** analysis/07 1.3, DEC E4: the old German titles and texts. */
class DesktopTextsTest {

    private fun notification(event: NotificationEvent, title: String) =
        VideoNotification(event, AccountId("UC-1"), "/videos/folge1.mp4", VideoDetails(title = title))

    @Test
    fun eachEventHasTheOldTitleAndText() {
        val texts = NotificationEvent.entries.map { DesktopTexts.of(notification(it, "Folge 1")) }

        assertEquals(
            listOf(
                DesktopText("Neues Video in der Warteschlange", "Das Video 'Folge 1' wurde in die Warteschlange aufgenommen."),
                DesktopText("Upload wurde gestartet", "Das Video 'Folge 1' wird nun hochgeladen."),
                DesktopText("Upload abgeschlossen!", "Das Video 'Folge 1' wurde erfolgreich hochgeladen."),
                DesktopText("Upload fehlgeschlagen.", "Das Video 'Folge 1' konnte aufgrund eines Fehlers nicht hochgeladen werden."),
            ),
            texts,
        )
    }

    /** DEC E4: a video without title is named by its file (the old app showed ''). */
    @Test
    fun aBlankTitleGivesTheFileName() {
        assertEquals("Das Video 'folge1.mp4' wird nun hochgeladen.", DesktopTexts.of(notification(NotificationEvent.UPLOAD_STARTED, " ")).text)
    }

    /** DEC X3, Q243: in English when the app runs in English. */
    @Test
    fun theTextsFollowTheLanguage() {
        val english = DesktopTexts.of(notification(NotificationEvent.UPLOAD_FINISHED, "Folge 1"), java.util.Locale.ENGLISH)

        assertEquals(DesktopText("Upload finished!", "The video 'Folge 1' was uploaded successfully."), english)
    }
}
