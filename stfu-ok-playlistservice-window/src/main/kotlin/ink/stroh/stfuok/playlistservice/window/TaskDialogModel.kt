package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.Executor

/**
 * PS7a P7 (DEC Q287): the dialog for a new task or the [editing] one: the video as link or id, the playlist chosen from
 * the channel's playlists (loaded through the service) or typed as link or id, and the time. Client calls on
 * [worker], properties on [fx].
 */
class TaskDialogModel(
    private val client: PlaylistServiceClient,
    private val texts: WindowTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val connection: ConnectionModel,
    private val zone: ZoneId,
    val channels: List<ChannelJson>,
    private val editing: TaskRow?,
) {
    val channel: ObjectProperty<ChannelJson?> = SimpleObjectProperty(null)
    val playlists: ObservableList<PlaylistJson> = FXCollections.observableArrayList()

    /** Why the playlists could not be loaded; a typed link or id still works. */
    val playlistError: StringProperty = SimpleStringProperty("")

    /** The video as link or id, sent as typed. */
    val video: StringProperty = SimpleStringProperty("")

    /** A playlist of [playlists], or null when the user typed a link or id into [playlistText]. */
    val playlistChoice: ObjectProperty<PlaylistJson?> = SimpleObjectProperty(null)
    val playlistText: StringProperty = SimpleStringProperty("")

    /** "Sofort": no time is sent, the service takes now; else [time] in the system zone. */
    val immediately: BooleanProperty = SimpleBooleanProperty(true)
    val time: ObjectProperty<LocalDateTime?> = SimpleObjectProperty(null)

    /** The dialog saved: it closes and the tasks are read again; on the JavaFX thread. */
    var onSaved: () -> Unit = {}

    private val errors = ErrorTexts(texts)

    init {
        channel.addListener { _, _, chosen -> chosen?.let(::loadPlaylists) }
    }

    /** "Speichern". */
    fun save() {
        val chosen = channel.get() ?: return
        val task = TaskCreateJson(
            channel = chosen.id,
            video = video.get(),
            playlist = playlistChoice.get()?.id ?: playlistText.get(),
            dueAt = if (immediately.get()) null else time.get()?.atZone(zone)?.toInstant(),
        )
        worker.execute {
            val result = client.createTask(task)
            fx.execute {
                when (result) {
                    is ClientResult.Success -> onSaved()
                    is ClientResult.Failure -> Unit
                }
            }
        }
    }

    private fun loadPlaylists(chosen: ChannelJson) {
        playlists.clear()
        playlistError.set("")
        worker.execute {
            val result = client.playlists(chosen.id)
            fx.execute {
                if (channel.get() != chosen) return@execute
                when (result) {
                    is ClientResult.Success -> playlists.setAll(result.value)
                    is ClientResult.Failure -> {
                        connection.report(result.error)
                        playlistError.set(errors.text(result.error))
                    }
                }
            }
        }
    }
}
