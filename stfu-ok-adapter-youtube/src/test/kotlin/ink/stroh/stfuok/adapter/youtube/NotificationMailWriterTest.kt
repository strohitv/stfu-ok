package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.InMemoryAccountRepository
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    private val uploaded = VideoDetails(
        title = "Folge 1",
        description = "Heute spielen wir.",
        tags = listOf("Let's Play", "Folge 1"),
        privacy = Privacy.UNLISTED,
        publishAt = Instant.parse("2026-12-24T17:30:00Z"),
    )

    /** analysis/07 1.4, DEC Q108: greeting with the channel title, the event text and the video's settings in German. */
    @Test
    fun theFinishedMailGreetsTheChannelAndShowsTheSettings() {
        accounts.save(Account(AccountId("UC-1"), title = "Strohis Kanal"))

        val html = writer.write(notification(NotificationEvent.UPLOAD_FINISHED, uploaded)).html

        listOf(
            "Hallo Strohis Kanal,",
            "Dein Video <b>Folge 1</b> wurde erfolgreich auf YouTube hochgeladen!",
            "Es steht dort nun mit folgenden Einstellungen zur Verfügung:",
            "<td>Titel</td><td>Folge 1</td>",
            "<td>Sichtbarkeit</td><td>Nicht gelistet</td>",
            "<td>Veröffentlichung am</td><td>24.12.2026 18:30</td>",
            "<td>Beschreibung</td><td>Heute spielen wir.</td>",
            "<td>Tags</td><td>Let&#39;s Play, Folge 1</td>",
            "Vielen Dank, dass du mein Tool benutzt!",
            "strohi",
        ).forEach { assertTrue(it in html, "missing \"$it\" in $html") }
    }

    /** SC15: title, channel, description and tags cannot add HTML to the mail (the old mail did not escape them). */
    @Test
    fun everyValueIsEscaped() {
        accounts.save(Account(AccountId("UC-1"), title = "Tom & Jerry"))
        val details = VideoDetails(title = "<b>Fett</b>", description = "<script>alert(1)</script>", tags = listOf("\"a\"", "x<y"))

        val html = writer.write(notification(NotificationEvent.VIDEO_FOUND, details)).html

        listOf("Hallo Tom &amp; Jerry,", "<b>&lt;b&gt;Fett&lt;/b&gt;</b>", "&lt;script&gt;alert(1)&lt;/script&gt;", "&quot;a&quot;, x&lt;y")
            .forEach { assertTrue(it in html, "missing \"$it\" in $html") }
        assertTrue("<script>" !in html && "<b>Fett" !in html)
    }

    /** DEC Q108: a description over 500 characters is cut to 497 plus "...", its line breaks become <br>. */
    @Test
    fun aLongDescriptionIsCutAndItsLineBreaksAreKept() {
        val long = "a".repeat(495) + "\nbcdef"
        val short = "Zeile 1\r\nZeile 2\nZeile 3"

        val htmls = listOf(long, short).map { writer.write(notification(NotificationEvent.VIDEO_FOUND, VideoDetails(description = it))).html }

        assertTrue("<td>" + "a".repeat(495) + "<br>b...</td>" in htmls[0], htmls[0])
        assertTrue("<td>Zeile 1<br>Zeile 2<br>Zeile 3</td>" in htmls[1], htmls[1])
    }

    /** analysis/07 1.4, DEC Q108: no publish time planned, and "Hallo," for a channel without title (or unknown). */
    @Test
    fun missingValuesHaveTheirOwnTexts() {
        val html = writer.write(notification(NotificationEvent.UPLOAD_STARTED)).html

        assertTrue("<p>Hallo,</p>" in html, html)
        assertTrue("<td>Veröffentlichung am</td><td>keine Veröffentlichung geplant</td>" in html, html)
    }

    /** SC15, DEC Q108, Q112: the failed mail gives the reason and the log folder instead of the settings. */
    @Test
    fun theFailedMailGivesTheReasonAndTheLogFolder() {
        val failed = VideoNotification(NotificationEvent.UPLOAD_FAILED, AccountId("UC-1"), "/videos/folge1.mp4", uploaded, JobError.VIDEO_FILE_MISSING)

        val html = writer.write(failed).html

        listOf(
            "Dein Video <b>Folge 1</b> konnte leider nicht erfolgreich hochgeladen werden...",
            "Grund: Die Videodatei wurde nicht gefunden.",
            "Genauere Infos findest du in den Logdateien im Ordner /data/stfu-ok/logs.",
        ).forEach { assertTrue(it in html, "missing \"$it\" in $html") }
        assertTrue("<table>" !in html, html)
    }

    /** DEC Q108 (3): the German text of every job error. */
    @Test
    fun everyJobErrorHasItsText() {
        val reasons = JobError.entries.map { error ->
            val html = writer.write(VideoNotification(NotificationEvent.UPLOAD_FAILED, AccountId("UC-1"), "/v.mp4", uploaded, error)).html
            html.substringAfter("Grund: ").substringBefore("<br>")
        }

        assertEquals(
            listOf(
                "Der Upload ist auch nach mehreren Versuchen fehlgeschlagen.",
                "Die Anmeldung für den Kanal ist abgelaufen oder wurde widerrufen. Melde den Kanal neu an.",
                "Die Videodatei wurde nicht gefunden.",
                "YouTube hat das Thumbnail abgelehnt (erlaubt sind JPEG oder PNG bis 50 MiB). Das Video selbst ist hochgeladen.",
                "Das Video soll über den Playlistservice in die Playlist, aber in stfu-ok ist kein Playlistservice eingerichtet (Einstellungen > Playlistservice). Das Video selbst ist hochgeladen.",
                "Das Video soll über den Playlistservice in die Playlist, aber der Kanal ist dort nicht verknüpft. Das Video selbst ist hochgeladen.",
            ),
            reasons,
        )
    }

    /** DEC Q109: the 192x108 preview is shown as an inline image (Content-ID); without one, "Kein Thumbnail" as text. */
    @Test
    fun theThumbnailPreviewIsShownOrNamedAsMissing() {
        previews["/videos/folge1.png 192x108"] = byteArrayOf(1, 2, 3)

        val withPreview = writer.write(notification(NotificationEvent.VIDEO_FOUND, VideoDetails(title = "A", thumbnail = "/videos/folge1.png")))
        val withoutPreview = writer.write(notification(NotificationEvent.VIDEO_FOUND, VideoDetails(title = "B", thumbnail = "/videos/fehlt.png")))
        val withoutThumbnail = writer.write(notification(NotificationEvent.VIDEO_FOUND, VideoDetails(title = "C")))

        assertContentEquals(byteArrayOf(1, 2, 3), withPreview.thumbnail)
        assertTrue("<img src=\"cid:${NotificationMail.THUMBNAIL_ID}\"" in withPreview.html, withPreview.html)
        listOf(withoutPreview, withoutThumbnail).forEach {
            assertNull(it.thumbnail)
            assertTrue("Kein Thumbnail" in it.html && "<img" !in it.html, it.html)
        }
    }

    /** DEC X3, Q243, X5: each mail is written in the language the app has at that moment. */
    @Test
    fun theMailFollowsTheLanguage() {
        var language = java.util.Locale.ENGLISH
        val switching = NotificationMailWriter(
            accounts,
            object : ThumbnailPreviewPort {
                override fun preview(file: String, width: Int, height: Int): ByteArray? = null
            },
            "/data/stfu-ok/logs",
            ZoneId.of("Europe/Berlin"),
            { language },
        )
        val english = switching.write(notification(NotificationEvent.UPLOAD_FINISHED)).subject
        language = java.util.Locale.GERMAN

        val german = switching.write(notification(NotificationEvent.UPLOAD_FINISHED)).subject

        assertEquals("Success: 'Folge 1' was uploaded successfully!", english)
        assertEquals(writer.write(notification(NotificationEvent.UPLOAD_FINISHED)).subject, german)
    }
}
