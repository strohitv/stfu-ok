package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Nach Upload in Playlist einfügen" (old W6 tab "Playlists", DEC Q190-Q192, Q196): plain ids and titles only. */
class PlaylistTargetModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val model = PlaylistTargetModel(messages)
    private val cached = listOf(PlaylistChoice("PL1", "Let's Play"), PlaylistChoice("PL2", "Vlogs"))

    private fun shown() = listOf(model.add.get(), model.choices.toList(), model.selected.get(), model.choiceEnabled.get())

    /** TemplateForm.cs:351-360: the cached titles in their order, the stored one chosen, the combo only while ticked. */
    @Test
    fun theStoredPlaylistIsChosenAmongTheCachedOnes() {
        model.fill(add = true, playlistId = "PL2", playlists = cached)
        val ticked = shown()
        model.add.set(false)

        assertEquals(listOf(true, listOf("Let's Play", "Vlogs"), 1, true), ticked)
        assertEquals(listOf(false, listOf("Let's Play", "Vlogs"), 1, false), shown())
        assertEquals("PL2", model.playlistId())
        model.selected.set(0)
        assertEquals("PL1", model.playlistId())
    }

    /** DEC Q191: a stored playlist missing from the cache comes first as "Unbekannte Playlist (<id>)" and is kept until another is picked. */
    @Test
    fun anUnknownStoredPlaylistIsKeptUntilAnotherIsPicked() {
        model.fill(add = true, playlistId = "PLgone", playlists = cached)
        val kept = model.playlistId()

        model.selected.set(2)

        assertEquals(listOf("Unbekannte Playlist (PLgone)", "Let's Play", "Vlogs"), model.choices.toList())
        assertEquals("PLgone", kept)
        assertEquals("PL2", model.playlistId())
    }

    /** DEC Q192: without cached playlists the hint shows; ticked without a playlist is allowed and gives no id. */
    @Test
    fun withoutCachedPlaylistsTheHintShows() {
        model.fill(add = false, playlistId = null, playlists = emptyList())
        model.add.set(true)
        val empty = listOf(model.noPlaylists.get(), model.hint, model.playlistId(), model.add.get())
        model.fill(add = false, playlistId = null, playlists = cached)

        assertEquals(listOf(true, "Keine Playlists geladen", null, true), empty)
        assertEquals(false to -1, model.noPlaylists.get() to model.selected.get())
    }

    /** PS8 P7 (DEC Q288): the playlist goes directly after the upload or through the playlist service. */
    @Test
    fun theRouteIsFilledAndTheServiceHintShowsOnlyForTheServiceRouteWhileItIsNotSetUp() {
        model.fill(add = true, playlistId = "PL1", playlists = cached, viaService = true)
        val filled = model.viaService.get()
        model.serviceReady.set(false)
        val notSetUp = model.serviceHintShown.get()
        model.viaService.set(false)

        assertEquals(true to true, filled to notSetUp)
        assertEquals(false, model.serviceHintShown.get())
        assertEquals("Der Playlistservice ist nicht eingerichtet (Einstellungen > Playlistservice).", model.serviceHint)
        assertEquals(listOf("direkt nach dem Upload", "über den Playlistservice, sobald das Video öffentlich ist"), listOf(model.directText, model.serviceText))
    }
}
