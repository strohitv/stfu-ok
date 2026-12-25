package ink.stroh.stfuok.core.port.inbound

/**
 * Inbound port: the connection to the playlist service (DEC Q289, PS7b P3), edited in the settings dialog. The access
 * key stays in the credential store; views only tell whether one is stored.
 */
interface PlaylistServiceConnectionPort {
    @RequiresPermission(Permission.READ)
    fun connection(caller: CallerContext): UseCaseResult<PlaylistServiceConnectionView>
}

/** The stored connection; [accessKeyStored] tells whether the credential store holds a key. */
data class PlaylistServiceConnectionView(
    val enabled: Boolean,
    val address: String,
    val trustedFingerprint: String?,
    val accessKeyStored: Boolean,
)
