package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

/** PS7b P2-P4: keeps the connection settings and the access key (credential store, DEC Q278) of the playlist service. */
class PlaylistServiceConnectionService(
    private val settings: PlaylistServiceSettingsRepository,
    private val credentials: CredentialStore,
) : PlaylistServiceConnectionPort {

    override fun connection(caller: CallerContext): UseCaseResult<PlaylistServiceConnectionView> {
        val stored = settings.load()
        return UseCaseResult.Success(
            PlaylistServiceConnectionView(stored.enabled, stored.address, stored.trustedFingerprint, credentials.load(ACCESS_KEY) != null),
        )
    }

    companion object {
        /** The global secret that holds the access key (PS7b P2). */
        val ACCESS_KEY = CredentialKey(null, "playlist-service-access-key")
    }
}
