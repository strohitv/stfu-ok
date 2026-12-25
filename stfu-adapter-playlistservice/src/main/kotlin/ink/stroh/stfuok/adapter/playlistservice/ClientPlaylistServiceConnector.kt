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
import ink.stroh.stfuok.playlistservice.client.ServiceTrust as ClientTrust

/** PS7b P3: the core's [PlaylistServiceConnector] on the PS6 client; [clients] builds a client for one connection. */
class ClientPlaylistServiceConnector(
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient = ::HttpPlaylistServiceClient,
) : PlaylistServiceConnector {
    override fun isValidAddress(address: String): Boolean = ServiceAddress.parse(address) != null

    override fun test(address: String, accessKey: String, trustedFingerprint: String?): ConnectionTestResult =
        when (val answer = clients(PlaylistServiceConnection(address, accessKey, trustedFingerprint)).testConnection()) {
            is ClientResult.Success -> ConnectionTestResult.Connected(answer.value.version, trust(answer.value.trust))
            is ClientResult.Failure -> failure(answer.error)
        }

    private fun trust(trust: ClientTrust): ServiceTrust = when (trust) {
        ClientTrust.System -> ServiceTrust.SYSTEM
        is ClientTrust.Fingerprint -> ServiceTrust.FINGERPRINT
    }

    private fun failure(error: ClientError): ConnectionTestResult = when (error) {
        is ClientError.UnknownCertificate -> ConnectionTestResult.UnknownCertificate(error.fingerprint, error.subject)
        is ClientError.CertificateChanged -> ConnectionTestResult.CertificateChanged(error.remembered, error.presented)
        is ClientError.InvalidAddress -> ConnectionTestResult.Failed(ConnectionFailure.INVALID_ADDRESS, error.address)
        is ClientError.Unreachable -> ConnectionTestResult.Failed(ConnectionFailure.UNREACHABLE, error.reason)
        ClientError.AccessDenied -> ConnectionTestResult.Failed(ConnectionFailure.ACCESS_DENIED)
        is ClientError.IncompatibleVersion -> ConnectionTestResult.Failed(ConnectionFailure.INCOMPATIBLE_VERSION, error.serviceVersion)
        is ClientError.ServiceError -> ConnectionTestResult.Failed(ConnectionFailure.SERVICE_ERROR, error.code)
        is ClientError.UnexpectedAnswer -> ConnectionTestResult.Failed(ConnectionFailure.UNEXPECTED_ANSWER, "${error.status} ${error.reason}")
    }
}
