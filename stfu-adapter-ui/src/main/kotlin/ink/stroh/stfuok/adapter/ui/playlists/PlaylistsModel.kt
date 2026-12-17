package ink.stroh.stfuok.adapter.ui.playlists

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executor

/**
 * The dialog "Playlists verwalten" (old W11, DEC Q193): the connected channel's cached playlists, refreshed on demand.
 * Port calls run on [core] (DEC Q31h), the properties change on [fx] only.
 */
class PlaylistsModel(
    private val accounts: AccountPort,
    private val playlists: PlaylistPort,
    zone: ZoneId,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** Titel, Id, Erstelldatum, in YouTube's order. */
    val rows: ObservableList<PlaylistRow> = FXCollections.observableArrayList()

    /** Shows the dialog, once the read worked; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    private val created = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(zone)
    private var channel: AccountId? = null

    fun open() = core.execute {
        val connected = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
            ?: return@execute
        val read = (playlists.playlists(caller, connected) as? UseCaseResult.Success)?.value ?: return@execute
        fx.execute {
            channel = connected
            show(read)
            onOpen()
        }
    }

    private fun show(read: List<Playlist>) = rows.setAll(read.map { PlaylistRow(it.title, it.id, it.publishedAt?.let(created::format).orEmpty()) })
}

/** One line of the list (RefreshPlaylistsForm.cs). */
data class PlaylistRow(val title: String, val id: String, val created: String)
