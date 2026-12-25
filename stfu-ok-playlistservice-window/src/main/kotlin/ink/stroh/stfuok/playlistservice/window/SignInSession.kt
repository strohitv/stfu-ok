package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.oauth.LoopbackReceiver
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * One sign-in from the desktop (DEC Q279, PS7a P4), shown in the sign-in dialog: the consent [address], whether the
 * browser could not be opened, and the text of a failed attempt. The verifier stays inside; nothing is logged.
 */
class SignInSession internal constructor(
    val address: String,
    val browserFailed: Boolean,
    private val receiver: LoopbackReceiver,
    internal val verifier: String,
) {
    /** The text of a failed attempt; empty while none failed. */
    val error: StringProperty = SimpleStringProperty("")

    internal val redirectUri: String get() = receiver.redirectUri

    /** Finishes with the address the browser shows after consent (DEC Q4). */
    fun paste(address: String) = receiver.accept(address)

    /** "Abbrechen": stops the receiver. */
    fun cancel() = receiver.stop()

    internal fun await() = receiver.await()
}
