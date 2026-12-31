package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.VideoLanguage
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The video details editor of the add-videos and edit-video dialogs (old C3 EditVideoGrid, DEC Q221). */
class VideoDetailsModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val model = VideoDetailsModel(messages, ZoneId.of("Europe/Berlin"))
    private val categories = listOf(VideoCategory("20", "Gaming"), VideoCategory("22", "Menschen & Blogs"))
    private val languages = listOf(VideoLanguage("de", "de", "Deutsch"), VideoLanguage("en", "en", "Englisch"))
    private val details = VideoDetails(
        title = "Folge 1", description = "Hallo", tags = listOf("lp", "gaming"), category = "22", language = "en",
        license = License.CREATIVE_COMMONS, privacy = Privacy.PRIVATE, publishAt = Instant.parse("2026-12-20T17:00:00Z"),
        embeddable = true, publicStats = false, thumbnail = "/thumbs/1.png", notifySubscribers = false, autoLevels = true,
        stabilize = true, madeForKids = true,
    )

    private fun fill(details: VideoDetails = this.details, newUpload: Boolean = true) =
        model.fill(details, NotificationSettings(), categories, languages, emptyList(), mailLogin = true, newUpload = newUpload)

    /** EditVideoGrid.cs: every field of the video. */
    @Test
    fun fillingShowsEveryField() {
        fill()

        assertEquals(
            listOf<Any?>(
                "Folge 1", "Hallo", "lp,gaming", "/thumbs/1.png", 2, true, LocalDateTime.parse("2026-12-20T18:00"),
                1, 1, 1, true, false, false, true, true, true,
            ),
            listOf<Any?>(
                model.title.get(), model.description.get(), model.tags.get(), model.thumbnail.get(), model.privacy.get(),
                model.publishAtOn.get(), model.publishAt.get(), model.category.get(), model.language.get(), model.license.get(),
                model.embeddable.get(), model.publicStats.get(), model.notifySubscribers.get(), model.autoLevels.get(),
                model.stabilize.get(), model.madeForKids.get(),
            ),
        )
        assertEquals(listOf("Gaming", "Menschen & Blogs"), model.categoryChoices.toList())
        assertEquals(listOf("Deutsch", "Englisch"), model.languageChoices.toList())
    }

    /** Unchanged, the details come back as they were filled. */
    @Test
    fun unchangedDetailsComeBackAsFilled() {
        fill()

        assertEquals(details, model.details())
    }

    /** DEC Q39b: tags split at ",", trimmed, empty ones dropped; edits reach the details. */
    @Test
    fun editedFieldsAreReadBack() {
        fill()
        model.title.set("Folge 2")
        model.tags.set(" lp , ,neu,")
        model.privacy.set(0)
        model.category.set(0)
        model.language.set(0)
        model.license.set(0)
        model.embeddable.set(false)
        model.madeForKids.set(false)

        val read = model.details()

        assertEquals(
            details.copy(
                title = "Folge 2", tags = listOf("lp", "neu"), privacy = Privacy.PUBLIC, publishAt = null, category = "20", language = "de",
                license = License.YOUTUBE, embeddable = false, madeForKids = false,
            ),
            read,
        )
    }

    /** Like the templates window: nothing chosen keeps the stored value; an untouched unset switch stays unset. */
    @Test
    fun unknownAndUnsetValuesAreKept() {
        fill(VideoDetails(category = "99", language = "xx", embeddable = null, publicStats = null))

        assertEquals(VideoDetails(category = "99", language = "xx", embeddable = null, publicStats = null), model.details())
    }

    /** EditVideoGrid.cs:194-282: used and left characters, flagged when too long; tags joined with ",". */
    @Test
    fun theCountersShowUsedAndLeftCharacters() {
        fill()
        val short = listOf(model.titleCount.get(), model.descriptionCount.get(), model.tagsCount.get(), model.titleTooLong.get(), model.tagsTooLong.get())
        model.title.set("x".repeat(101))
        model.tags.set("lp," + "t".repeat(101))

        assertEquals(
            listOf<Any>(
                "Zeichen vergeben: 7 von 100. Übrig: 93 Zeichen", "Zeichen vergeben: 5 von 5000. Übrig: 4995 Zeichen",
                "Zeichen vergeben: 9 von 500. Übrig: 491 Zeichen", false, false,
            ),
            short,
        )
        assertEquals("Zeichen vergeben: 101 von 100. Übrig: -1 Zeichen", model.titleCount.get())
        assertEquals(true, model.titleTooLong.get())
        assertEquals(
            "Zeichen vergeben: 104 von 500. Übrig: 396 Zeichen\n" +
                "Folgende Tags überschreiten die Maximallänge von 100 Zeichen: ${"t".repeat(101)}\n" +
                "Zeichen vergeben (nur gültige Tags): 2 von 500. Übrig: 498 Zeichen",
            model.tagsCount.get(),
        )
        assertEquals(true, model.tagsTooLong.get())
    }

    /** EditVideoGrid.cs:161, :311, DEC Q183: only "Privat" can be scheduled; other privacy unticks it; unticked has no date. */
    @Test
    fun onlyAPrivateVideoIsScheduled() {
        fill()
        val privateEnabled = model.publishAtEnabled.get()
        model.publishAt.set(LocalDateTime.parse("2026-12-21T09:30"))
        val scheduled = model.details().publishAt
        model.privacy.set(0)

        assertEquals(true, privateEnabled)
        assertEquals(Instant.parse("2026-12-21T08:30:00Z"), scheduled)
        assertEquals(listOf(false, false), listOf(model.publishAtEnabled.get(), model.publishAtOn.get()))
        assertEquals(null, model.details().publishAt)
    }

    /** EditVideoGrid.cs:78: notify subscribers, auto levels and stabilize only for a new upload. */
    @Test
    fun theInsertOptionsAreOnlyForANewUpload() {
        fill(newUpload = true)
        val forNew = model.newUpload.get()

        fill(newUpload = false)

        assertEquals(true to false, forNew to model.newUpload.get())
    }

    /** DEC Q221: the privacy and license texts of the templates window. */
    @Test
    fun thePrivacyAndLicenseChoicesUseTheTemplateTexts() {
        assertEquals(listOf("Öffentlich", "Nicht sichtbar", "Privat"), model.privacyChoices)
        assertEquals(listOf("Standard-Youtube-Lizenz", "Creative-Commons - Namensnennung"), model.licenseChoices)
    }

    /** DEC Q196, Q221: notifications and playlist through the F7 models; no playlist id means not ticked. */
    @Test
    fun notificationsAndPlaylistUseTheF7Models() {
        val notifications = NotificationSettings(
            desktop = setOf(ink.stroh.stfuok.core.domain.NotificationEvent.VIDEO_FOUND), mail = emptySet(), mailReceiver = "a@b.de",
        )
        model.fill(details.copy(playlistId = "PL1"), notifications, categories, languages, listOf(PlaylistChoice("PL1", "LP")), mailLogin = false, newUpload = true)
        val shown = listOf(model.notifications.desktopFlags(), model.notifications.receiver.get(), model.notifications.mailEnabled.get(), model.playlist.add.get())
        model.notifications.mail[3].set(true)
        model.playlist.add.set(false)

        assertEquals(listOf(listOf(true, false, false, false), "a@b.de", false, true), shown)
        assertEquals(notifications.copy(mail = setOf(ink.stroh.stfuok.core.domain.NotificationEvent.UPLOAD_FAILED)), model.notificationSettings())
        assertEquals(null, model.details().playlistId)
    }

    /** PS8 item 28 (DEC Q321): the entry's route of its playlist is shown and edited. */
    @Test
    fun theEntrysRouteIsShownAndEdited() {
        model.fill(details.copy(playlistId = "PL1", playlistViaService = true), NotificationSettings(), categories, languages, listOf(PlaylistChoice("PL1", "LP")), mailLogin = false, newUpload = false)
        val shown = model.playlist.viaService.get()

        model.playlist.viaService.set(false)

        assertEquals(true to false, shown to model.details().playlistViaService)
    }
}
