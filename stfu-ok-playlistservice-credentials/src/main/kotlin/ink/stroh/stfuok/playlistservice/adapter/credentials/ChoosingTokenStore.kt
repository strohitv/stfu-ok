package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import java.nio.file.Path

/**
 * PS3 P8, DEC Q291, Q311: the OS store of the running account when [openOsStore] succeeds at start (it only probes,
 * like DEC Q91), else the owner-only token [file]. The choice is logged once at INFO: on a headless server the file
 * is the normal case. A token only the file has moves into the OS store; delete removes from both.
 */
class ChoosingTokenStore(
    openOsStore: () -> TokenStore,
    private val file: TokenStore,
    fileLocation: Path,
    log: System.Logger,
) : TokenStore, AutoCloseable {

    /** Null when the OS store could not be opened; then the file is the only store of this run. */
    private val os: TokenStore? = try {
        openOsStore().also { log.log(System.Logger.Level.INFO, "YouTube tokens are kept in the secure storage of the operating system") }
    } catch (unavailable: SecretStoreException) {
        log.log(
            System.Logger.Level.INFO,
            "YouTube tokens are kept in the token file {0}, readable by its owner only " +
                "(the secure storage of the operating system is unavailable: {1})",
            fileLocation,
            unavailable.message,
        )
        null
    }

    @Synchronized
    override fun save(channel: ChannelId, credential: String) = (os ?: file).save(channel, credential)

    @Synchronized
    override fun load(channel: ChannelId): String? {
        val os = os ?: return file.load(channel)
        return os.load(channel) ?: file.load(channel)?.also {
            os.save(channel, it)
            file.delete(channel)
        }
    }

    @Synchronized
    override fun delete(channel: ChannelId) {
        os?.delete(channel)
        file.delete(channel)
    }

    /** Closes the OS store's connection, if it has one. */
    override fun close() {
        (os as? AutoCloseable)?.close()
    }
}
