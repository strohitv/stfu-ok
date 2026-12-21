package ink.stroh.stfuok.playlistservice.core.domain

/** Id of a channel linked in the playlist service. */
@JvmInline
value class ChannelId(val value: Long)

/**
 * A YouTube channel the service holds its own sign-in for (DEC Q279). [needsSignIn]: YouTube revoked the sign-in
 * ("Anmeldung erforderlich"); the channel's tasks wait until it is linked again (DEC Q283).
 */
data class Channel(
    val id: ChannelId,
    val title: String,
    val youTubeChannelId: String,
    val needsSignIn: Boolean = false,
)

/**
 * What the window sends after the user signed in on the desktop (DEC Q279): the authorization code, the PKCE
 * verifier and the redirect URI it was issued for. The service redeems them with its own OAuth client.
 */
class LinkRequest(val code: String, val codeVerifier: String, val redirectUri: String) {
    override fun equals(other: Any?): Boolean = other is LinkRequest &&
        code == other.code && codeVerifier == other.codeVerifier && redirectUri == other.redirectUri

    override fun hashCode(): Int = listOf(code, codeVerifier, redirectUri).hashCode()

    /** Code and verifier are short-lived secrets and stay out of logs. */
    override fun toString(): String = "LinkRequest(redirectUri=$redirectUri)"
}
