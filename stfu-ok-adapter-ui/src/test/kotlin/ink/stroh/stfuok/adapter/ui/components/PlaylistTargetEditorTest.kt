package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import kotlin.test.Test
import kotlin.test.assertEquals

/** The playlist part of the template window and later of the video editor (DEC Q190-Q192, Q196). */
class PlaylistTargetEditorTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)

    @Test
    fun theControlsFollowTheModelBothWays() {
        val model = PlaylistTargetModel(messages)
        val shown = FxThread.run {
            val editor = PlaylistTargetEditor(messages.bundle).also { it.bind(model) }
            model.fill(add = false, playlistId = "PL1", playlists = listOf(PlaylistChoice("PL1", "LP"), PlaylistChoice("PL2", "Vlog")))
            val before = listOf(editor.add.text, editor.add.isSelected, editor.playlist.items.toList(), editor.playlist.isDisable, editor.hint.isVisible)
            editor.add.isSelected = true
            editor.playlist.selectionModel.select(1)
            val written = listOf(model.add.get(), model.playlistId(), editor.playlist.isDisable)
            model.fill(add = true, playlistId = null, playlists = emptyList())
            before + written + listOf(editor.hint.isVisible, editor.hint.text)
        }

        assertEquals(listOf("Nach Upload in Playlist einfügen:", false, listOf("LP", "Vlog"), true, false, true, "PL2", false, true, "Keine Playlists geladen"), shown)
    }

    /** PS8 item 27: the two routes as choices; they work only while a playlist is added. */
    @Test
    fun theRoutesAreChosenWithTwoButtons() {
        val model = PlaylistTargetModel(messages)
        val shown = FxThread.run {
            val editor = PlaylistTargetEditor(messages.bundle).apply { bind(model) }
            val off = editor.viaService.isDisabled
            model.add.set(true)
            editor.viaService.isSelected = true
            listOf(editor.direct.text, editor.viaService.text, off, editor.viaService.isDisabled, model.viaService.get())
        }

        assertEquals(listOf("direkt nach dem Upload", "über den Playlistservice, sobald das Video öffentlich ist", true, false, true), shown)
    }
}
