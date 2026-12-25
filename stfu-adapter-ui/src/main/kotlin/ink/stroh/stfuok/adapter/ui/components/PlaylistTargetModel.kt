package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList

/** A playlist to choose: its YouTube id and title. */
data class PlaylistChoice(val id: String, val title: String)

/**
 * The view model of [PlaylistTargetEditor] (old W6 tab "Playlists", DEC Q190-Q192, Q196): whether the video is added
 * to a playlist after the upload, and which one. Plain ids and titles only. JavaFX thread only.
 */
class PlaylistTargetModel(private val messages: UiMessages) {
    /** "Nach Upload in Playlist einfügen:" */
    val add: BooleanProperty = SimpleBooleanProperty(false)

    /** The titles to choose from, in YouTube's order. */
    val choices: ObservableList<String> = FXCollections.observableArrayList()
    val selected: IntegerProperty = SimpleIntegerProperty(-1)

    /** The choice only while [add] is ticked. */
    val choiceEnabled: BooleanProperty = SimpleBooleanProperty(false).apply { bind(add) }

    /** DEC Q192: no cached playlists; then [hint] shows under the choice. */
    val noPlaylists: BooleanProperty = SimpleBooleanProperty(true)
    val hint: String = messages.text("playlistTarget.none")

    /** PS8 P7 (DEC Q288): the playlist service adds the video once it is public, instead of the upload. */
    val viaService: BooleanProperty = SimpleBooleanProperty(false)
    val directText: String = messages.text("playlistTarget.direct")
    val serviceText: String = messages.text("playlistTarget.viaService")

    /** Whether stfu-ok has a playlist service (PS7b); the host sets it. */
    val serviceReady: BooleanProperty = SimpleBooleanProperty(true)
    val serviceHint: String = messages.text("playlistTarget.serviceNotSetUp")
    val serviceHintShown: BooleanBinding = add.and(viaService).and(serviceReady.not())

    private var ids: List<String> = emptyList()

    /** DEC Q191: a stored playlist missing from [playlists] comes first as "Unbekannte Playlist (<id>)". */
    fun fill(add: Boolean, playlistId: String?, playlists: List<PlaylistChoice>, viaService: Boolean = false) {
        this.viaService.set(viaService)
        val unknown = playlistId?.takeIf { id -> playlists.none { it.id == id } }
        val entries = listOfNotNull(unknown?.let { PlaylistChoice(it, messages.text("playlistTarget.unknown", it)) }) + playlists
        ids = entries.map { it.id }
        choices.setAll(entries.map { it.title })
        selected.set(ids.indexOf(playlistId))
        noPlaylists.set(playlists.isEmpty())
        this.add.set(add)
    }

    /** The id of the chosen playlist, or null. */
    fun playlistId(): String? = ids.getOrNull(selected.get())
}
