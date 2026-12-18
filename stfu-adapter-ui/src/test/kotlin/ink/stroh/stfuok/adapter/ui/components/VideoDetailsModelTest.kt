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
                title = "Folge 2", tags = listOf("lp", "neu"), privacy = Privacy.PUBLIC, category = "20", language = "de",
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
}
