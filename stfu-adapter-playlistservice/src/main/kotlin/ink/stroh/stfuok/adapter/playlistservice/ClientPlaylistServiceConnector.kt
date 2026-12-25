package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.ServiceAddress

/** PS7b P3: the core's [PlaylistServiceConnector] on the PS6 client; [clients] builds a client for one connection. */
class ClientPlaylistServiceConnector(
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient = ::HttpPlaylistServiceClient,
) : PlaylistServiceConnector {
    override fun isValidAddress(address: String): Boolean = ServiceAddress.parse(address) != null

    override fun test(address: String, accessKey: String, trustedFingerprint: String?): ConnectionTestResult =
        throw UnsupportedOperationException("not yet")
}
