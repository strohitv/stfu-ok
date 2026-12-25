package ink.stroh.stfuok.core.port.inbound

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
