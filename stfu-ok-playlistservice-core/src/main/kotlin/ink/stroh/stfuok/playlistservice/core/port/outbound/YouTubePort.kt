package ink.stroh.stfuok.playlistservice.core.port.outbound

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.SecretText
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo

/** Outbound port: the YouTube calls of the playlist service (PS4). */
interface YouTubePort {
    /** Redeems the sign-in of [request] and loads the signed-in channel. */
    fun link(request: LinkRequest): YouTubeResult<LinkedChannel>

    /** The playlists of [channel] in YouTube's order (all pages). */
    fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>>

    /** The video as [channel] sees it; null when YouTube does not know it. */
    fun video(channel: ChannelId, videoId: String): YouTubeResult<VideoInfo?>

    /** The playlist as [channel] sees it; null when YouTube does not know it. */
    fun playlist(channel: ChannelId, playlistId: String): YouTubeResult<PlaylistInfo?>

    /** Whether the playlist already holds the video (DEC Q284). */
    fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean>

    /** Appends the video to the end of the playlist. */
    fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit>
}

/** The channel YouTube signed in, with the credential the token store keeps for it. */
class LinkedChannel(val youTubeChannelId: String, val title: String, val credential: String) {
    override fun toString(): String = "LinkedChannel(youTubeChannelId=$youTubeChannelId, title=$title)"
}

/** Result of a YouTube call; a failure says what kind of failure it is (DEC Q283). */
sealed interface YouTubeResult<out T> {
    data class Ok<out T>(val value: T) : YouTubeResult<T>

    /** [reason] is for the log and the task; it never contains a token. The core stores only [safeReason]. */
    data class Failed(val kind: Kind, val reason: String) : YouTubeResult<Nothing> {
        val safeReason: String get() = SecretText.redact(reason)
    }

    enum class Kind { TEMPORARY, QUOTA, PERMANENT, REVOKED }
}
