package ink.stroh.stfuok.playlistservice.core.port.outbound

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo

/** Outbound port: the YouTube calls of the playlist service (PS4). */
interface YouTubePort {
    /** Redeems the sign-in of [request] and loads the signed-in channel. */
    fun link(request: LinkRequest): YouTubeResult<LinkedChannel>

    /** The playlists of [channel] in YouTube's order (all pages). */
    fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>>
}

/** The channel YouTube signed in, with the credential the token store keeps for it. */
class LinkedChannel(val youTubeChannelId: String, val title: String, val credential: String) {
    override fun toString(): String = "LinkedChannel(youTubeChannelId=$youTubeChannelId, title=$title)"
}

/** Result of a YouTube call; a failure says what kind of failure it is (DEC Q283). */
sealed interface YouTubeResult<out T> {
    data class Ok<out T>(val value: T) : YouTubeResult<T>

    /** [reason] is for the log and the task; it never contains a token. */
    data class Failed(val kind: Kind, val reason: String) : YouTubeResult<Nothing>

    enum class Kind { TEMPORARY, QUOTA, PERMANENT, REVOKED }
}
