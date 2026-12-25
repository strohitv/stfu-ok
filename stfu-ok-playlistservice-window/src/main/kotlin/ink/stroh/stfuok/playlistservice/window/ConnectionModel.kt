package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * PS7a P5 (DEC Q287): the status line: the service's [address], its [version] and the connection [state]. Client
 * calls run on [worker], the properties change on [fx] only.
 */
class ConnectionModel(
    private val client: PlaylistServiceClient,
    val address: String,
    private val texts: WindowTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val openSettings: (() -> Unit)? = null,
) {
    /** "Einstellungen öffnen" is shown only when the host has settings for address, key and certificate (PS7b). */
    val canOpenSettings: Boolean get() = openSettings != null

    fun openSettings() {
        openSettings?.invoke()
    }

    val version: StringProperty = SimpleStringProperty("")
    val state: StringProperty = SimpleStringProperty("")
    val connected: BooleanProperty = SimpleBooleanProperty(false)

    private val errors = ErrorTexts(texts)

    /** A failed call of any part of the window: a connection error sets the state; on the JavaFX thread. */
    fun report(error: ClientError) {
        val text = errors.connectionState(error) ?: return
        state.set(text)
        connected.set(false)
    }

    /** Tests the connection; called on the JavaFX thread. */
    fun connect() {
        state.set(texts.text("status.connecting"))
        connected.set(false)
        worker.execute {
            val result = client.testConnection()
            fx.execute {
                when (result) {
                    is ClientResult.Success -> {
                        version.set(texts.text("status.version", result.value.version))
                        state.set(texts.text("status.connected"))
                        connected.set(true)
                    }
                    is ClientResult.Failure -> report(result.error)
                }
            }
        }
    }
}
