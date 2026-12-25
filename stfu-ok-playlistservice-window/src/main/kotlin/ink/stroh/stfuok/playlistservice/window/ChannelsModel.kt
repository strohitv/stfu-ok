package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.util.concurrent.Executor

/** One line of the tab "Kanäle". */
data class ChannelRow(val channel: ChannelJson, val text: String) {
    companion object {
        fun of(channel: ChannelJson, texts: WindowTexts): ChannelRow {
            val text = texts.text("channels.row", channel.title, channel.youTubeChannelId)
            return ChannelRow(channel, if (channel.needsSignIn) texts.text("channels.row.needsSignIn", text) else text)
        }
    }
}

/**
 * PS7a P7 (DEC Q279, Q287): the tab "Kanäle": the linked channels, linking from the desktop and unlinking. Client
 * calls run on [worker], the lists change on [fx] only.
 */
class ChannelsModel(
    private val client: PlaylistServiceClient,
    private val texts: WindowTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val connection: ConnectionModel,
    private val browser: (String) -> Boolean,
    private val waiter: Executor,
) {
    val rows: ObservableList<ChannelRow> = FXCollections.observableArrayList()

    /** Reads the channels again. */
    fun load() = worker.execute {
        val result = client.channels()
        fx.execute {
            when (result) {
                is ClientResult.Success -> rows.setAll(result.value.map { ChannelRow.of(it, texts) })
                is ClientResult.Failure -> connection.report(result.error)
            }
        }
    }
}
