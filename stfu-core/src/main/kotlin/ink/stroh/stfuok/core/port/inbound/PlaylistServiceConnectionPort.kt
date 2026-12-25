package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.ConnectionTestResult

/**
 * Inbound port: the connection to the playlist service (DEC Q289, PS7b P3), edited in the settings dialog. The access
 * key stays in the credential store; views only tell whether one is stored.
 */
interface PlaylistServiceConnectionPort {
    @RequiresPermission(Permission.READ)
    fun connection(caller: CallerContext): UseCaseResult<PlaylistServiceConnectionView>

    /** Stores [edit] (PS7b P4, P6); a null key keeps the stored one. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun saveConnection(caller: CallerContext, edit: EditPlaylistServiceConnection): UseCaseResult<PlaylistServiceConnectionView>

    /** "Verbindung testen" with the values of the dialog, not the saved ones (PS7b P5). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun testConnection(caller: CallerContext, check: PlaylistServiceConnectionCheck): UseCaseResult<ConnectionTestResult>

    /** Keeps the key the window renewed (PS7a, PS7b P9); the service already uses it. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun storeRenewedKey(caller: CallerContext, accessKey: String): UseCaseResult<Unit>

    /** What the window connects with (PS7b P3, P7); only for callers that may change the connection. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun clientSettings(caller: CallerContext): UseCaseResult<PlaylistServiceClientSettings>
}

/** The window's connection: not set up (off, no address or no key), or ready. */
sealed interface PlaylistServiceClientSettings {
    data object NotSetUp : PlaylistServiceClientSettings

    /** toString leaves the key out. */
    class Ready(val address: String, val accessKey: String, val trustedFingerprint: String?) : PlaylistServiceClientSettings {
        override fun toString() = "Ready(address=$address, trustedFingerprint=$trustedFingerprint)"
    }
}

/** The stored connection; [accessKeyStored] tells whether the credential store holds a key. */
data class PlaylistServiceConnectionView(
    val enabled: Boolean,
    val address: String,
    val trustedFingerprint: String?,
    val accessKeyStored: Boolean,
)

/** What the settings dialog saves; [accessKey] null keeps the stored key. toString leaves the key out. */
class EditPlaylistServiceConnection(
    val enabled: Boolean,
    val address: String,
    val trustedFingerprint: String?,
    val accessKey: String?,
) {
    override fun toString() = "EditPlaylistServiceConnection(enabled=$enabled, address=$address, trustedFingerprint=$trustedFingerprint)"
}

/** The values "Verbindung testen" uses; [accessKey] null means the stored key. toString leaves the key out. */
class PlaylistServiceConnectionCheck(val address: String, val trustedFingerprint: String?, val accessKey: String?) {
    override fun toString() = "PlaylistServiceConnectionCheck(address=$address, trustedFingerprint=$trustedFingerprint)"
}
