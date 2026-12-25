package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.ServiceTrust
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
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
        when (val answer = clients(PlaylistServiceConnection(address, accessKey, trustedFingerprint)).testConnection()) {
            is ClientResult.Success -> ConnectionTestResult.Connected(answer.value.version, ServiceTrust.FINGERPRINT)
            is ClientResult.Failure -> failure(answer.error)
        }

    private fun failure(error: ClientError): ConnectionTestResult = when (error) {
        ClientError.AccessDenied -> ConnectionTestResult.Failed(ConnectionFailure.ACCESS_DENIED)
        else -> error("unmapped $error")
    }
}
