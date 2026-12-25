package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditPlaylistServiceConnection
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionCheck
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

/** PS7b P2-P4: keeps the connection settings and the access key (credential store, DEC Q278) of the playlist service. */
class PlaylistServiceConnectionService(
    private val settings: PlaylistServiceSettingsRepository,
    private val credentials: CredentialStore,
    private val connector: PlaylistServiceConnector,
) : PlaylistServiceConnectionPort {

    override fun connection(caller: CallerContext): UseCaseResult<PlaylistServiceConnectionView> {
        val stored = settings.load()
        return UseCaseResult.Success(
            PlaylistServiceConnectionView(stored.enabled, stored.address, stored.trustedFingerprint, credentials.load(ACCESS_KEY) != null),
        )
    }

    override fun saveConnection(caller: CallerContext, edit: EditPlaylistServiceConnection): UseCaseResult<PlaylistServiceConnectionView> {
        if (edit.enabled && (edit.address.isBlank() || !connector.isValidAddress(edit.address))) return failure(ErrorCode.INVALID_SETTING, ADDRESS_FIELD)
        if (edit.enabled && edit.accessKey == null && credentials.load(ACCESS_KEY) == null) return failure(ErrorCode.INVALID_SETTING, ACCESS_KEY_FIELD)
        edit.accessKey?.let { key -> storeKey(key)?.let { return it } }
        settings.save(PlaylistServiceSettings(edit.enabled, edit.address, edit.trustedFingerprint))
        return connection(caller)
    }

    override fun testConnection(caller: CallerContext, check: PlaylistServiceConnectionCheck): UseCaseResult<ConnectionTestResult> {
        val key = check.accessKey ?: credentials.load(ACCESS_KEY) ?: return failure(ErrorCode.INVALID_SETTING, ACCESS_KEY_FIELD)
        return UseCaseResult.Success(connector.test(check.address, key, check.trustedFingerprint))
    }

    override fun storeRenewedKey(caller: CallerContext, accessKey: String): UseCaseResult<Unit> =
        storeKey(accessKey) ?: UseCaseResult.Success(Unit)

    override fun clientSettings(caller: CallerContext): UseCaseResult<PlaylistServiceClientSettings> {
        val stored = settings.load()
        val key = credentials.load(ACCESS_KEY)
        if (!stored.enabled || stored.address.isBlank() || key == null) return UseCaseResult.Success(PlaylistServiceClientSettings.NotSetUp)
        return UseCaseResult.Success(PlaylistServiceClientSettings.Ready(stored.address, key, stored.trustedFingerprint))
    }

    /** Null when stored, else CREDENTIAL_STORE_FAILED with the store's reason (PS7b P4). */
    private fun storeKey(key: String): UseCaseResult.Failure? = try {
        credentials.save(ACCESS_KEY, key)
        null
    } catch (refused: CredentialStoreException) {
        failure(ErrorCode.CREDENTIAL_STORE_FAILED, refused.message.orEmpty())
    }

    companion object {
        /** The global secret that holds the access key (PS7b P2). */
        val ACCESS_KEY = CredentialKey(null, "playlist-service-access-key")

        private const val ADDRESS_FIELD = "playlistService.address"
        private const val ACCESS_KEY_FIELD = "playlistService.accessKey"
    }
}
