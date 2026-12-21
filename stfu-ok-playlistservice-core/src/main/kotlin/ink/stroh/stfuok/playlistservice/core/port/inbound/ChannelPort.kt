package ink.stroh.stfuok.playlistservice.core.port.inbound

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest

/** Inbound port: the channels linked in the playlist service (DEC Q279, Q287). */
interface ChannelPort {
    /** Links the channel the user signed in with. */
    fun link(request: LinkRequest): UseCaseResult<Channel>

    /** The linked channels with their sign-in state. */
    fun channels(): UseCaseResult<List<Channel>>
}
