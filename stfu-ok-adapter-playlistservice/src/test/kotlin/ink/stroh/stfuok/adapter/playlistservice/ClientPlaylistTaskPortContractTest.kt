package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.testkit.PlaylistTaskPortContract

/** The contract on the adapter, with the PS6 fake client as the service. */
class ClientPlaylistTaskPortContractTest : PlaylistTaskPortContract() {
    private val service = FakePlaylistServiceClient()

    override fun port(): PlaylistTaskPort {
        service.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel(LINKED, "Kanal", "1//refresh"))
        service.link(LinkJson("code", "verifier", "http://127.0.0.1:1/"))
        return ClientPlaylistTaskPort({ PlaylistServiceConnection("localhost", service.accessKey) }) { service.withKey(it.accessKey) }
    }

    override fun notSetUp(): PlaylistTaskPort = ClientPlaylistTaskPort({ null }) { service }
}
