package ink.stroh.stfuok.adapter.youtube

import com.google.api.services.gmail.model.Message

/** Sends a MIME message through the Gmail API with the global mail login (analysis/03 G1, DEC Q97, Q111). */
class GmailSender(private val google: GoogleAuthorization) {

    /** Null when Gmail took the message, else the reason for the log (never the receiver or a token). */
    fun send(raw: ByteArray): String? =
        when (val call = google.withGmail { it.users().messages().send(ME, Message().encodeRaw(raw)).execute() }) {
            is GoogleCall.Done -> null
            is GoogleCall.AuthorizationRequired -> "mail login: ${call.reason}"
            is GoogleCall.Temporary -> call.reason
        }

    private companion object {
        /** The authorized user: Gmail fills in the sender. */
        const val ME = "me"
    }
}
