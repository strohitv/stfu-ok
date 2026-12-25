package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.oauth.ConsentAddress
import ink.stroh.stfuok.oauth.LoopbackReceiver
import ink.stroh.stfuok.oauth.Pkce
import ink.stroh.stfuok.oauth.Redirect
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.security.SecureRandom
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

    /** Shows the sign-in dialog; on the JavaFX thread. */
    var onSignInStarted: (SignInSession) -> Unit = {}

    /** Closes the sign-in dialog after the channel was linked; on the JavaFX thread. */
    var onSignInFinished: () -> Unit = {}

    /** Shows a text in a message box; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Asks a yes/no question; on the JavaFX thread. */
    var confirm: (String) -> Boolean = { false }

    /** The channels changed: the tasks are read again too; on the JavaFX thread. */
    var onChannelsChanged: () -> Unit = {}

    private val errors = ErrorTexts(texts)
    private val random = SecureRandom()

    /** "Verknüpfung lösen": the channel and all its tasks go (PS2 P6), after the question. */
    fun unlink(row: ChannelRow) {
        if (!confirm(texts.text("channels.unlink.question", row.channel.title))) return
        worker.execute {
            val result = client.unlink(row.channel.id)
            fx.execute {
                when (result) {
                    is ClientResult.Success -> {
                        load()
                        onChannelsChanged()
                    }
                    is ClientResult.Failure -> failed(result.error)
                }
            }
        }
    }

    /** "Kanal verknüpfen ...": the sign-in on this computer with the service's client (DEC Q279, PS7a P3, P4). */
    fun startLink() = worker.execute {
        val signIn = client.signInData()
        fx.execute {
            when (signIn) {
                is ClientResult.Failure -> failed(signIn.error)
                is ClientResult.Success -> open(signIn.value)
            }
        }
    }

    private fun open(signIn: SignInJson) {
        val state = Pkce.verifier(random)
        val verifier = Pkce.verifier(random)
        val receiver = LoopbackReceiver(state, ::page)
        val address = ConsentAddress.of(signIn.clientId, receiver.redirectUri, signIn.scope, Pkce.challenge(verifier), state)
        val session = SignInSession(address, !browser(address), receiver, verifier)
        onSignInStarted(session)
        waiter.execute {
            val redirect = session.await()
            fx.execute { returned(session, redirect) }
        }
    }

    private fun returned(session: SignInSession, redirect: Redirect) {
        when (redirect) {
            is Redirect.Code -> worker.execute {
                val linked = client.link(LinkJson(redirect.code, session.verifier, session.redirectUri))
                fx.execute {
                    when (linked) {
                        is ClientResult.Success -> {
                            session.cancel()
                            onSignInFinished()
                            load()
                        }
                        is ClientResult.Failure -> {
                            connection.report(linked.error)
                            session.error.set(errors.text(linked.error))
                        }
                    }
                }
            }
            Redirect.WrongState -> session.error.set(texts.text("signIn.wrongState"))
            Redirect.Denied -> session.error.set(texts.text("signIn.denied"))
            is Redirect.Error -> session.error.set(texts.text("signIn.failed", redirect.reason))
            Redirect.Cancelled -> Unit
        }
    }

    private fun failed(error: ClientError) {
        connection.report(error)
        onError(errors.text(error))
    }

    private fun page(): String =
        "<!DOCTYPE html><html lang=\"${texts.locale.language}\"><head><meta charset=\"utf-8\"><title>${texts.text("signIn.page.title")}</title>" +
            "</head><body><p>${texts.text("signIn.page.received")}</p></body></html>"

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
