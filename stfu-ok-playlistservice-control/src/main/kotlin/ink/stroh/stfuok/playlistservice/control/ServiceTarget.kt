package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import java.io.IOException
import java.nio.file.Path

/** DEC Q314 (c): the service the program shows: the one on this computer (by default) or another one. */
sealed interface ServiceTarget {
    /** The connection the window and the notices use, or why there is none. */
    fun connection(): Result<PlaylistServiceConnection>

    /** The window renewed the access key (PS7a): the service already uses it; a failure must show the key (PS7b P9). */
    fun keyRenewed(key: String): Result<Unit>

    /** Read from the instance folder; the service writes a renewed key into its access-key file itself. */
    data class Local(val folder: Path) : ServiceTarget {
        override fun connection(): Result<PlaylistServiceConnection> = when (val reading = LocalService.read(folder)) {
            is LocalService.Reading.Found -> Result.success(reading.connection)
            LocalService.Reading.Missing -> Result.failure(IOException("no playlist service in $folder"))
            is LocalService.Reading.Unreadable -> Result.failure(IOException(reading.reason))
        }

        override fun keyRenewed(key: String): Result<Unit> = Result.success(Unit)
    }

    /** Address and certificate from the settings, the key from the OS credential store. */
    class Other(val address: String, val fingerprint: String?, private val key: OtherServiceKey) : ServiceTarget {
        override fun connection(): Result<PlaylistServiceConnection> = key.load().mapCatching { stored ->
            PlaylistServiceConnection(address, stored ?: throw IOException("no access key stored for $address"), fingerprint)
        }

        override fun keyRenewed(key: String): Result<Unit> = this.key.save(key)

        override fun toString() = "Other(address=$address, fingerprint=$fingerprint)"
    }

    companion object {
        /** The state line: the local service with its lock (item 11), another one only by its answer (item 44). */
        fun state(target: ServiceTarget, clients: (PlaylistServiceConnection) -> PlaylistServiceClient): LocalServiceState = when (target) {
            is Local -> LocalServiceState.of(target.folder, clients)
            is Other -> target.connection().fold(
                { connection ->
                    when (val answer = clients(connection).version()) {
                        is ClientResult.Success -> LocalServiceState.Running(answer.value.version)
                        is ClientResult.Failure -> LocalServiceState.NotReachable
                    }
                },
                { LocalServiceState.Unreadable(it.message.orEmpty()) },
            )
        }

        fun of(settings: ControlSettings, defaultFolder: Path, key: OtherServiceKey): ServiceTarget = when (settings.service) {
            ServiceMode.LOCAL -> Local(settings.serviceFolder ?: defaultFolder)
            ServiceMode.OTHER -> Other(settings.otherAddress, settings.otherFingerprint, key)
        }
    }
}
