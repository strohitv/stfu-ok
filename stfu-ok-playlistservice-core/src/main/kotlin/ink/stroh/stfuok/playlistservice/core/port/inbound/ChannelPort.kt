package ink.stroh.stfuok.playlistservice.core.port.inbound

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo

/** Inbound port: the channels linked in the playlist service (DEC Q279, Q287). */
interface ChannelPort {
    /** Links the channel the user signed in with. */
    fun link(request: LinkRequest): UseCaseResult<Channel>

    /** The linked channels with their sign-in state. */
    fun channels(): UseCaseResult<List<Channel>>

    /** The playlists of [channel] from YouTube, for choosing the playlist of a task (DEC Q287). */
    fun playlists(channel: ChannelId): UseCaseResult<List<PlaylistInfo>>

    /** Unlinks [channel]: deletes it, its tasks and its credential (PS2 P6). */
    fun unlink(channel: ChannelId): UseCaseResult<Unit>
}
