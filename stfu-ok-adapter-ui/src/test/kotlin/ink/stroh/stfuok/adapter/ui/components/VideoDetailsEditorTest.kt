package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.VideoDetails
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The video details editor (old C3 EditVideoGrid, DEC Q221): tabs, fields bound to the model, insert options. */
class VideoDetailsEditorTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val model = VideoDetailsModel(messages, ZoneId.of("Europe/Berlin"))

    private fun fill(newUpload: Boolean) = model.fill(
        VideoDetails(title = "Folge 1", privacy = Privacy.PUBLIC), NotificationSettings(), emptyList(), emptyList(), emptyList(),
        mailLogin = true, newUpload = newUpload,
    )

    @Test
    fun theTabsShowTheModelAndEditIt() {
        val shown = FxThread.run {
            val editor = VideoDetailsEditor(messages.bundle).also { it.bind(model) }
            fill(newUpload = true)
            val before = listOf(
                editor.tabs.tabs.map { it.text }, editor.title.text, editor.titleCount.text, editor.privacy.selectionModel.selectedIndex,
                editor.publishAtOn.isDisable, editor.notifySubscribers.isVisible,
            )
            editor.title.text = "Folge 2"
            editor.privacy.selectionModel.select(2)
            val edited = listOf(model.title.get(), model.privacy.get(), editor.publishAtOn.isDisable)
            fill(newUpload = false)
            before + edited + listOf(editor.notifySubscribers.isVisible, editor.autoLevels.isVisible, editor.stabilize.isVisible)
        }

        assertEquals(
            listOf(
                listOf("Allgemeine Daten", "Benachrichtigungen", "Playlists"), "Folge 1", "Zeichen vergeben: 7 von 100. Übrig: 93 Zeichen", 0,
                true, true, "Folge 2", 2, false, false, false, false,
            ),
            shown,
        )
    }

    /** DEC Q222: "[...]" asks for an image, starting at the current one; cancelling keeps the field. */
    @Test
    fun theThumbnailIsChosenWithAFileChooser() {
        val asked = mutableListOf<String>()
        var chosen: String? = "/thumbs/neu.png"
        val paths = FxThread.run {
            val editor = VideoDetailsEditor(messages.bundle, { _, title, filters, initial -> asked += "$title | $filters | $initial"; chosen })
            editor.bind(model)
            model.fill(
                VideoDetails(thumbnail = "/thumbs/alt.png"), NotificationSettings(), emptyList(), emptyList(), emptyList(),
                mailLogin = true, newUpload = true,
            )
            editor.chooseThumbnail.fire()
            val first = model.thumbnail.get()
            chosen = null
            editor.chooseThumbnail.fire()
            listOf(first, model.thumbnail.get())
        }

        assertEquals(listOf("/thumbs/neu.png", "/thumbs/neu.png"), paths)
        assertEquals(
            listOf(
                "Thumbnail wählen | [Bilder, Alle Dateien] | /thumbs/alt.png",
                "Thumbnail wählen | [Bilder, Alle Dateien] | /thumbs/neu.png",
            ),
            asked,
        )
    }

    /** AC3 test 9, P7: the count and the error under a field are its help, so a screen reader on the field hears them. */
    @Test
    fun theCountsUnderTheFieldsAreTheirHelp() {
        val help = FxThread.run {
            val editor = VideoDetailsEditor(messages.bundle).also { it.bind(model) }
            fill(newUpload = true)
            editor.tags.text = "kurz," + "x".repeat(120)
            listOf(editor.title, editor.description, editor.tags).map { it.accessibleHelp } to
                listOf(editor.titleCount, editor.descriptionCount, editor.tagsCount).map { it.text }
        }

        assertEquals(help.second, help.first)
    }
}
