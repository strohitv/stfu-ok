package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult

/**
 * CS7a3 P3 (DEC Q392 a): the mock service has the test channel from the start, so its playlists can be chosen and a
 * task runs at once; "Kanal hinzufügen" in the window would need Google's real sign-in (P7). A later start, with the
 * channel in the database, links nothing again.
 */
class MockServiceStart(private val channels: ChannelPort) {
    fun linkTestChannel() {
        val linked = (channels.channels() as? UseCaseResult.Success)?.value ?: return
        if (linked.isEmpty()) channels.link(LinkRequest("stfu-ok-mock", "stfu-ok-mock", "http://127.0.0.1:1/"))
    }
}
