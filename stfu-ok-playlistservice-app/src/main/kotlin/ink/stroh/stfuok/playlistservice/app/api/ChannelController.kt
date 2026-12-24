package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

/** What the window sends after the user signed in (DEC Q279); the code and the verifier are never logged. */
data class LinkJson(val code: String, val codeVerifier: String, val redirectUri: String) {
    override fun toString() = "LinkJson(redirectUri=$redirectUri)"
}

data class ChannelJson(val id: Long, val title: String, val youTubeChannelId: String, val needsSignIn: Boolean) {
    companion object {
        fun of(channel: Channel) = ChannelJson(channel.id.value, channel.title, channel.youTubeChannelId, channel.needsSignIn)
    }
}

data class PlaylistJson(val id: String, val title: String)

/** PS5 P11: the channels of the service (DEC Q279, Q287). */
@RestController
class ChannelController(private val channels: ChannelPort) {

    @GetMapping("${Api.BASE}/channels")
    fun channels() = ApiResults.answer(channels.channels()) { list -> list.map(ChannelJson::of) }

    @GetMapping("${Api.BASE}/channels/{id}/playlists")
    fun playlists(@PathVariable id: Long) =
        ApiResults.answer(channels.playlists(ChannelId(id))) { list -> list.map { PlaylistJson(it.id, it.title) } }

    @DeleteMapping("${Api.BASE}/channels/{id}")
    fun unlink(@PathVariable id: Long) = ApiResults.empty(channels.unlink(ChannelId(id)))

    @PostMapping("${Api.BASE}/channels")
    fun link(@RequestBody link: LinkJson) =
        ApiResults.answer(channels.link(LinkRequest(link.code, link.codeVerifier, link.redirectUri)), HttpStatus.CREATED, ChannelJson::of)
}
